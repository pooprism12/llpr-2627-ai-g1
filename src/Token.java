public class Token {
    private TokenType datatype;
    private String value;
    private final int line;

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



    public String toString() {
        return datatype + " (" + value + ")";
    }
}
