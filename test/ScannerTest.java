import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Unit tests of the Scanner: each test checks the tokens of a small input, without the parser
class ScannerTest {

    // Returns the tokens of the input (always ending with T_EOF)
    private List<Token> scan(String input) {
        return new Scanner(input).tokenize();
    }

    // Checks the types of the tokens, without the final T_EOF
    private void assertTypes(String input, TokenType... expected) {
        List<Token> tokens = scan(input);
        assertEquals(expected.length + 1, tokens.size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], tokens.get(i).getDatatype());
        }
        assertEquals(TokenType.T_EOF, tokens.get(expected.length).getDatatype());
    }

    // @Objective: Keywords are recognized as their own tokens
    // @Input: The header of the prime function
    // @Output: T_INT T_MAIN T_OPEN_PARENTHESIS T_CLOSED_PARENTHESIS T_OPEN_BRACKET
    @Test
    void keywords() {
        assertTypes("aura prime four twenty six",
                TokenType.T_INT, TokenType.T_MAIN, TokenType.T_OPEN_PARENTHESIS,
                TokenType.T_CLOSED_PARENTHESIS, TokenType.T_OPEN_BRACKET);
    }

    // @Objective: A word that starts like a keyword but is longer or shorter is an identifier
    // @Input: "au" (prefix of aura) and "auras" (aura + s)
    // @Output: T_IDENTIFIER for both
    @Test
    void keywordPrefixesAreIdentifiers() {
        assertTypes("au auras", TokenType.T_IDENTIFIER, TokenType.T_IDENTIFIER);
    }

    // @Objective: fr? (with the question mark) is the boolean type
    // @Input: "fr?"
    // @Output: T_BOOLEAN
    @Test
    void booleanTypeWithQuestionMark() {
        assertTypes("fr?", TokenType.T_BOOLEAN);
    }

    // @Objective: Integer and float literals
    // @Input: "42 3.14"
    // @Output: T_INT_LIT T_FLOAT_LIT
    @Test
    void numbers() {
        assertTypes("42 3.14", TokenType.T_INT_LIT, TokenType.T_FLOAT_LIT);
    }

    // @Objective: Words that end in a non-final state or have no transition are not valid
    // @Input: "3." (number without decimals), "12abc" and "@"
    // @Output: T_NO_STATE for the three of them
    @Test
    void invalidWords() {
        assertTypes("3. 12abc @", TokenType.T_NO_STATE, TokenType.T_NO_STATE, TokenType.T_NO_STATE);
    }

    // @Objective: Operators and symbols
    // @Input: "+ - * / % , ~ !"
    // @Output: their token types
    @Test
    void symbols() {
        assertTypes("+ - * / % , ~ !",
                TokenType.T_PLUS, TokenType.T_MINUS, TokenType.T_STAR, TokenType.T_SLASH,
                TokenType.T_PERCENT, TokenType.T_COMMA, TokenType.T_ARRAY, TokenType.T_NOT);
    }

    // @Objective: A string can contain spaces and symbols, and it is a single token
    // @Input: "yap $Hello, world: 100%!$ slay"
    // @Output: T_PRINT T_STRING_LIT T_SEMICOLON, and the string keeps its text
    @Test
    void stringWithSpaces() {
        List<Token> tokens = scan("yap $Hello, world: 100%!$ slay");
        assertTypes("yap $Hello, world: 100%!$ slay",
                TokenType.T_PRINT, TokenType.T_STRING_LIT, TokenType.T_SEMICOLON);
        assertEquals("$Hello, world: 100%!$", tokens.get(1).getValue());
    }

    // @Objective: A $ followed by a space is a quotation, not a string
    // @Input: "fanumtax $ stdio.h $"
    // @Output: T_INCLUDE T_QUOTATION T_IDENTIFIER T_QUOTATION
    @Test
    void quotationAndLibraryName() {
        assertTypes("fanumtax $ stdio.h $",
                TokenType.T_INCLUDE, TokenType.T_QUOTATION, TokenType.T_IDENTIFIER, TokenType.T_QUOTATION);
    }

    // @Objective: Only known libraries are accepted with ".h"
    // @Input: "foo.h"
    // @Output: T_NO_STATE
    @Test
    void unknownLibraryName() {
        assertTypes("foo.h", TokenType.T_NO_STATE);
    }

    // @Objective: A string that is never closed is an error
    // @Input: "yap $Hello slay"
    // @Output: T_PRINT T_ERROR
    @Test
    void unclosedString() {
        assertTypes("yap $Hello slay", TokenType.T_PRINT, TokenType.T_ERROR);
    }

    // @Objective: Every token keeps its line, also after a string with a line break
    // @Input: a string in lines 1-2 and slay in line 3
    // @Output: lines 1, 3 and the EOF in line 3
    @Test
    void lineNumbers() {
        List<Token> tokens = scan("$first\nsecond$\nslay");
        assertEquals(1, tokens.get(0).getLine());
        assertEquals(TokenType.T_SEMICOLON, tokens.get(1).getDatatype());
        assertEquals(3, tokens.get(1).getLine());
    }

    // @Objective: An empty input only has the end of file
    // @Input: only spaces and line breaks
    // @Output: T_EOF
    @Test
    void emptyInput() {
        assertTypes("  \n\t  ");
    }
}