# Java Dead Code detecting Abstract Interpretation Engine

For debug, please run with `-ea` JVM flag.

All inputted code must be syntactically correct Java code that compiles without errors.

## Build

Maven: `mvn clean package`

## Code Structure

This module offers two passes for cpg.
The AiPass analyzes the whole cpg translation result.
The AiMethodPass analyzes every single method from a translation result independently.
Both of them use the AbstractInterpretation class, which is the main class in this module.

The analysis executes the syntax tree of the program on abstract values. `Interpreter` is the core, it uses
`StatementInterpreter`, `ExpressionInterpreter`, `CallInterpreter` (methods, constructors, lambdas, static initializers)
and `LibraryInterpreter` (everything from the Java library). The `State` holds the local variables and all objects
(`HeapObject`); variables hold references to them, so that two variables can share an object. Where paths of the program
meet, their states are joined; loops and recursion are repeated until the state does not change anymore.

If the analysis fails with an error, the error is thrown. With `AbstractInterpretation.setContinueOnError(true)` it is logged,
and every method is analyzed on its own instead. This finds less dead code, but still does not report live code.

## Supported language features

The goal is to never report code as dead that Java can execute. Where the analysis does not know what happens, it continues
with unknown values, so that it finds less dead code but does not report live code.

Only approximated, the analysis finds less dead code there:

- the bodies of `switch` expressions, local classes and enum constants, and other code that the CPG does not translate: only
  the variables they assign and the methods they call are considered, and their result is unknown
- library classes without a model: their results are unknown, and they may call every method of the objects they get
- collections other than lists and queues (maps, sets, streams, `Optional`): the objects in them are known, but not which
  one is returned
- objects created in a loop or by recursion: only the newest one is tracked separately, the older ones together
- values that change in a loop become unknown
- code in other threads: the fields it writes are unknown everywhere
- reflection: every method of the program may be called

Not modeled:

- `OutOfMemoryError` and other errors of the virtual machine, except for a `StackOverflowError` of a recursion
- files, system properties and similar influences can change results of the library, but not call code of the program
- when single methods are analyzed (AiMethodPass), every field and parameter is unknown

Input requirements:

- valid Java code: no class is found in a file with syntax errors
- at least one class with a `static void main` method with a body. If there are several, each of them may be started: only code that none of them executes is dead

## Usage Example

```java
import de.jplag.JPlag;
import de.jplag.JPlagResult;
import de.jplag.Language;
import de.jplag.exceptions.ExitException;
import de.jplag.java_cpg.JavaCpgLanguage;
import de.jplag.options.JPlagOptions;
import de.jplag.reporting.reportobject.ReportObjectFactory;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Set;

public static void main(String[] args) {
    Language language = new JavaCpgLanguage();
    File submissionsRoot = new File(".../submissionsFolders");
    Set<File> submissionDirectories = Set.of(submissionsRoot);
    JPlagOptions options = new JPlagOptions(language, submissionDirectories, Set.of());
    try {
        JPlagResult result = JPlag.run(options);
        File outDir = new File(System.getProperty("user.home") + "/Downloads/");
        ReportObjectFactory reportObjectFactory = new ReportObjectFactory(outDir);
        reportObjectFactory.createAndSaveReport(result);
        System.out.println("JPlag analysis finished. Report written to: " + outDir.getAbsolutePath());
    } catch (ExitException e) {
        System.err.println("JPlag exited with an error: " + e.getMessage());
    } catch (FileNotFoundException e) {
        System.err.println("I/O error: " + e.getMessage());
    }
}
```
