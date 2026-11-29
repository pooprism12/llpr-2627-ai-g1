import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Integration tests of the TAC generator: Scanner -> Parser -> TACGenerator
class TACGeneratorTest {

    // @Objective: The tests must not open the image windows, otherwise they wait for a click
    @BeforeAll
    static void disableWindows() {
        ParserErrorHandler.setShowWindows(false);
    }

    /*
    @objective: Compiles a program and returns its TAC instructions without the "(n)" numbering,
    so that the tests do not depend on the position of each instruction
    @parameters:
        code: Source code of the program (String)
    @return: The TAC instructions, e.g. "GE\ti, 3" (List<String>)
     */
    private List<String> compile(String code) throws IOException {
        Parser parser = new Parser(new Scanner(code).tokenize());
        parser.run();
        Path file = Files.createTempFile("tac-test", ".tac");
        try {
            new TACGenerator(parser.getRootAST()).writeTACFile(file.toString());
            List<String> instructions = new ArrayList<>();
            for (String line : Files.readAllLines(file)) {
                // Each line looks like "(12)   MOV\tx, 3": keep only what comes after ")   "
                instructions.add(line.substring(line.indexOf(")   ") + 4));
            }
            return instructions;
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // @Objective: A yeet array initialized with a text stores one char per position, without the $
    // @Input: yeet word ~ homo $hi$ slay
    // @Output: A vector of size 2 with "h" in position 0 and "i" in position 1
    @Test
    void yeetArrayInitializedWithText() throws IOException {
        List<String> tac = compile(
                "aura prime four twenty six\n" +
                "    yeet word ~ homo $hi$ slay\n" +
                "    serving 0 slay\n" +
                "seven\n");
        assertTrue(tac.contains("DECL\tword, vector[2]:string"));
        int first = tac.indexOf("ADDR\tword, 0");
        int second = tac.indexOf("ADDR\tword, 1");
        assertTrue(first != -1 && second != -1);
        assertTrue(tac.get(first + 1).endsWith(", \"h\""));
        assertTrue(tac.get(second + 1).endsWith(", \"i\""));
    }

    // @Objective: farming i to n runs while i < n, so the loop exits when i >= n
    // @Input: farming i to 3
    // @Output: The exit condition is GE i, 3 (not GT, which would run one extra time)
    @Test
    void farmingExitsWhenCounterReachesLimit() throws IOException {
        List<String> tac = compile(
                "aura prime four twenty six\n" +
                "    aura i homo 0 slay\n" +
                "    farming i to 3 six\n" +
                "        yap $i: $ , i slay\n" +
                "    seven\n" +
                "    serving 0 slay\n" +
                "seven\n");
        assertTrue(tac.contains("GE\ti, 3"));
        assertFalse(tac.contains("GT\ti, 3"));
    }

    // @Objective: A function is generated with FUNC / FORMAL / RET / ENDFUNC and called with PARAM / CALL
    // @Input: aura sq four aura x twenty, called as sq four 3 twenty
    // @Output: The declaration and the call instructions of sq
    @Test
    void functionDeclarationAndCall() throws IOException {
        List<String> tac = compile(
                "aura sq four aura x twenty six\n" +
                "    serving x * x slay\n" +
                "seven\n" +
                "aura prime four twenty six\n" +
                "    aura y homo sq four 3 twenty slay\n" +
                "    serving 0 slay\n" +
                "seven\n");
        assertTrue(tac.contains("FUNC\tsq"));
        assertTrue(tac.contains("FORMAL\tx, 0"));
        assertTrue(tac.contains("MUL\tx, x"));
        assertTrue(tac.contains("ENDFUNC\tsq"));
        assertTrue(tac.contains("PARAM\t3"));
        assertTrue(tac.contains("CALL\tsq, 1"));
        // The function is written before the label of prime, which is the target of the first JMP
        assertTrue(tac.indexOf("FUNC\tsq") < tac.indexOf("LABEL\t" + tac.get(0).substring(4)));
    }

    // @Objective: dip inside a cooking loop jumps to the label at the end of that loop
    // @Input: A cooking loop with a dip inside
    // @Output: A JMP to the same label that the JMPF of the loop condition uses to exit
    @Test
    void breakJumpsToTheEndOfTheLoop() throws IOException {
        List<String> tac = compile(
                "aura prime four twenty six\n" +
                "    aura i homo 0 slay\n" +
                "    cooking 5 lowdiff i six\n" +
                "        dip slay\n" +
                "    seven\n" +
                "    serving 0 slay\n" +
                "seven\n");
        String exitJump = null;
        for (String instruction : tac) {
            if (instruction.startsWith("JMPF")) {
                exitJump = instruction;
            }
        }
        assertNotNull(exitJump);
        String endLabel = exitJump.substring(exitJump.lastIndexOf(", ") + 2);
        assertTrue(tac.contains("JMP\t" + endLabel));
        assertTrue(tac.contains("LABEL\t" + endLabel));
    }

    // @Objective: yap writes each item (texts and expressions) and ends the line
    // @Input: yap $x = $ , x slay
    // @Output: WRITE "x = ", WRITE x and WRITELN, in this order
    @Test
    void printWritesEveryItem() throws IOException {
        List<String> tac = compile(
                "aura prime four twenty six\n" +
                "    aura x homo 7 slay\n" +
                "    yap $x = $ , x slay\n" +
                "    serving 0 slay\n" +
                "seven\n");
        int text = tac.indexOf("WRITE\t\"x = \"");
        int value = tac.indexOf("WRITE\tx");
        int end = tac.indexOf("WRITELN");
        assertTrue(text != -1 && text < value && value < end);
    }

    // @Objective: The recursive Fibonacci calls itself twice and returns the sum of both calls
    // @Input: The valid-fibonacci snippet
    // @Output: Inside FUNC fib ... ENDFUNC fib there are two CALL fib, 1 and an ADD of their results
    @Test
    void fibonacciIsRecursive() throws IOException {
        List<String> tac = compile(TestSnippetReaderParser.readSnippet("valid-fibonacci"));
        int start = tac.indexOf("FUNC\tfib");
        int end = tac.indexOf("ENDFUNC\tfib");
        assertTrue(start != -1 && start < end);
        List<String> body = tac.subList(start, end);
        assertEquals(2, body.stream().filter(i -> i.equals("CALL\tfib, 1")).count());
        assertTrue(body.contains("SUB\tn, 1"));
        assertTrue(body.contains("SUB\tn, 2"));
        assertTrue(body.stream().anyMatch(i -> i.startsWith("ADD\t(")));
        assertTrue(body.contains("RET\tn"));
        // prime calls both versions
        assertTrue(tac.contains("CALL\tfibIter, 1"));
    }
}