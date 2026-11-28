
import java.io.IOException;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ParserTestSuccessful {

    // @Objective: Test that peek returns the token at the requested offset without consuming it
    // @Input: A list of tokens with a first token of type T_INT and a second token of type T_IDENTIFIER
    // @Output: The first token is returned when peek(0) is called, and
    // the second token is returned when peek(1) is called, without consuming any tokens
    @Test
    void peekTestForOffset() {
        Token first = new Token(TokenType.T_INT, "aura");
        Token second = new Token(TokenType.T_IDENTIFIER, "score");
        // Create a parser with the tokens and an EOF token
        Parser parser = new Parser(Arrays.asList(
                first,
                second,

                new Token(TokenType.T_EOF, "")
        ));

        // Call peek with offsets 0 and 1 and assert that the correct tokens are returned
        // AssertSame is a function from the JUnit testing framework that checks if two references point to the same object in memory
        assertSame(first, parser.peek(0)); // aura
        assertSame(second, parser.peek(1)); // score
    }

    // @Objective: Test that peek returns T_EOF when the offset is past the end of the input
    // @Input: A list of tokens with a first token of type T_IDENTIFIER and a second token of type T_EOF
    // @Output: T_EOF is returned when peek is called with an offset of 1 or greater, without consuming any tokens
    @Test
    void peekTestForEOF() {
        // Create a parser with the tokens and an EOF token
        Parser parser = new Parser(Arrays.asList(
                new Token(TokenType.T_IDENTIFIER, "score"),
                new Token(TokenType.T_EOF, "")
        ));

        // Call peek with offsets 1 and 10 and assert that T_EOF is returned
        assertEquals(TokenType.T_EOF, parser.peek(1).getDatatype()); // EOF
        assertEquals(TokenType.T_EOF, parser.peek(10).getDatatype()); // Also EOF
    }

    // @Objective: Test that the parser reports an error when run is called without a prime function (main)
    // @Input: A list of tokens with only an EOF token
    // @Output: A ParserException of kind INVALID_FUNCTION with the message "No prime function found"
    @Test
    void runRequiresPrimeFunction() {
        // Create a parser with only an EOF token
        Parser parser = new Parser(Arrays.asList(
                new Token(TokenType.T_EOF, "")
        ));

        // The missing prime is reported like every other parser error (with its kind and image)
        ParserErrorHandler.ParserException exception =
                assertThrows(ParserErrorHandler.ParserException.class, parser::run);
        assertEquals(ErrorKind.INVALID_FUNCTION, exception.getErrorKind());
        assertTrue(exception.getMessage().contains("No prime function found"));
    }

    @Test
    void validCases1SnippetDoesNotThrow() throws IOException {
        assertSnippetDoesNotThrow("valid-cases1");
    }

    @Test
    void switchAndStructSnippetDoesNotThrow() throws IOException {
        assertSnippetDoesNotThrow("switch-and-struct");
    }

    @Test
    void scanSnippetDoesNotThrow() throws IOException {
        assertSnippetDoesNotThrow("valid-scan");
    }

    @Test
    void printSnippetDoesNotThrow() throws IOException {
        assertSnippetDoesNotThrow("valid-print");
    }

    @Test
    void arraySnippetDoesNotThrow() throws IOException {
        assertSnippetDoesNotThrow("valid-array");
    }

    @Test
    void emptyArrayListSnippetDoesNotThrow() throws IOException {
        assertSnippetDoesNotThrow("valid-array-empty-list");
    }

    @Test
    void charSnippetDoesNotThrow() throws IOException {
        assertSnippetDoesNotThrow("valid-char");
    }

    @Test
    void arithmeticExpressionsSnippetDoesNotThrow() throws IOException {
        assertSnippetDoesNotThrow("arithmetic-expressions");
    }


    // @Objective: Test that the parser does not throw any exceptions when parsing a valid code snippet
    // @Input: A code snippet id
    // @Output: No exceptions are thrown when parsing the code snippet
    private void assertSnippetDoesNotThrow(String id) throws IOException {
        Parser parser = new Parser(new Scanner(TestSnippetReaderParser.readSnippet(id)).tokenize());
        assertDoesNotThrow(parser::run);
    }
}