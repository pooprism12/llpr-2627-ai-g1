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

## Lexical rules

- Every word must be separated by spaces (`x + 1`, not `x+1`).
- **Strings**: a `$` immediately followed by a non-space character opens a string,
  which ends at the next `$` and may contain spaces and line breaks: `$Hello World$`.
- A `$` followed by a space is a separate symbol (T_QUOTATION), used by `fanumtax $ stdio.h $`
  and `gimme $ % aura $ , x slay`. Because of this, `$ Hello$` is **not** a string.
- **Negative numbers**: use the unary minus with a space: `- 5`, `- x`. `-5` is a lexical error.
- Any word the DFA does not recognize (e.g. `3.`, `12abc`, `@`) is reported as a LEXICAL_ERROR
  with its line, and the program is not parsed.
- **Chars (`yeet`)**: a string with exactly one character is a `yeet` value: `yeet c homo $a$ slay`.
Longer texts can only be printed with `yap` or stored in a `yeet` array: `yeet word ~ homo $hello$ slay`.
- Strings are read with the same DFA as the rest of the tokens: the `ANY` column of `DFAtable.csv` lets any character stay inside a string.
- The language has no comments.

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
  TACGenerator.java         Three-address code generation
test/
  ScannerTest.java          Unit tests of the scanner
  DFATableTest.java         Unit tests of the DFA table
  SymbolTableTest.java      Unit tests of the symbol table
  ParserTestSuccessful.java Integration tests (scanner + parser) of valid programs
  ParserTestFailure.java    Integration tests of programs with errors
  TACGeneratorTest.java     Integration tests (scanner + parser + TAC)
test_snippets/
  test-codes-for-the-parser.txt
DFAtable.csv                DFA states and transitions
images/                     Error/report images
```

## Requirements

- Java JDK 21 or newer (the code uses `List.getFirst()`)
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

The scanner loads `DFAtable.csv`, so run the program from the repository root.

### Running the code examples

The compiler always reads the program from `code.txt` (in the repository root) and writes
the generated three-address code to `code.tac`.

- `code.txt` already contains a complete example (functions, recursion, arrays, conditionals and prints).
- More examples are in `test_snippets/test-codes-for-the-parser.txt`. Each one is between `# BEGIN <name>` and `# END <name>`. The ones that compile correctly are the `valid-*` snippets, `arithmetic-expressions` and `switch-and-struct`; the rest show a specific error (e.g. `duplicate-id`, `missing-slay`, `scope-issues`).

To run any example:
1. Copy the code between its `# BEGIN` and `# END` lines (without those lines) into `code.txt`.
2. Run `Main` (see the steps above).
3. If the program is valid, the tokens and the AST are printed and `code.tac` is generated.
   If not, an error window appears and the errors are listed in the console.

## Tests

The test suite contains unit tests (scanner, DFA table and symbol table) and integration tests: successful parsing cases and cases that expect specific semantic or syntax errors. Open the project in IntelliJ IDEA and run the JUnit test classes under `test/`, or configure JUnit 5 in the IDE of your choice.

Test snippets are separated with markers such as:

```text
# BEGIN valid-cases1
# END valid-cases1
```
## Team

Programming Languages project - AI Major, Group 1:
- Duna Meya i Mendoza : duna.meya@salle.url.edu
- Ryanne Kristoffer Uy : ryannekristoffer.uy@students.salle.url.edu
- Matthew Jude Vincent Vital : m.vital@salle.url.edu 
- Júlia Escoriza Pons : julia.escoriza@salle.url.edu
