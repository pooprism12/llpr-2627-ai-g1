import java.io.*;
import java.util.*;
import java.util.List;

public class Parser {
    private int pos = 0;
    // Final to make it a constant
    private final List<Token> tokens;
    private final List<Includes> includes = new ArrayList<>();
    private final ParserErrorHandler errors = new ParserErrorHandler();
    private final SymbolTable symbols = new SymbolTable();
    private TreeNode rootAST;

    // Information about the function that is being parsed, used to check the serving statements
    private TokenType currentFunctionType = null;   // Return type of the current function (null = outside a function)
    private boolean servingSeen = false;            // Whether the current function has a serving statement

    private String line;
    private Scanner scan;
    private int[] vars;
    private String[] vars_id;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;

        line = "";
        scan = new Scanner(System.in.toString());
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
        if (t == TokenType.T_IDENTIFIER) {
            throw errors.invalidIdentifier(current());
        }
        throw errors.unexpectedToken(t, current());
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
    @objective: Validates an identifier and stores it in the symbol table of the current scope.
    If the name was already declared in the current scope, it throws a duplicate declaration error.
    @parameters:
        name: Token with the name of the identifier (Token)
        type: Token with the declared type (Token)
        kind: Whether it is a variable, a parameter or a function (SymbolKind)
        isConstant: Whether it was declared with "locked" (boolean)
    @return: None
     */
    private Symbol declareSymbol(Token name, Token type, SymbolKind kind, boolean isConstant) {
        errors.validateIdentifier(name);
        Symbol symbol = new Symbol(name.getValue(), type.getDatatype(), kind, isConstant, name);

        if (!symbols.declare(symbol)) {
            throw errors.duplicateDeclaration(name);
        }

        return symbol;
    }

    /*
    @objective: Looks for a variable or parameter in the symbol table when it is used.
    If it is not declared in any open scope, or it is a function, it throws an error.
    @parameters:
        name: Token with the name of the identifier being used (Token)
    @return: The symbol of the variable or parameter (Symbol)
     */
    private Symbol lookupVariable(Token name) {
        Symbol symbol = symbols.lookup(name.getValue());
        if (symbol == null) {
            throw errors.unrecognizedVariable(name);
        }
        if (symbol.getKind() == SymbolKind.FUNCTION) {
            throw errors.invalidFunction("'" + name.getValue() + "' is a function, not a variable", name);
        }
        return symbol;
    }

    /*
    @objective: Checks the types of an arithmetic operation (+ - * / %).
    Both operands must be numbers of the same type (no implicit conversions)
    and the modulo can only be used with integers.
    @parameters:
        left: Type of the left operand (TokenType)
        right: Type of the right operand (TokenType)
        operator: Token of the operator, used for the error messages (Token)
    @return: The type of the result of the operation (TokenType)
     */
    private TokenType checkArithmetic(TokenType left, TokenType right, Token operator) {
        if (left != TokenType.T_INT && left != TokenType.T_FLOAT) {
            throw errors.invalidDeclaration("Arithmetic operations need numbers", operator);
        }
        if (right != left) {
            throw errors.typeMismatch(left, right, operator);
        }
        if (operator.getDatatype() == TokenType.T_PERCENT && left != TokenType.T_INT) {
            throw errors.typeMismatch(TokenType.T_INT, left, operator);
        }
        return left;
    }

    /*
    @objective: Checks that the value assigned to a variable has exactly its type
    @parameters:
        variable: The symbol of the variable that receives the value (Symbol)
        valueType: The type of the expression being assigned (TokenType)
        name: Token with the name of the variable, used for the error messages (Token)
    @return: None
     */
    private void checkAssignment(Symbol variable, TokenType valueType, Token name) {
        if (variable.getType() != valueType) {
            throw errors.typeMismatch(variable.getType(), valueType, name);
        }
    }

    /*
     * Runs the parser
     * @throws IOException if an I/O error occurs
     */
    public void run() throws IOException {
        System.out.println("Welcome to Programming Languages...");
        parseCode();
    }

    /*
        @objective: Builds a node on top of the current grammar tree that was parsed so far.
        @parameters:
            operator: Token of the operator
            right: The new grammar on the right side that is being parsed
            check: The tokentype of the result of the evaluation of its leaves
            curr_tree: Current grammar tree before parsing of new grammar
            type: Type of grammar the node will be used for in the TAC
            @return: New node containing the sub tree and new nodes built on top of it
    */
    private TreeNode createSubTree(Token operator, TreeNode right, TokenType check, TreeNode curr_tree, GrammarType type) {
        List<TreeNode> leaves = new ArrayList<>();
        leaves.add(curr_tree);
        leaves.add(right);

        return new TreeNode(type, operator, leaves, check);
    }

    private void parseCode() {
        List<TreeNode> leaves = new ArrayList<>();
        while (checkType(TokenType.T_INCLUDE)) {
            leaves.add(parseImport());
        }
        // TODO: the struct has to be parsed differently

        // Global variables and functions both begin with <type> <ID>
        // So only difference is the token after the ID
        // If it is a semicolon, then it is a global variable, if it is an open parenthesis, then it is a function
        // Also whether the main has been seen yet or not
        boolean primeSeen = false;

        while(!checkType(TokenType.T_EOF)) {
            if (checkType(TokenType.T_STRUCT)) {
                throw errors.invalidStruct("Invalid or unsupported struct declaration", current());
            }
            if (!isTypeStart()) {
                throw errors.invalidDeclaration(
                        "Expected global variable or function", current());
            }

            boolean isConstant = checkType(TokenType.T_CONSTANT);
            Token type = parseType();

            Token name;
            if (checkType(TokenType.T_MAIN)) {
                name = advance();
            } else {
                name = expect(TokenType.T_IDENTIFIER, "name");
            }

            if (checkType(TokenType.T_OPEN_PARENTHESIS) ) {
                // The function is declared before its body so that it can call itself
                if (name.getDatatype() != TokenType.T_MAIN) {
                    declareSymbol(name, type, SymbolKind.FUNCTION, isConstant);
                }
                leaves.add(parseFuncDeclare(type, name));
                if (name.getDatatype() == TokenType.T_MAIN) {
                    if (primeSeen) {
                        throw errors.invalidFunction("Multiple prime functions found", name);
                    }
                    primeSeen = true;
                }
            } else {
                Symbol symbol = declareSymbol(name, type, SymbolKind.VARIABLE, isConstant);
                parseArraySuffix(symbol);
                leaves.add(parseVarDeclare(name, isConstant));
            }
        }
        if (!primeSeen) {
            throw new RuntimeException("No prime function found");
        } else {
            System.out.println("Parsing completed successfuly. HELLOHELLOHELLO");
            errors.showSuccess();
        }
        rootAST = new TreeNode (GrammarType.PROGRAM, null, leaves, null);
    }

    // <import> ::= T_INCLUDE T_QUOTATION <identifier> T_QUOTATION
    private TreeNode parseImport() {
        // Except the format of an include, treated as an identifier
        expectImport(TokenType.T_INCLUDE);
        expectImport(TokenType.T_QUOTATION);
        Token name = expectImport(TokenType.T_IDENTIFIER);
        // Check whether the "include" is recognized or not,
        // // if it is not recognized then throw an error
        Includes include = Includes.fromName(name.getValue());
        if (include == Includes.T_UNKNOWN) {
            throw errors.invalidImport("Unknown include '" + name.getValue() + "'", name);
        }
        // End the quotation, and if it is an existing,
        //
        expectImport(TokenType.T_QUOTATION);
        includes.add(include);
        return new TreeNode(GrammarType.IMPORT, name, new ArrayList<>(), null);
    }

    private Token expectImport(TokenType type) {
        if (checkType(type)) {
            return advance();
        }
        throw errors.invalidImport("Expected token of type " + type, current());
    }

    // reject a whole array where only a single value is needed
    private void rejectWholeArray(TreeNode node, Token error) {
        if (node.getGrammarType() == GrammarType.ARRAY_USED) {
            throw errors.invalidDeclaration("A whole array cannot be used here. Use ~ to pick one element", error);
        }
    }

    // <while-statement> ::= T_WHILE (<condition-list>) <block>
    private TreeNode parseWhile() {
        List<TreeNode> leaves = new ArrayList<>();
        expect(TokenType.T_WHILE, "cooking");
        expect(TokenType.T_OPEN_PARENTHESIS, "four");
        leaves.add(parseConditionList());
        expect(TokenType.T_CLOSED_PARENTHESIS, "twenty");
        leaves.add(parseBlock());
        return new TreeNode(GrammarType.WHILE, null, leaves, null);
    }

    // <for-statement> ::= T_FOR <identifier> T_TO <integer> <block>
    private TreeNode parseFor() {
        List<TreeNode> leaves = new ArrayList<>();
        expect(TokenType.T_FOR, "farming");
        Token name =  expect(TokenType.T_IDENTIFIER, "identifier");

        // check if counter is declared
        Symbol counter = lookupVariable(name);
        if (counter.getType() != TokenType.T_INT || counter.isArray() || counter.isConstant()) {
            throw errors.invalidDeclaration("Counter of farming loop must be an aura variable", name);
        }
        expect(TokenType.T_TO, "to");
        Token limit = expect(TokenType.T_INT_LIT, "integer");

        // leaves : counter, limit, block
        leaves.add(new TreeNode(GrammarType.VAR_USED, name, new ArrayList<>(), TokenType.T_INT));
        leaves.add(new TreeNode(GrammarType.VALUE, limit, new ArrayList<>(), TokenType.T_INT));
        leaves.add(parseBlock());

        return new TreeNode(GrammarType.FOR, null, leaves, null);
    }


    // <condition-list> ::= <condition-and><condition-or>
    // <condition-or> ::= T_OR <condition-and><condition-or> | epsilon
    // <condition-and> ::= <condition-not><condition-and-tail>
    // <condition-and-tail> ::= T_AND<condition-not><condition-and-tail> | epsilon
    // <condition-not> ::= T_NOT<condition-not> | <condition>
    // <condition> ::= <expression><comparison-operator><expression>
    // <comparison-operator> ::= T_EQUAL_EQUAL | T_GREATER | T_GREAT_EQUAL
    private TreeNode parseConditionList() {
        // Begin with the <condition-and> and repeat
        // if it finds more T_ORs
        TreeNode curr_tree = parseConditionAnd();
        while (checkType(TokenType.T_OR)) {
            Token operator = advance();
            TreeNode right = parseConditionAnd();

            TreeNode subtree = createSubTree(operator, right, TokenType.T_BOOLEAN, curr_tree, GrammarType.LOGIC_OPS);
            curr_tree = subtree;
        }
        return curr_tree;
    }

    private TreeNode parseConditionAnd() {
        // Do the <condition-and> and repeat
        // if it keeps finding T_ANDs
        TreeNode curr_tree = parseConditionNot();
        while (checkType(TokenType.T_AND)) {
            Token operator = advance();
            TreeNode right = parseConditionNot();

            TreeNode subtree = createSubTree(operator, right, TokenType.T_BOOLEAN, curr_tree, GrammarType.LOGIC_OPS);
            curr_tree = subtree;
        }
        return curr_tree;
    }

    private TreeNode parseConditionNot() {
        // Do the <condition-not> and repeat
        // if it keeps finding T_NOTs
        Token operator = current();                  // save the not token
        if (match(TokenType.T_NOT)) {
            List<TreeNode> leaves = new ArrayList<>();
            leaves.add(parseConditionNot());         // add not token as a tree node
            return new TreeNode(GrammarType.LOGIC_OPS, operator, leaves, TokenType.T_BOOLEAN);
        }
        // In the case of no T_NOT, just parse the <condition> and save the condition in the tree
        return parseCondition();
    }

    private TreeNode parseCondition() {
        // Parse the <expression> and then check for a comparison operators available
        // We don't have < or <= so just > or >=
        TreeNode curr_tree = parseExpression();

        Token operator = current();
        if (!match(TokenType.T_EQUAL_EQUAL)
                && !match(TokenType.T_GREATER)
                && !match(TokenType.T_GREAT_EQUAL)) {
            throw errors.invalidDeclaration("Expected a comparison operator", current());
        }
        TreeNode right = parseExpression();
        rejectWholeArray(curr_tree, operator);
        rejectWholeArray(right, operator);
        checkComparison(curr_tree.getDataType(), right.getDataType(), operator);

        TreeNode subtree = createSubTree(operator, right, TokenType.T_BOOLEAN ,curr_tree, GrammarType.CONDITION);
        curr_tree = subtree;

        return curr_tree;
    }

    /*
        @objective: Checks the types of a comparison. Both sides must have the same type
        (no implicit conversions) and lowdiff / highdiff can only compare numbers.
        @parameters:
            left: Type of the left side (TokenType)
            right: Type of the right side (TokenType)
            operator: Token of the comparison operator, used for the error messages (Token)
        @return: None
         */
    private void checkComparison(TokenType left, TokenType right, Token operator) {
        if (right != left) {
            throw errors.typeMismatch(left, right, operator);
        }
        boolean isOrder = operator.getDatatype() == TokenType.T_GREATER
                || operator.getDatatype() == TokenType.T_GREAT_EQUAL;
        if (isOrder && left != TokenType.T_INT && left != TokenType.T_FLOAT) {
            throw errors.invalidDeclaration("lowdiff and highdiff can only compare numbers", operator);
        }
    }

    // <block> ::= T_OPEN_BRACKET <statement> T_CLOSE_BRACKET
    // Every block opens its own scope in the symbol table
    private TreeNode parseBlock() {
        symbols.enterScope();
        try {
            return parseBlockBody();
        } finally {
            symbols.exitScope();
        }
    }

    /*
    @objective: Parses the statements between six and seven, without opening a new scope.
    It is used by parseBlock and by the functions, whose body shares the scope of the parameters.
    @parameters: None
    @return: None
     */
    private TreeNode parseBlockBody() {
        List<TreeNode> leaves = new ArrayList<>();
        expect(TokenType.T_OPEN_BRACKET, "six");
        while (!checkType(TokenType.T_CLOSE_BRACKET)) {
            if (checkType(TokenType.T_EOF)) {
                throw errors.unexpectedToken(TokenType.T_CLOSE_BRACKET, current());
            }
            leaves.add(parseStatement());
        }
        expect(TokenType.T_CLOSE_BRACKET, "seven");
        return new TreeNode(GrammarType.BLOCK, null, leaves, null);
    }

    // <statement> ::= <variable-declaration> | <assignment> | <if-statement>
    //               | <while-statement> | <for-statement>
    //               | <return-statement> | <print-statement>
    private TreeNode parseStatement() {
        if (isTypeStart()) {
            boolean isConstant = checkType(TokenType.T_CONSTANT);
            Token type = parseType();
            Token name = expect(TokenType.T_IDENTIFIER, "a variable name");
            Symbol symbol = declareSymbol(name, type, SymbolKind.VARIABLE, isConstant);
            parseArraySuffix(symbol);
            return parseVarDeclare(name, isConstant);
        }

        switch (current().getDatatype()) {
            case T_IDENTIFIER:
                return parseAssignment();
            case T_IF:
                return parseIf();
            case T_WHILE:
                return parseWhile();
            case T_FOR:
                return parseFor();
            case T_RETURN:
                return parseReturn();
            case T_PRINT:
                return parsePrint();
            default:
                throw errors.invalidDeclaration("Expected a statement", current());
        }
    }

    // <assignment> ::= <identifier> T_EQUAL <expression> T_SEMICOLON
    private TreeNode parseAssignment() {
        List<TreeNode> leaves = new ArrayList<>();
        Token name = expect(TokenType.T_IDENTIFIER, "a variable name");
        Symbol variable = lookupVariable(name);
        // A locked variable keeps the value it was declared with
        if (variable.isConstant()) {
            throw errors.invalidConstant("Cannot assign a value to the constant '" + name.getValue() + "'", name);
        }

        GrammarType grammarType = GrammarType.ASSIGNMENT;
        if (checkType(TokenType.T_ARRAY)) {
            leaves.add(parseIndex(name, variable));
            grammarType = GrammarType.ARRAY_ASSIGNMENT;
        } else if (variable.isArray()) {
            throw errors.invalidDeclaration("Cannot assign a whole array, use ~ to assign one element", name);
        }
        expect(TokenType.T_EQUAL, "homo");
        TreeNode value = parseExpression();
        rejectWholeArray(value, name);
        leaves.add(value);

        checkAssignment(variable, value.getDataType(), name);
        expect(TokenType.T_SEMICOLON, "slay");
        return new TreeNode(grammarType, name, leaves, variable.getType());
    }


    // <array-suffix> ::= T_ARRAY <array-size> | ε
    // <array-size>  ::= T_INT_LIT | ε
    private void parseArraySuffix(Symbol symbol) {
        if (match(TokenType.T_ARRAY)) {
            symbol.setArray(true);
            if (checkType(TokenType.T_INT_LIT)) {
                Token size = advance();
                symbol.setArraySize(Integer.parseInt(size.getValue()));
            }
        }
    }

    // <if-statement> ::= T_IF (<condition-list>) <block> <else-if_list> <else>
    private TreeNode parseIf() {
        List<TreeNode> leaves_if = new ArrayList<>();
        expect(TokenType.T_IF, "tung");
        expect(TokenType.T_OPEN_PARENTHESIS, "four");
        leaves_if.add(parseConditionList());
        expect(TokenType.T_CLOSED_PARENTHESIS, "twenty");
        leaves_if.add(parseBlock());

        // <else-if_list> ::= <else-if> <else-if_plus>
        // <else-if_plus> ::= <else-if_list> | ε
        // <else-if> ::= T_ELSE_IF (<condition-list>) <block>
        while(checkType(TokenType.T_ELIF)) {
            List<TreeNode> leaves_elif = new ArrayList<>();
            expect(TokenType.T_ELIF, "tungtung");
            expect(TokenType.T_OPEN_PARENTHESIS, "four");
            leaves_elif.add(parseConditionList());
            expect(TokenType.T_CLOSED_PARENTHESIS, "twenty");
            leaves_elif.add(parseBlock());
            leaves_if.add(new TreeNode(GrammarType.ELIF_STATEMENT, null, leaves_elif, null));
        }

        // <else> ::= T_ELSE <block>
        // req: every tung must end with sahur (if must end with else) therefore no need for a condition
        expect(TokenType.T_ELSE, "sahur");
        List<TreeNode> leaves_else = new ArrayList<>();
        leaves_else.add(parseBlock());
        leaves_if.add(new TreeNode(GrammarType.ELSE_STATEMENT, null, leaves_else, null));
        return new TreeNode(GrammarType.IF_STATEMENT, null, leaves_if, null);
    }

    // In a backrooms function it can also be "serving slay" (without a value)
    private TreeNode parseReturn() {
        List<TreeNode> leaves = new ArrayList<>();
        Token serving = expect(TokenType.T_RETURN, "serving");
        if (checkType(TokenType.T_SEMICOLON)) {
            // serving without a value: only allowed in backrooms functions
            if (currentFunctionType != TokenType.T_VOID) {
                throw errors.typeMismatch(currentFunctionType, TokenType.T_VOID, serving);
            }
        } else {
            TreeNode value = parseExpression();
            rejectWholeArray(value, serving);
            leaves.add(value);
            if (currentFunctionType == TokenType.T_VOID) {
                throw errors.invalidFunction("A backrooms function cannot serve a value", serving);
            }
            if (value.getDataType() != currentFunctionType) {
                throw errors.typeMismatch(currentFunctionType, value.getDataType(), serving);
            }
        }
        servingSeen = true;
        expect(TokenType.T_SEMICOLON, "slay");

        return new TreeNode (GrammarType.RETURN, serving, leaves, currentFunctionType);
    }

    // <print-statement> ::= T_PRINT ( <print-text> <print-items> ) T_SEMICOLON
    // <print-items> ::= T_COMMA <print-item> <print-items> | ε
    private TreeNode parsePrint() {
        List<TreeNode> leaves = new ArrayList<>();
        Token yap = expect(TokenType.T_PRINT, "yap");

        leaves.add(parsePrintText());
        while(match(TokenType.T_COMMA)) {
            leaves.add(parsePrintItem());
        }

        expect(TokenType.T_SEMICOLON, "slay");
        return new TreeNode(GrammarType.PRINT, yap, leaves, null);
    }

    // <print-item> ::= <print-text> | <expression>
    private TreeNode parsePrintItem() {
        if (checkType(TokenType.T_QUOTATION)) {
            return parsePrintText();
        }

        Token start = current();
        TreeNode value = parseExpression();

        if (value.getGrammarType() == GrammarType.ARRAY_USED && value.getDataType() != TokenType.T_CHAR) {
            throw errors.invalidDeclaration("Only yeet arrays can be printed whole, use ~ to print one element", start);
        }

        return value;
    }

    // <print-text> ::= T_QUOTATION <text> T_QUOTATION
    // <text> ::= T_STRING <text> | ε
    private TreeNode parsePrintText() {
        List<TreeNode> leaves = new ArrayList<>();
        expect(TokenType.T_QUOTATION, "$");
        while (checkType(TokenType.T_STRING)) {
            Token text = advance();
            leaves.add(new TreeNode(GrammarType.VALUE, text, new ArrayList<>(), TokenType.T_CHAR));
        }
        expect(TokenType.T_QUOTATION, "$");
        return new TreeNode(GrammarType.TEXT, null, leaves, TokenType.T_CHAR);
    }

    // <type> ::= T_INT | T_CONSTANT T_INT
    //          T_FLOAT | T_CONSTANT T_FLOAT
    //          T_BOOLEAN | T_CONSTANT T_BOOLEAN
    //          T_CHAR | T_CONSTANT T_CHAR
    //          T_VOID
    private Token parseType() {
        boolean isConstant = match(TokenType.T_CONSTANT);
        Token type = current();
        errors.validateType(type, !isConstant);
        return advance();
    }

    // <variable-declaration> ::= <type> <identifier> <array-suffix> T_SEMICOLON
    //      | <type> <identifier> <array-suffix> T_EQUAL <init-value> T_SEMICOLON
    // <init-value> ::= <expression> | <print-text>
    private TreeNode parseVarDeclare(Token name, boolean isConstant) {
        List<TreeNode> leaves = new ArrayList<>();

        // if variable is declared just before, so it is in the current scope
        Symbol variable = symbols.lookup(name.getValue());
        TreeNode value = null;

        // homo is equal sign
        if (match(TokenType.T_EQUAL)) {
            if (checkType(TokenType.T_QUOTATION)) {
                if (!variable.isArray() || variable.getType() != TokenType.T_CHAR) {
                    throw errors.invalidDeclaration("Text can only be stored in a yeet array", name);
                }
                value = parsePrintText();
                int length = textLength(value);
                if (variable.getArraySize() == -1) {
                    variable.setArraySize(length);
                } else if (length > variable.getArraySize()) {
                    throw errors.invalidDeclaration("The text does not fit in '" + name.getValue() + "'", name);
                }
            } else {
                value = parseExpression();
                rejectWholeArray(value, name);
                checkAssignment(variable, value.getDataType(), name);
            }
        } else if (isConstant) {
            throw errors.invalidConstant("The constant '" + name.getValue() + "' must be initialized", name);
        }
        expect(TokenType.T_SEMICOLON, "slay");

        if (!variable.isArray()) {
            if (value != null) {
                leaves.add(value);
            }
            return new TreeNode(GrammarType.VAR_DECLARE, name, leaves, variable.getType());
        }

        if (variable.getArraySize() == -1) {
            throw errors.invalidDeclaration("The array '" + name.getValue() + "' needs a size", name);
        }

        Token size = new Token(TokenType.T_INT_LIT, String.valueOf(variable.getArraySize()));
        leaves.add(new TreeNode(GrammarType.VALUE, size, new ArrayList<>(), TokenType.T_INT));

        if (value != null) {
            leaves.add(value);
        }

        return new TreeNode(GrammarType.ARRAY_DECLARE, name, leaves, variable.getType());
    }

    private int textLength(TreeNode text) {
        int length = 0;
        for (TreeNode word : text.getLeaves()) {
            length += word.getTokenValue().getValue().length();
        }

        if (text.getLeaves().size() > 1) {
            length += text.getLeaves().size() - 1;
        }

        return length;
    }

    // <expression> ::= <term> <expression_list>
    // <expression_list> ::= T_PLUS <term> <expression_list>
    //                      | T_MINUS <term> <expression_list>
    //                      | ε
    // Returns the current tree of the code
    private TreeNode parseExpression() {
        TreeNode curr_tree = parseTerm();

        while (checkType(TokenType.T_PLUS) || checkType(TokenType.T_MINUS) ) {
            Token operator = advance();
            TreeNode right = parseTerm();

            rejectWholeArray(right, operator);
            rejectWholeArray(curr_tree, operator);
            TokenType check = checkArithmetic(curr_tree.getDataType(), right.getDataType(), operator);

            // new tree created from the new terms
            TreeNode subtree = createSubTree(operator, right, check, curr_tree, GrammarType.EXPRESSION);

            curr_tree = subtree;
        }
        return curr_tree;
    }

    // <term> ::= <factor> <term_list>
    // <term_list> ::= T_STAR <factor> <term_list>
    //              | T_SLASH <factor> <term_list>
    //              | T_PERCENT <factor> <term_list>
    //              | ε
    // Returns the current tree of the code
    private TreeNode parseTerm() {
        TreeNode curr_tree = parseFactor();

        while (checkType(TokenType.T_STAR) || checkType(TokenType.T_SLASH) || checkType(TokenType.T_PERCENT) ) {
            Token operator = advance();
            TreeNode right = parseFactor();

            rejectWholeArray(curr_tree, operator);
            rejectWholeArray(right, operator);
            TokenType check = checkArithmetic(curr_tree.getDataType(), right.getDataType(), operator);

            // new tree created from the new terms
            TreeNode subtree = createSubTree(operator, right, check, curr_tree, GrammarType.TERM);

            curr_tree = subtree;
        }
        return curr_tree;
    }

    // <factor> ::= T_INT_LIT
    //              T_FLOAT_LIT
    //              <identifier>
    //              T_OPEN_PARENTHESIS <expression> T_CLOSED_PARENTHESIS
    // Returns the type of the factor
    private TreeNode parseFactor() {
        Token curr_token = current();
        if (match(TokenType.T_INT_LIT)) {
            return new TreeNode(GrammarType.VALUE, curr_token, new ArrayList<>(), TokenType.T_INT);
        }

        if (match(TokenType.T_TRUE ) || match(TokenType.T_FALSE)) {
            return new TreeNode(GrammarType.VALUE, curr_token, new ArrayList<>(),  TokenType.T_BOOLEAN);
        }

        if (match(TokenType.T_FLOAT_LIT)) {
            return new TreeNode(GrammarType.VALUE, curr_token, new ArrayList<>(), TokenType.T_FLOAT);
        }

        if (checkType(TokenType.T_IDENTIFIER)) {
            Token name = advance();
            Symbol variable = lookupVariable(name);

            // <identifier> ::= T_SQUARE <index-value> : one element of an array
            if (checkType(TokenType.T_ARRAY)) {
                List<TreeNode> leaves = new ArrayList<>();
                leaves.add(parseIndex(name, variable));
                return new TreeNode(GrammarType.ARRAY_ACCESS, name, leaves, variable.getType());
            }

            if (variable.isArray()) {
                return new TreeNode(GrammarType.ARRAY_USED, name, new ArrayList<>(), variable.getType());
            }
            return new TreeNode(GrammarType.VAR_USED, name, new ArrayList<>(), variable.getType());
        }

        if (match(TokenType.T_OPEN_PARENTHESIS)) {
            TreeNode type = parseExpression();
            expect(TokenType.T_CLOSED_PARENTHESIS, "twenty");
            return type;
        }

        throw errors.invalidDeclaration(
                "Expected a number, variable, or an expression enclosed in parentheses",
                current());
    }

    // <index-value> ::= T_INT_LIT
    //                 | <identifier> <index>
    //                 | T_OPEN_PARENTHESIS <expression> T_CLOSED_PARENTHESIS
    private TreeNode parseIndexValue() {
        Token curr_token = current();
        if (match(TokenType.T_INT_LIT)) {
            return new TreeNode(GrammarType.VALUE, curr_token, new ArrayList<>(), TokenType.T_INT);
        }
        if (checkType(TokenType.T_IDENTIFIER) || checkType(TokenType.T_OPEN_PARENTHESIS)) {
            // parseFactor already handles <identifier> <index> and four <expression> twenty
            TreeNode index = parseFactor();
            if (index.getGrammarType() == GrammarType.ARRAY_USED) {
                throw errors.invalidDeclaration("A whole array cannot be used as an index", curr_token);
            }
            return index;
        }
        throw errors.invalidDeclaration("Expected a number, variable or four...twenty after ~", current());
    }

    // <index> ::= T_ARRAY <index-value> | ε
    private TreeNode parseIndex(Token name, Symbol variable) {
        Token array = expect(TokenType.T_ARRAY, "~");
        if (!variable.isArray()) {
            throw errors.invalidDeclaration("'" + name.getValue() + "' is not an array", name);
        }
        TreeNode index = parseIndexValue();

        if (index.getDataType() != TokenType.T_INT) {
            throw errors.typeMismatch(TokenType.T_INT, index.getDataType(), array);
        }
        return index;
    }

    // <function-list> ::= <function> <function_plus> | ε
    // <function-plus> ::= <function_list> | ε
    // <function> ::= <type> <identifier> T_OPEN_PARENTHESIS <parameters> T_CLOSED_PARENTHESIS <block>
    private TreeNode parseFuncDeclare(Token type, Token name) {
        List<TreeNode> leaves = new ArrayList<>();
        expect(TokenType.T_OPEN_PARENTHESIS, "four");
        // Remember which function we are in, so that parseReturn can check the type of each serving
        currentFunctionType = type.getDatatype();
        servingSeen = false;
        // The parameters and the body of the function share the same scope,
        // so a local variable cannot have the same name as a parameter
        symbols.enterScope();
        try {
            leaves.add(parseParameters());
            expect(TokenType.T_CLOSED_PARENTHESIS, "twenty");
            leaves.add(parseBlockBody());
            // Requirement: "if it's giving, it has to serve" -> a function that is not backrooms must return a value
            if (currentFunctionType != TokenType.T_VOID && !servingSeen) {
                throw errors.invalidFunction("The function '" + name.getValue() + "' must serve a value", name);
            }
            return new TreeNode(GrammarType.FUNCTION_DECLARE, name, leaves, type.getDatatype());
        } finally {
            symbols.exitScope();
            currentFunctionType = null;
        }
    }

    // <struct_list> ::= <struct> <struct_list> | ε
    // <struct> ::= T_STRUCT <identifier> T_OPEN_BRACKET <field_list> T_CLOSE_BRACKET
    // <field_list> ::= <field> <field_list> | ε
    // <field> ::= <type> <identifier> T_SEMICOLON
    private TreeNode parseStruct() {
        List<TreeNode> leaves = new ArrayList<>();

        Token struct = expect(TokenType.T_STRUCT, "LARP");
        Token name = expect(TokenType.T_IDENTIFIER, "a struct name");
        declareSymbol(name, struct, SymbolKind.FUNCTION, false); // maybe add STRUCT as its own symbol kind here
        expect(TokenType.T_OPEN_BRACKET, "six");

        // keep reading field list while next token starts a type
        while (isTypeStart()) {
            boolean isConstant = checkType(TokenType.T_CONSTANT);
            Token type = parseType();
            Token var = expect(TokenType.T_IDENTIFIER, "a field name");
            declareSymbol(var, type, SymbolKind.VARIABLE, isConstant);
            leaves.add(new TreeNode (GrammarType.VAR_DECLARE, var, new ArrayList<>(),type.getDatatype()));
            expect(TokenType.T_SEMICOLON, "slay");
        }

        expect(TokenType.T_CLOSE_BRACKET, "seven");
        return new TreeNode(GrammarType.STRUCT, name, leaves, null);
    }

    // <parameters> ::= <parameter> <more_parameters> | ε
    // <more_parameters> ::= T_COMMA <parameter> <more_parameters> | ε
    // <parameter> ::= <type> <identifier>
    private TreeNode parseParameters() {
        List<TreeNode> leaves = new ArrayList<>();
        if (isTypeStart()) {
            leaves.add(parseParameter());
            while (match(TokenType.T_COMMA)) {
                leaves.add(parseParameter());
            }
        }
        return new TreeNode(GrammarType.PARAMS, null, leaves, null);
    }

    /*
    @objective: Parses one parameter (<type> <identifier>) and declares it in the scope of the function
    @parameters: None
    @return: None
     */
    private TreeNode parseParameter() {
        boolean isConstant = checkType(TokenType.T_CONSTANT);
        Token type = parseType();
        Token name = expect(TokenType.T_IDENTIFIER, "a parameter name");
        Symbol symbol = declareSymbol(name, type, SymbolKind.PARAMETER, isConstant);

        if (match(TokenType.T_ARRAY)) {
            symbol.setArray(true);
        }

        return new TreeNode(GrammarType.PARAM, name, new ArrayList<>(), type.getDatatype());
    }

}
