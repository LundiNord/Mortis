# ToDo – known bugs

Found by a full read of `src/main` plus small probe programs run through the analyzer.
Tags: **[repro]** confirmed with a Java test program, **[unit]** confirmed by calling the class directly, **[read]** found by reading only.
Paths are relative to `src/main/java/de/jplag/java_cpg/`.

## 1. Live code reported as dead (unsound results)

- [x] Compound assignments `*=`, `/=`, `%=`, `&=`, `|=`, `^=`, `<<=`, `>>=`, `>>>=` are treated as plain `=` (only `+=`/`-=` handled). `ai/AbstractInterpretation.java` walkAssignExpression (field case and variable case) **[repro]**
- [x] `a[i] op= v` ignores the operator and assigns `v`; leaves the old value on the value stack. `ai/AbstractInterpretation.java` walkAssignExpression array case **[repro]**
- [x] `++`, `--` and unary `-` mutate the operand value object in place: `int y = -x;` negates x, `int y = x; x++;` changes y, `y = x++` yields the new value. `IntValue`, `FloatValue`, `IntIntervalValue`, `NumberSetValue` unaryOperation + walkUnaryOperator never writes back **[repro]**
- [x] Array elements are aliased: `a[1] = a[0]; a[0]++;` also changes `a[1]` (`JavaArray.arrayAccess` returns the stored object, assignment stores it without copy) **[repro]**
- [x] If/else nested inside an if-branch loses the merge at the outer join (walkIf sets `variables = elseVariables`; `Scope.merge` map-sharing does not reach it) **[repro]**
- [x] Strings and arrays are never merged at control-flow joins: `StringValue`, `StringRegexValue`, `JavaArray`, `JavaLengthArray` only override `merge(IValue)`, but joins call `merge(IValue, Set)` → `JavaObject.merge(…, Set)` (fields only) **[repro]**
- [x] Store copies used one copy map per scope / arrays ignored the map → two variables referencing one array became two arrays after any branch **[test]**
- [x] References to fields (CPG `refersTo` a real `Field`) used to match a local variable of the same name (`VariableName` equality uses only the local name) **[test]**
- [x] Dynamic scoping: a called method sees the caller's local variables (runMethod uses `variables.newScope()` on the caller's store), so a static field `x` is shadowed by caller's local `x` **[repro]**
- [x] "Return in every branch" heuristic in walkIf counts all returns seen in the method so far (`returnStorage.size() >= 2`), including returns of earlier ifs/loops → synthesized Return, rest of method skipped **[repro]**
- [x] Array initializer lists `{1, 2, 3}` are stored in reverse order (walkInitializerListExpression) **[repro]**
- [x] Casts are ignored: `(int) 3.7 == 3` is false **[repro]**
- [x] `long` is tracked as its own 64-bit type (`TypeEnum.LONG`, `LongValue`); int arithmetic wraps at 32 bit like Java; short/byte/char narrowing on assignment, `++`, `op=` and casts **[test]**
- [x] Mixed int/double arithmetic: `int + double`, `int / double` truncated to int; `double d = 7; d / 2 == 3`; `Math.pow(2, 0.5) == 1`; int overflow saturates instead of wrapping (`IntValue`) **[repro/unit]**
- [x] char arithmetic returns char: `c - '0'` wraps negative to ~65535; `'a' + 'b'` is a char (`CharValue`) **[repro]**
- [x] String concatenation: `"x" + 5` → `"x5.0"`, `"a" + 'b'` → `"a98.0"` (`StringValue`); `5 + "x"` → `"x5.0"` operands swapped (`IntValue`, `FloatValue`); `true + "x"` → `"xx"` (`BooleanValue`); `Integer.toString(5)` → `"5.0"` (`objects/Integer`) **[repro]**
- [x] `list.toArray(new String[0])` returns the argument array → for-each over result flagged dead (`JavaArray` "stream","toArray") **[repro]**
- [x] String `==` compared contents (Java compares references): equal contents now give unknown (`StringValue`) **[read]**
- [x] Branches ending in `return` were merged into the join; now only paths reaching the join are merged (identity-preserving `VariableStore.assignFrom`); re-enabled `testReturnInIf`, `testReturnInIf2`, `testReturnInIf2x`, `testReturnInWhile` **[test]**
- [x] Loops did not refresh `this.object` after restoring the variable store **[read]**
- [x] Method called from several call sites: branch dead in one call is recorded dead although live in another (`f(1); f(2);`) **[repro]**
- [x] `long` literal check inverted (`Value.valueFactory`): in-range `5L` throws, out-of-range silently truncated **[repro/unit]**

## 2. Crashes on common Java

- [x] `c = a && b;` → IndexOutOfBounds (walkShortCircuitOperator removes 2 nodes before Assign) **[repro]**
- [x] Varargs call `sum(1,2,3)` → IndexOutOfBounds (runMethod; same pattern for constructors and `super(...)`) **[repro]**
- [x] `x & 1`, `x | y`, `x >>> n` on ints, `a ^ b` on booleans unsupported → exception (`IntValue`, `BooleanValue`) **[repro]**
- [x] `c == 97`, `int d = c - '0'; d == 5` → ClassCastException (`CharValue` casts other to CharValue) **[repro]**
- [x] `s.indexOf('b')`, `s.replace('a','b')` → ClassCastException (`StringValue`) **[repro]**
- [x] `d--` on double unsupported; `FloatValue.merge` with IntValue → ClassCastException; `++` on unknown float returns a BooleanValue **[repro/unit]**
- [x] `Math.round`, `Math.max/min` on doubles, `Math.sin` on doubles → exception (`objects/Math`, `FloatValue`) **[repro]**
- [x] Unhandled library methods throw instead of returning unknown: `System.nanoTime`, `Double.isNaN`, `Boolean.valueOf`, `Scanner.hasNextDouble`, … (`objects/*` `default -> throw`) **[repro]**
- [x] `Double.compare` / `compareTo` on ints → exception (`objects/Double`, `IntValue`) **[unit]**
- [x] `Random.nextInt(bound)` always throws (`objects/Random`) **[unit]**
- [x] `StringValue.repeat` with unknown argument → ClassCastException **[unit]**

## 3. Reporting, CLI, passes

- [x] CLI JSON reports never-visited lines (braces, blanks) and ignores the detected-dead set; whole `if` region marked visited, so dead branches never appear (`cli/DeadCodeCli`, `AbstractInterpretation` recordFirstLineVisited) **[repro]**
- [x] Files never entered are missing from the CLI output **[repro]**
- [x] Main file chosen by "name ends with `Main`": `App.java` main → nothing analyzed, `TestMain.java` without main → crash (`DeadCodeCli`, `AiPass.kt`) **[repro]**
- [x] `deadLinesCount` inflated: if-without-else records then-block and if statement; counted per call; `checkIfCompletelyDead` records even without removal; inner classes counted twice **[repro]**
- [x] Always-true condition never reports its dead `else` (marked visited instead) **[repro]**
- [x] `AiPass.kt`: `index > 0` should be `>= 0`; methods/records removed while iterating the same list → CME swallowed by catch **[read]**
- [x] `AiMethodPass` runs per translation unit; `CpgAdapter` counters overwritten not accumulated; `deadCodeCount` not reset **[read]**
- [x] `TransformationUtil.disconnectFromPredecessor` is a stub; `getEntry(...).getFirst()` may throw **[read]**
- [x] Static `lastVisitedMethod` not cleaned on exception (no `finally`) → later runs see false recursion **[read]**
- [x] `countLinesInFile` failed for non-file URIs **[read]**
- [x] Debug `System.out.println` for every visited node in graphWalker **[read]**
- [x] `Case` node compares `valueStack.getLast()` with itself **[read]**
- [x] Unresolved reference hits `assert false` without pushing a value → stack misalignment without `-ea` **[read]**

## 4. Non-default domains

- [x] `IntInterval.biggerEqual` inverted: `[0] >= [5]` → true, `[10] >= [5]` → false **[unit]**
- [x] `IntIntervalValue(Set)` uses first/last in HashSet order instead of min/max (`{16,1}` → `[16,1]`) **[unit]**
- [x] `IntIntervalValue + String` returns int **[unit]**
- [x] `IntInterval`/`NumberSetValue` arithmetic saturates on overflow instead of wrapping (Java ints wrap) **[read]**
- [x] Interval/set domains have no long variant: `LongValue` is always exact-or-unknown **[design]** (now `LongIntervalValue`/`LongSetValue`, chosen by the int domain setting)
- [x] `NumberSetValue "=="` unsound (different sizes → false; `{1,2}=={1,2}` → true) **[unit]**
- [x] `NumberSetValue.copy()` shallow; `++`/overlap merging mutate shared intervals **[unit]**
- [x] Set merge with unknown float/int gives empty set (loses "unknown") **[read]**
- [x] `FloatSetValue` constructors set type `INT` **[unit]**
- [x] `CharSetValue "=="` on multi-element set → false; `copy()` shares set **[unit]**
- [x] `StringCharInclValue`: `"x"+5` adds `'.'`,`'0'` → `equals("x5")` false **[unit]**
- [x] `StringCharInclValue`: `setToUnknown` keeps stale `exactValue` **[read]**
- [x] `StringRegexValue`: `+` mutates left operand; number concat used `Double.toString` **[read]**
- [x] `StringRegexValue`: `parseInt`/`parseDouble` parse `"[1, 2]"`; `indexOf` copy-pasted from `isBlank`; `substring` ignores information; `RegexItem.merge` return values ignored; `List.of`/`Arrays.asList` mutated later; shallow `copy()`; `parseDouble` returns INT **[unit/read]**
- [x] `JavaLengthArray`: `push`/`pop`/`offer`/`clear` not tracked
- [x] `JavaLengthArray`: length object shared with constructor argument **[unit]**

## 5. Latent bugs and minor issues

- [x] `JavaArray` `contains`/`indexOf`/`remove` compare by identity (`contains(5)` → false) **[unit]**
- [x] `JavaArray` `peek`/`pop`/`push` use stack order for Queue/LinkedList/PriorityQueue **[unit]**
- [x] `JavaArray.merge` always discards contents (`other instanceof IJavaObject` is always true) **[unit]**
- [x] For-each binds loop variable to element 0 only **[read]** (latent: phase 1 marks the re-declared variable as changed; now the join of all elements)
- [x] `new int[2][3][4]` loses the third dimension **[read]**
- [x] `super(...)` arguments added to the constructor's own scope (may overwrite parameters) **[read]**
- [x] `new int[1_000_000]` creates a million element objects, deep-copied at every branch **[read]**
- [x] `EogNormalizer` re-walks the whole translation unit on every call/`new` **[read]**
- [x] `graphWalker` recurses once per node → stack overflow risk on long methods **[read]**
- [x] `StringValue` `"contentsEquals"` misspelled (`contentEquals`) **[read]**
- [x] `simplelogger.properties` uses invalid level `=on`; slf4j-simple only a test dependency **[read]**

## Found while fixing
- [x] `String.equals` used regex matching (`"abc".equals("a.c")` → true, `"(".equals("(")` → crash) **[repro]**
- [x] `String.valueOf(x)`, `Boolean.valueOf`, `Integer.max/min/compare/signum`, `Double.isNaN/max` unknown or crashing **[repro]**
- [x] `System.currentTimeMillis`/`nanoTime`/`Scanner.nextLong` returned `int` **[read]**
- [x] `new ArrayList<>()` etc. had unknown contents instead of being empty; copy constructor ignored; `ArrayDeque` not modelled **[repro]**
- [x] `stream()`/`filter`/`collect`/`map` returned or emptied the original list **[repro]**
- [x] Unknown list methods (`removeIf`, `replaceAll`) left contents known **[repro]**
- [x] `JavaLengthArray`: `add(index, e)` ignored, `size()` returned the shared length object, `null` length after merge → NPE **[read]**
- [x] `List.remove(i)` with unknown index kept contents; `remove(Object)` on unknown list returned `false` **[read]**
- [x] Dead branches of a method were reported even when another call executed them **[repro]**
- [x] Interval domain: `%`, bitwise, shifts, `min`/`max`, `compareTo` returned `VoidValue`; `int + double` truncated; `int + long` → ClassCastException **[repro]**
- [x] Set domain: `%`, unary `toString`/`~` unsupported; wrapped results now split into two intervals (`abs(x)` = `{MIN} ∪ [0, MAX]`) **[repro]**
- [x] `DoubleInterval` full range excluded ±Infinity; `inf - inf` bounds → assertion **[read]**
- [x] `Integer.MAX_VALUE`, `Long.*`, `Double.POSITIVE_INFINITY`, `Math.PI` etc. were unknown (static fields never reached the library model) **[repro]**
- [x] `Character.isDigit(c)` etc. → ClassCastException (no `Character`/`Long` models; primitive receivers cast to `JavaObject`) **[repro]**
- [x] `System`/`Random`/`Scanner` unknown fields threw **[read]**
- [x] Interval tests expected `Math.abs(x) >= 0` and no overflow in `x + 100`: wrong for Java (`Math.abs(MIN_VALUE) < 0`); expectations updated **[repro]**
- [x] Dead code was removed during the walk (before other calls ran it); now scheduled and applied after the analysis only for code no execution reached **[repro]**
- [x] Removing a dead `if`/loop dropped side effects of its condition/initializer (`if (i++ > 5)`, `for (i = 10; ...)`) **[repro]**
- [x] `setThenStatement(null)`/`setElseStatement(null)` are ignored by CPG v11: dead branches were never removed **[repro]**
- [x] Removal cast `getScope().getAstNode()` to `Block` (ClassCastException for statements not directly in a block) **[read]**
- [x] `AiPass`: one interpreter reused for all main files; `toString`/`equals` recorded as dead before the implicit-call exception **[read]**
- [x] EOG is not updated when dead code is removed from the AST (`TransformationUtil.disconnectFromPredecessor` is still a stub, no longer called) **[read]**
- [x] `switch` replaced the caller's variable store; no case selection; a switch without matching case crashed (`variables = null`) **[repro]**
- [x] `Case`/`Default` labels have CPG regions up to the end of the file: visiting one marked all following lines visited **[repro]**

- [x] `CharSetValue`: char + char computed as char, no comparisons/`++`, merge with `CharValue` threw **[repro]**
- [x] `StringCharInclValue`: `getInformation` always false even for exact strings; `+` with boolean/char/null → VoidValue; `==` → VoidValue; `Set` constructor put every char in "maybe"; merge of null and a string gave null **[repro]**
- [x] `StringRegexValue`: `Set` constructor concatenated the values; `startsWith`/`equals` compared positions after optional chars; `length` ignored optional chars in the middle; `==` with strings → VoidValue; `isNull` always false **[repro]**
- [x] `StringValue` ignored known strings of the other string domains as arguments **[read]**
- [x] `new T[n]` filled with unknown (`VoidValue`) instead of Java's defaults 0/false/'\0'/null; `new int[2][]` became an int array **[repro]**
- [x] A method call on a certainly-null object crashed the analysis (NPE in `StringValue`); now Java's NullPointerException: no result **[repro]**
- [x] `null == null` for objects was unknown; `StringValue.isNull` was always false **[repro]**
- [x] `NullValue ==` returned false for every non-`NullValue` operand (latent: `NullValue` is never created; the null literal is a null `JavaObject`) **[read]**
- [x] Removing a dead then branch left an `if` without then statement (invalid Java) that the walker could not analyse again; now an empty block wired into the EOG, edge order kept **[repro]**
- [x] Loops forgot every variable and field when their body contained an if: joining branch stores (`assignFrom`) and reading the this object for bookkeeping recorded changes; field writes are now recorded per field of the this object **[repro]**
- [x] Element writes to an array dropped its length **[read]**
- [x] `NumberSetValue` compared bounds as doubles: wrong above 2^53 (`MAX - 1 < MAX` false) **[unit]**
- [x] `(int)` of an unknown long and `int op long` lost the intervals of the operands **[repro]**

## Language features (README audit)

- [x] Static and instance initializer blocks were ignored: fields kept 0, code depending on them was reported dead **[repro]**
- [x] The walk stopped at the end of a do while body: nothing after the loop was analyzed; a field set after it in a called method made the caller's check dead **[repro]**
- [x] The walk stopped at the end of a nested block, a synchronized body and the try block of a try/finally **[repro]**
- [x] Catch clauses were never analyzed (no EOG edges into them): code only a catch makes reachable was reported dead **[repro]**
- [x] Loop conditions and for updates ran once: side effects in later iterations were lost (`while (i++ < n)` then `i == 2` dead) **[repro]**
- [x] For loops with two updates (`i++, j--`) threw "not supported" **[repro]**
- [x] Reading a number, boolean, char or string recorded a change: every variable read in a loop was unknown after it **[repro]**
- [x] The implicit return after a `do { ... } while (true)` hid the returned value **[read]**

- [x] Switch expressions (not translated by CPG): a declaration took a value left on the stack by an earlier statement, an assignment stopped the analysis **[repro]**
- [x] Initializer blocks left values on the value stack of the code that ran next **[repro]**
- [x] Calls ran the method CPG resolved, not the override of the object's class (a superclass method calling an overridden one; interface default methods in no fixed order) **[repro]**

## Soundness audit against real Java

Found by running small programs with real Java and comparing: no line that Java executes may be reported dead
(`SoundnessTest`, programs in `src/test/resources/java/ai/soundness/`). 111 of the first 254 programs failed before the fixes.
In brackets: one example program.

### Control flow
- [x] `finally` is skipped after a `return` or an exception in the try block (`finallyReturnValue`, `finallyAfterThrow`)
- [x] The state at an early `return` is dropped: changes made before it are lost for the caller (`ifReturnState`, `loopReturnState`)
- [x] The right operand of `&&` and `||` always runs, also when Java skips it (`scInc`, `scAssign`)
- [x] Exceptions thrown in a branch of a called method lose the state of the branch (`throwFromElse`)
- [x] `catch`: the state at exception points only covers the variables of the caller, not the heap (`throwInCallee`)
- [x] A receiver that may be null is not considered to throw (`npeCatch`, `maybeNull`)
- [x] Recursion: the results of the base cases and the changes of inner calls are lost (`recursionBase`, `recursionField`)
- [x] Side effects in `switch` expressions and `assert` are ignored (`switchExprEffect`, `assertEffect`)

### Classes and objects
- [x] Static fields are kept per object instead of per class (`staticShared`, `counterId`)
- [x] Static initializers run when an object is created, not when the class is first used (`staticLazy`, `staticInitOther`)
- [x] The implicit `super()` call is missing, field initializers run before the superclass constructor (`superImplicit`, `superFieldInit`)
- [x] Two branches that assign different objects lose aliasing or the class of one of them (`aliasBranch`, `polyBranch`)
- [x] Aliases created in a loop are lost (`aliasLoop`, `loopRefAlias`)
- [x] Writes to an array element with unknown index do not reach aliased rows and objects (`arrElemUnknownWrite`)
- [x] Fields of the outer instance are not found in inner classes (`innerClassOuter`)
- [x] Enum constants have no state, methods of constant bodies are ignored (`enumMutable`, `enumBodies`)
- [x] Hidden fields of a superclass share one slot with the field of the subclass (`fieldHiding`)

### Code called by code that is not analyzed
- [x] Lambdas, method references and anonymous classes never run (`lambdaMut`, `methodRefMut`, `anonMut`)
- [x] Methods only called from them are reported dead (`lambdaOnlyHelper`)
- [x] `toString`, `equals`, `compareTo` called by the library have no effect (`toStringImplicit`, `collSort`)
- [x] Library methods called with their full name or not modelled do not change their arguments (`sortQualified`, `sysArraycopy`)
- [x] Objects in maps, sets, `Optional`, streams and `Arrays.asList` lose their identity (`mapMut`, `optionalObj`, `asListWrite`)

### Numbers
- [x] `float` is computed as `double` (`floatEq`, `floatSum`)
- [x] `==` on boxed numbers compares values instead of references (`boxIdentity`)
- [x] `i += i++` uses the new instead of the old value of `i` (`compoundStatic`)

### Crashes
- [x] `Object` variables holding a string or a number in one branch and an object in the other (`instOf`)
- [x] Arrays with elements of different subclasses (`polyArray`)
- [x] `NaN` in the set domain (`nan`)

### Found after the rewrite
With 176 more small programs, and by running the Progpedia submissions with generated input and comparing the executed lines.
- [x] Nested `?:`: the state after the inner one was lost (`ternaryNested`)
- [x] Programs of a single letter class name: the class was taken for a type parameter (`overloadObj`, `copyCtor`)
- [x] Records with an additional constructor (`recordCustomCtor`)
- [x] `ArrayStoreException`, `ConcurrentModificationException`, a static initializer that throws (`storeExc`, `cme`, `classInitExc`)
- [x] Iterators of the program that only the library uses (`iterLib`)
- [x] Methods called by reflection (`reflectCall`)
- [x] `equals`, `indexOf`, `contains`: two unknown numbers were equal if they were the same analysis object (`sortFields`, `indexOfUnknown`)
- [x] `get()` on a list of lists returned a new list if the element was not known (`edges`)
- [x] `peek()` and `poll()` were never null if the size of the queue was not known (`whileRemove`, `bioLoop`)
- [x] Variables with the same name as a class (`varLikeClass`, `ownNameVar`)
- [x] AiMethodPass skipped constructors, so that their code was always reported as dead
- [x] AiMethodPass: static fields kept an old value where paths meet (`methodStaticLoop`, `methodStaticBranch`)
- [x] Continue on error: after an error only the first line of the method counted as executed, the rest of it and the methods it calls were reported as dead
- [x] Several classes with a main method in one file were an error (`multipleMains`, `multipleMainsInPackage`)
- [x] Main methods in several files: code that is dead for the first one was removed before the others were analyzed (`mainsInSeveralFiles`)
- [x] `main()` next to `main(String[])`: both were executed one after the other, so if the first never ends, the code of the second was dead (`mainOverload`)
