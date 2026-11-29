import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;

public class ParserTestFailure {
    // @Objective: The tests must not open the image windows, otherwise they wait for a click
    @BeforeAll
    static void disableWindows() {
        ParserErrorHandler.setShowWindows(false);
    }

    @Test
    void invalidVariableTypeSnippet() throws IOException {
        assertSnippetError("invalid-variable-type", ErrorKind.INVALID_TYPE);
    }

    @Test
    void functionsInvalidReturnSnippet() throws IOException {
        assertSnippetError("functions-invalid-return", ErrorKind.INVALID_TYPE);
    }

    @Test
    void functionsInvalidTypeSnippet() throws IOException {
        assertSnippetError("functions-invalid-type", ErrorKind.INVALID_TYPE);
    }

    @Test
    void functionsMissingClosingBracketSnippet() throws IOException {
        assertSnippetError("functions-missing-closing-bracket", ErrorKind.UNEXPECTED_TOKEN);
    }

    @Test
    void missingSlaySnippet() throws IOException {
        assertSnippetError("missing-slay", ErrorKind.UNEXPECTED_TOKEN);
    }

    @Test
    void invalidStructureFormatSnippet() throws IOException {
        assertSnippetError("invalid-structure-format", ErrorKind.UNEXPECTED_TOKEN);
    }

    @Test
    void unknownIdSnippet() throws IOException {
        assertSnippetError("unknown-id", ErrorKind.UNRECOGNIZED_VARIABLE);
    }

    @Test
    void ifElseMissingSnippet() throws IOException {
        assertSnippetError("if-else-missing", ErrorKind.UNEXPECTED_TOKEN);
    }

    @Test
    void functionsStrayCommaSnippet() throws IOException {
        assertSnippetError("functions-stray-comma", ErrorKind.INVALID_IDENTIFIER);
    }

    @Test
    void mixedTypeExpressionsSnippet() throws IOException {
        assertSnippetError("mixed-type-expressions", ErrorKind.INVALID_TYPE);
    }

    @Test
    void unknownLibrarySnippet() throws IOException {
        assertSnippetError("unknown-library", ErrorKind.INVALID_IMPORT);
    }

    @Test 
    void scopeIssuesSnippet() throws IOException {
        assertSnippetError("scope-issues", ErrorKind.UNRECOGNIZED_VARIABLE);
    }

    @Test
    void duplicateIdSnippet() throws IOException {
        assertSnippetError("duplicate-id", ErrorKind.DUPLICATE_DECLARATION);
    }

    @Test
    void shadowingNotAllowedSnippet() throws IOException {
        assertSnippetError("shadowing-not-allowed", ErrorKind.DUPLICATE_DECLARATION);
    }

    @Test
    void functionsNoParametersSnippet() throws IOException {
        assertSnippetError("functions-no-parameters", ErrorKind.INVALID_FUNCTION);
    }

    @Test
    void breakOutsideLoopOrSwitchSnippet() throws IOException {
        assertSnippetError("break-outside-loop-or-switch", ErrorKind.INVALID_DECLARATION);
    }

    @Test
    void invalidPrintQuotationSnippet() throws IOException {
        assertSnippetError("invalid-print-quotation", ErrorKind.UNEXPECTED_TOKEN);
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
    void invalidScanQuotationSnippet() throws IOException {
        assertSnippetError("invalid-scan-quotiation", ErrorKind.UNRECOGNIZED_VARIABLE);
    }

    @Test
    void reportsMultipleErrorsInOneFunction() throws IOException{
        assertSnippetError("multiple-errors", ErrorKind.UNRECOGNIZED_VARIABLE);
    }
    
    @Test
    void voidVariableSnippet() throws IOException {
        assertSnippetError("void-variable", ErrorKind.INVALID_TYPE);
    }

    @Test
    void primeMustBeAuraSnippet() throws IOException {
        assertSnippetError("prime-not-aura", ErrorKind.INVALID_FUNCTION);
    }

    @Test
    void arrayScalarInitSnippet() throws IOException {
        assertSnippetError("array-scalar-init", ErrorKind.INVALID_DECLARATION);
    }

    @Test
    void arraySizeZeroSnippet() throws IOException {
        assertSnippetError("array-size-zero", ErrorKind.INVALID_DECLARATION);
    }

    @Test
    void arrayIndexOutOfBoundsSnippet() throws IOException {
        assertSnippetError("array-index-out-of-bounds", ErrorKind.SEGMENTATION_FAULT);
    }

    @Test
    void charTooLongSnippet() throws IOException {
        assertSnippetError("char-too-long", ErrorKind.INVALID_DECLARATION);
    }

    // @Objective: Test that the error recovery skips a whole six ... seven, so one error is reported once
    // @Input: A snippet with one error inside an array list / inside the parameters of a function
    // @Output: Exactly one diagnostic, with the expected ErrorKind
    @Test
    void recoveryAfterErrorInArrayList() throws IOException {
        assertSingleError("recovery-array-list", ErrorKind.UNRECOGNIZED_VARIABLE);
    }

    @Test
    void recoveryAfterErrorInFunctionParameters() throws IOException {
        assertSingleError("recovery-function-parameters", ErrorKind.INVALID_IDENTIFIER);
    }

    @Test
    void recoveryAfterErrorFoundAtTheEndOfAStatement() throws IOException {
        assertSingleError("array-size-zero", ErrorKind.INVALID_DECLARATION);
    }

    private void assertSingleError(String id, ErrorKind expectedError) throws IOException {
        Parser parser = new Parser(new Scanner(TestSnippetReaderParser.readSnippet(id)).tokenize());
        assertThrows(ParserErrorHandler.ParserException.class, parser::run);
        assertEquals(1, parser.getDiagnostics().size());
        assertEquals(expectedError, parser.getDiagnostics().get(0).getErrorKind());
    }

    // @Objective: Test that the parser throws a ParserException with the expected ErrorKind
    // when parsing a code snippet with an error
    // @Input: A code snippet id and the expected ErrorKind
    // @Output: A ParserException is thrown with the expected ErrorKind
    private void assertSnippetError(String id, ErrorKind expectedError) throws IOException {
        Parser parser = new Parser(new Scanner(TestSnippetReaderParser.readSnippet(id)).tokenize());
        ParserErrorHandler.ParserException exception =
                assertThrows(ParserErrorHandler.ParserException.class, parser::run);
        assertEquals(expectedError, exception.getErrorKind());
    }
}
