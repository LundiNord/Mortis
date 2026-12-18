# Java Dead Code detecting Abstract Interpretation Engine

For debug, please run with `-ea` JVM flag.

**For now a lot of methods have a default switch case that throws an exception.
They will later be replaced with a default case that sets the value to unknown and returns an unknown value.**

All inputted code must be syntactically correct Java code that compiles without errors.

## Build

Maven: `mvn clean package`

## Code Structure

This module offers two passes for cpg.
The AiPass analyzes the whole cpg translation result.
The AiMethodPass analyzes every single method from a translation result independently.
Both of them use the AbstractInterpretation class, which is the main class in this module.

## Explicitly not supported language features

Using one of these features stops the analysis with a `JavaLanguageFeatureNotSupportedException`:

- System.exit calls
- `continue`, and `break` in loops, in classic `case X:` switches and with labels (arrow switches `case X ->` are supported)
- the conditional operator `a ? b : c`
- Iterators
- Comparator objects (`new Comparator<>() {...}`)

Modeled imprecisely, but without reporting live code as dead:

- exception types are not modeled: a catch clause runs if its try block reaches a point where an exception can be thrown
  (a `throw`, also in a called method, a library call, an array access, an integer division, a cast), starting with the
  state at these points; a try block without such a point skips its catch clauses
- switch expressions (`int r = switch ...`) give an unknown value
- lambdas, method references and streams give unknown values
- recursion gives unknown values

Not modeled:

- a `NullPointerException` is only considered where the receiver is known to be null: a value that may be null is
  treated like one that is not

Input requirements:

- exactly one class with a `static void main` method with a body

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
