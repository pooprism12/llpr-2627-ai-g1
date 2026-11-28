import java.io.IOException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Unit tests of the transition table of the DFA, loaded from DFAtable.csv
class DFATableTest {

    // Walks the DFA over a word and returns the final state (-1 if there is no transition)
    private int run(DFATable table, String word) {
        int state = table.startState();
        for (int i = 0; i < word.length() && state != -1; i++) {
            state = table.nextState(state, word.charAt(i));
        }
        return state;
    }

    // @Objective: The CSV is loaded and has a start state
    // @Input: DFAtable.csv
    // @Output: A valid start state, which is not final
    @Test
    void loadsTheCsv() throws IOException {
        DFATable table = DFATable.csvToTable("DFAtable.csv");
        assertTrue(table.startState() >= 0);
        assertNull(table.acceptToken(table.startState()));
    }

    // @Objective: An exact character transition goes to the keyword states
    // @Input: "slay"
    // @Output: The final state accepts T_SEMICOLON
    @Test
    void keywordState() throws IOException {
        DFATable table = DFATable.csvToTable("DFAtable.csv");
        assertEquals(TokenType.T_SEMICOLON, table.acceptToken(run(table, "slay")));
    }

    // @Objective: When there is no exact transition, the LETTER / DIGIT class is used
    // @Input: "x1"
    // @Output: T_IDENTIFIER
    @Test
    void classTransitions() throws IOException {
        DFATable table = DFATable.csvToTable("DFAtable.csv");
        assertEquals(TokenType.T_IDENTIFIER, table.acceptToken(run(table, "x1")));
    }

    // @Objective: A character without transition returns -1
    // @Input: "@" from the start state
    // @Output: -1
    @Test
    void noTransition() throws IOException {
        DFATable table = DFATable.csvToTable("DFAtable.csv");
        assertEquals(-1, table.nextState(table.startState(), '@'));
    }

    // @Objective: ANY only works inside a string: a space is part of $a b$ but not of a word
    // @Input: "$a b$" and "a b"
    // @Output: T_STRING_LIT for the first one, -1 for the second one
    @Test
    void anyOnlyInsideStrings() throws IOException {
        DFATable table = DFATable.csvToTable("DFAtable.csv");
        assertEquals(TokenType.T_STRING_LIT, table.acceptToken(run(table, "$a b$")));
        assertEquals(-1, run(table, "a b"));
    }
}