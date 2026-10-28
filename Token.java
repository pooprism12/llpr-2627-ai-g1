public class Token {
    private TokenType datatype;
    private String value;

    public Token(TokenType datatype, String value) {
        this.datatype = datatype;
        this.value = value;
    }

    public TokenType getDatatype() {
        return datatype;
    }

    public String getValue() {
        return value;
    }

    public String toString() {
        return datatype + " (" + value + ")";
    }
}
