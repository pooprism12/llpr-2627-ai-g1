# Custom Language Compiler

This project is a Java implementation of a scanner and recursive-descent parser for a small custom programming language. The language uses meme-inspired keywords, for example `aura` for `int`, `homo` for `=`, `slay` for `;`, and `seven` for closing a block.

The program performs the following:

- Reads source code and splits it into tokens using a DFA loaded from `DFAtable.csv`
- Parses declarations, expressions, functions, conditions, loops, switches, arrays, structs, and imports
- Builds an abstract syntax tree
- Uses a scoped symbol table for variables and functions
- Checks types, duplicate declarations, scope, return statements, and other semantic rules
- Produces descriptive parser errors and, for some errors, an image-based warning

## Example

```text
aura prime four twenty six
    aura blewxji homo 2 slay
    aura n homo 32 slay
    aura r slay

    serving 0 slay
seven
```

`prime` identifies the main function. Additional language examples and negative test cases are available in `test_snippets/test-codes-for-the-parser.txt`.

## Project structure

```text
src/
  Main.java                 Entry point
  Scanner.java              Lexical analysis
  DFATable.java             DFA transition table
  Parser.java               Recursive-descent parser
  SymbolTable.java          Scoped identifier storage
  ParserErrorHandler.java   Parser diagnostics
  TreeNode.java             Abstract syntax tree nodes
test/
  ScannerTest.java
  ParserTestSuccessful.java
  ParserTestFailure.java
test_snippets/
  test-codes-for-the-parser.txt
DFAtable.csv                DFA states and transitions
images/                     Error/report images
```

## Requirements

- Java JDK 17 or newer
- JUnit 5 for the tests
- IntelliJ IDEA is recommended because the repository includes an IntelliJ project configuration

## Build and run

### IntelliJ IDEA (recommended)

1. Open the project folder in IntelliJ IDEA.

2. Wait for the project indexing to finish.

3. Navigate to src/Main.java.

4. Right-click the Main class and select Run 'Main.main()'.

5. IntelliJ will automatically compile and execute the project.

### Terminal (alternative)

If you prefer running the project manually using PowerShell:
From the repository root in PowerShell:

```powershell
javac -encoding UTF-8 -d out\production\llpr-2627-ai-g1 src\*.java
java -cp out\production\llpr-2627-ai-g1 Main
```

The scanner loads `DFATable.csv`, so run the program from the repository root.

## Tests

The test suite contains successful parsing cases and cases that expect specific semantic or syntax errors. Open the project in IntelliJ IDEA and run the JUnit test classes under `test/`, or configure JUnit 5 in the IDE of your choice.

Test snippets are separated with markers such as:

```text
# BEGIN valid-cases1
# END valid-cases1
```
## Team

Programming Languages project - AI Major, Group 1:
- Duna Meya i Mendoza: duna.meya
