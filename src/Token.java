/*
Token produced by the scanner: stores its type, the text it was read from (lexeme)
and the line of the source code where it starts, used by the parser to report errors.
 */
public class Token {
    private TokenType datatype; // Type of the token (T_INT, T_IDENTIFIER, T_EOF...)
    private String value;       // Lexeme: the exact text read from the source code
    private final int line;     // Line of the source code where the token starts (used for error reporting)

    public Token(TokenType datatype, String value) {
        this(datatype, value, -1);
    }

    public Token(TokenType datatype, String value, int line) {
        this.datatype = datatype;
        this.value = value;
        this.line = line;
    }

    public TokenType getDatatype() {
        return datatype;
    }

    public String getValue() {
        return value;
    }

    public int getLine() {
        return line;
    }

    /*
    @objective: Text representation of the token, used to print the token list in Main
    @parameters: None
    @return: The type and the lexeme of the token, e.g. "T_INT (aura)" (String)
     */
    public String toString() {
        return datatype + " (" + value + ")";
    }
}
