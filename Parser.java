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
    private Token expect(TokenType t, String ID) {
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
        while(checkType(TokenType.T_EOF) == false) {
            parseImport(token, true);
        }
        // TODO: the struct has to be parsed differently

        // Global variables and functions both begin with <type> <ID>
        // So only difference is the token after the ID
        // If it is a semicolon, then it is a global variable, if it is an open parenthesis, then it is a function
        // Also whether the main has been seen yet or not
        boolean primeSeen = false;
        while(!checkType(TokenType.T_EOF)) {
            if (!isTypeStart()) {
                throw new RuntimeException("Unexpected token: " + current().getValue() + "Expected global variable or function");
            }

            parseType(); // TODO

            Token name = expect(TokenType.T_IDENTIFIER, "name"); // The ID
            if (match(TokenType.T_SEMICOLON)) {
                // Global variable declaration
                parseVarDeclare(); // TODO
            } else if (match(TokenType.T_OPEN_PARENTHESIS)) {
                // Function declaration
                parseFuncDeclare(); // TODO
                if (name.getValue().equals("prime")) {
                    if (primeSeen) {
                        throw new RuntimeException("Multiple prime functions found");
                    }
                    primeSeen = true;
                }
            } else {
                throw new RuntimeException("Unexpected token: " + current().getValue());
            }
        }
        if (!primeSeen) {
            throw new RuntimeException("No prime function found");
        } else {
            System.out.println("Parsing completed successfully.");
        }

    }

    // <import> ::= T_INCLUDE $ <identifier> $
    private void parseImport (String token, boolean isStmt) {
        expect(TokenType.T_INCLUDE, "fanumtax");
        expect(TokenType.T_STRING, "$");
        expect(TokenType.T_SEMICOLON, "ID");
        expect(TokenType.T_STRING, "$");
    }

    // <while-statement> ::= T_WHILE (<condition-list>) <block>
    private void parseWhile() {
        expect(TokenType.T_WHILE, "cooking");
        expect(TokenType.T_OPEN_PARENTHESIS, "four");
        parseConditionList();
        expect(TokenType.T_CLOSED_PARENTHESIS, "twenty");
        parseBlock();
    }

    // <for-statement> ::= T_FOR <identifier> <integer> T_TO <identifier> <block>
    private void parseFor() {
        expect(TokenType.T_FOR, "farming");
        expect(TokenType.T_IDENTIFIER, "asdjasdfadhsf");
        expect(TokenType.T_INT_LIT, "a start number or smth idk");
        expect(TokenType.T_TO, "to");
        expect(TokenType.T_IDENTIFIER, "sixseventungtungsahurgods");
        parseBlock();
    }

    private void parseConditionList() {
//        parseIf();
//        parseBlock();
//        expect(TokenType.T_ELIF, "tungtung");
//        parseConditionList();
//        parseBlock();
//        expect(TokenType.T_ELSE, "sahur");
//        parseBlock();
    }

    // <block> ::= T_OPEN_BRACKET <statement> T_CLOSE_BRACKET
    private void parseBlock() {
        expect(TokenType.T_OPEN_BRACKET, "six");
        while (!checkType(TokenType.T_CLOSE_BRACKET)) {
            parseStatement();
        }
        expect(TokenType.T_CLOSE_BRACKET, "seven");
    }

    // <statement> ::= <variable-declaration> | <assignment> | <if-statement>
    //               | <while-statement> | <for-statement>
    //               | <return-statement> | <print-statement>
    private void parseStatement() {
        if (isTypeStart()) {
            parseType();
            expect(TokenType.T_IDENTIFIER, "var name");
            parseVarDeclare();
            return;
        }

        switch (current().getDatatype()) {
            case T_IDENTIFIER:
                parseAssignment();
                break;
            case T_IF:
                parseIf();
                break;
            case T_WHILE:
                parseWhile();
                break;
            case T_FOR:
                parseFor();
                break;
            case T_RETURN:
                parseReturn();
                break;
            case T_PRINT:
                parsePrint();
                break;
            default:
                throw new RuntimeException("Expected a statement but got '" + current().getValue() + "'");
        }
    }

    // <assignment> ::= <identifier> T_EQUAL <expression> T_SEMICOLON
    private void parseAssignment() {
        expect(TokenType.T_IDENTIFIER, "var name");
        expect(TokenType.T_EQUAL, "homo");
        parseExpression();
        expect(TokenType.T_SEMICOLON, "slay");
    }

    // <if-statement> ::= T_IF (<condition-list>) <block> <else-if_list> <else>
    private void parseIf() {
        boolean hasElif = false;
        expect(TokenType.T_IF, "tung");
        expect(TokenType.T_OPEN_PARENTHESIS, "four");
        parseConditionList();
        expect(TokenType.T_CLOSED_PARENTHESIS, "twenty");
        parseBlock();
        if(match(TokenType.T_ELIF)) {
            hasElif = true;
        }
        if (hasElif){
            expect(TokenType.T_ELIF, "tungtung");
            parseBlock();
        }
        // <else-if_list> ::= <else-if> <else-if_plus>
        // <else-if_plus> ::= <else-if_list> | ε
        // <else-if> ::= T_ELSE_IF (<condition-list>) <block>

        // <else> ::= T_ELSE <block>
        // req: every tung must end with sahur (if must end with else)
        expect(TokenType.T_ELSE, "sahur");
        parseBlock();
    }

    // <return-statement> ::= T_RETURN <expression> T_SEMICOLON
    private void parseReturn() {
        expect(TokenType.T_RETURN, "serving");
        expect(TokenType.T_IDENTIFIER, "var name");
        expect(TokenType.T_SEMICOLON, "slay");
    }


    private void parseVariableInStmt() {
        if (match(TokenType.T_STRING_INSTMT)) {
            expect(TokenType.T_IDENTIFIER, "var name");
        } else if (match(TokenType.T_INT_INSTMT)) {
            expect(TokenType.T_IDENTIFIER, "var name");
        } else if (match(TokenType.T_FLOAT_INSTMT)) {
            expect(TokenType.T_IDENTIFIER, "var name");
        } else {
            throw new RuntimeException("Expected a variable in statement but got '" + current().getValue() + "'");)) {

        }
    }


    // <print-statement> ::= T_PRINT <expression> T_SEMICOLON
    private void parsePrint() {
        boolean percentage = false;
        expect(TokenType.T_PRINT, "yap");
        expect(TokenType.T_OPEN_PARENTHESIS, "(");
        expect(TokenType.T_QUOTATION, "$");
        expect(TokenType.T_STRING, "string literal");
        if (expect(TokenType.T_PERCENT, "percentage") == null) {
            percentage = false;
        } else {
            percentage = true;
            parseVariableInStmt();
        }
        expect(TokenType.T_QUOTATION, "$");
        expect(TokenType.T_CLOSED_PARENTHESIS, ")");
        expect(TokenType.T_SEMICOLON, "slay");
    }

    // <type> ::= T_INT | T_CONSTANT T_INT
    //          T_FLOAT | T_CONSTANT T_FLOAT
    //          T_BOOLEAN | T_CONSTANT T_BOOLEAN
    //          T_CHAR | T_CONSTANT T_CHAR
    //          T_VOID

    private void ParseStatement(int kind) {
        switch (kind) {
            case 1:
                parseVarDeclare();
                break;
            case 2:
                parseAssignment();
                break;
            case 3:
                parseIf();
                break;
            case 4:
                parseWhile();
                break;
            case 5:
                parseFor();
                break;
            case 6:
                parseReturn();
                break;
            case 7:
                parsePrint();
                break;
            default:
                throw new RuntimeException("Expected a statement but got '" + current().getValue() + "'");
        }
        return null;

    }
    private Token parseType() {
        boolean isConstant = match(TokenType.T_CONSTANT);

        switch(current().getDatatype()) {
            case T_INT:
            case T_FLOAT:
            case T_BOOLEAN:
            case T_CHAR:
                return advance();
            case T_VOID:
                // checks if "const void" ts not allowed
                if (isConstant) {
                    throw new RuntimeException("Unexpected token: " + current().getValue() + "void cannot be locked");
                }
                return advance();
            default:
                throw new RuntimeException("Expected a type but got '" + current().getValue() + "'");
        }
    }

    // <variable-declaration> ::= <type> <identifier> T_SEMICOLON
    //      | <type> <identifier> T_EQUAL <expression> T_SEMICOLON
    //
    // <assignment> ::= <identifier> T_EQUAL <expression> T_SEMICOLON
    private void parseVarDeclare() {
        // homo is equal sign
        if (match(TokenType.T_EQUAL)) {
            parseExpression(); // TODO
        }
        expect(TokenType.T_SEMICOLON, "slay");
    }

    private void parseExpression() {
        // TODO
    }

    private Token parseFuncDeclare(String token) {

    }

}
