import java.io.*;
import java.util.*;
import java.util.List;


public class Parser {
    private int pos = 0;
    // Final to make it a constant
    private final List<Token> tokens;

    private String line;
    private Scanner scan;
    private int[] vars;
    private String[] vars_id;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;

        line = "";
        scan = new Scanner(System.in);
        vars = new int[256];
        vars_id = new String[256];

        for (int i = 0; i < 256; i++) {
            vars[i] = 0;
            vars_id[i] = "";
        }
    }

    // *****************
    // HELPERS
    // *****************

    /*
     * Returns the next token in the list without consuming it
     */
    public Token peek(int offset) {
        int i = pos + offset;
        if (i >= tokens.size()-1) {
            return new Token(TokenType.T_EOF, ""); // end of file
        }
        return tokens.get(i);
    }

    /*
    Return the token of the current position, without any offset
     */
    private Token current() {
        return peek(0);
    }


    /*
     * Checks if the current token matches the given type
     */
    private boolean checkType(TokenType type) {
        if (current().getDatatype() == type) {
            return true;
        }
        return false;
    }

    /*
    Advance one position of your token list and return the token of the current position
     */
    private Token advance() {
        Token t = current();
        pos++;
        return t;
    }

    /*
    Check if the current token is t before consuming it and moving to the next token in the list
    */
    private boolean match(TokenType t) {
        if (checkType(t)) {
            advance();
            return true;
        }
        return false;
    }

    /*
    The expected token is t, if the current token is t, consume it and move to the next token in the list, otherwise throw an error
     */
    private Token expect(TokenType t) {
        if (checkType(t)) {
            return advance();
        }
        throw new RuntimeException("Expected token of type " + t);
    }

    /*
    Check if the type is the one required for a type declaration, if it is, return true, otherwise return false
     */
    private boolean isTypeStart() {
        switch(current().getDatatype()) {
            case T_INT:
            case T_FLOAT:
            case T_CHAR:
            case T_VOID:
            case T_CONSTANT:
            case T_BOOLEAN:
                return true;
            default:
                return false;
        }
    }

    /*
     * Runs the parser
     * @throws IOException if an I/O error occurs
     */
    public void run() throws IOException {
        String token;

        System.out.println("Welcome to Programming Languages...");

        token = getToken();
        parseCode(token);
    }

    private void parseCode(String token) throws IOException {
        do {
            parseStmt(token, true); // TODO: It would be parse<token for <>>
            token = getToken();
        } while (!token.equals("."));
    }

    private void parseStmt (String token, boolean isStmt) {
        symbol = getNextSymbol;

    }


}
