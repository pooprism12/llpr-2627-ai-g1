import java.io.*;
import java.util.*;

public class Parser {
    private int pos = 0;
    // Final to make it a constant
    private final List<Token> tokens;
    private final List<Includes> includes = new ArrayList<>();
    // Use a map to store the defined constants, so that they can be used in the code O(1)
    private final Map<String, TreeNode> definitions = new HashMap<>();
    // Error handler to throw errors when the parser finds an error in the code
    private final ParserErrorHandler errors = new ParserErrorHandler();
    // Symbol table to store the variables and functions declared in the code, so that they can be used in the code O(1)
    private final SymbolTable symbols = new SymbolTable();
    private final List<ParserErrorHandler.ParserException> diagnostics = new ArrayList<>();
    private TreeNode rootAST;

    // Information about the function that is being parsed, used to check the serving statements
    private TokenType currentFunctionType = null;   // Return type of the current function (null = outside a function)
    private boolean servingSeen = false;            // Whether the current function has a serving statement
    private int loopDepth = 0;                      // Counter to keep track of the depth of nested loops (while and for) to check if break statements are valid
    private int switchDepth = 0;                    // Counter to keep track of the depth of nested switch statements to check if break statements are valid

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
    @objective: Reports every word the scanner could not recognize before parsing.
    If there is any, the parsing is not done, because the tokens are not valid.
    @parameters: None
    @return: None
     */
    private void checkLexicalErrors() {
        for (Token token : tokens) {
            if (token.getDatatype() == TokenType.T_NO_STATE || token.getDatatype() == TokenType.T_ERROR) {
                diagnostics.add(errors.lexicalError(token));
            }
        }
        if (!diagnostics.isEmpty()) {
            errors.showErrors(diagnostics);
            throw diagnostics.get(0);
        }
    }

    public TreeNode getRootAST() {
        return rootAST;
    }

    public List<ParserErrorHandler.ParserException> getDiagnostics() {
        return Collections.unmodifiableList(diagnostics);
    }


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
            case T_STRING:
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
        if (definitions.containsKey(name.getValue())) {
            throw errors.duplicateDeclaration(name);
        }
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
        if (definitions.containsKey(name.getValue())) {
            throw errors.constantCannotBeAssigned( name);
        }
        Symbol symbol = symbols.lookup(name.getValue());
        if (symbol == null) {
            throw errors.unrecognizedVariable(name);
        }
        if (symbol.getKind() == SymbolKind.FUNCTION) {
            throw errors.functionUsedAsVariable(name);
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
            throw errors.arithmeticRequiresNumbers(operator);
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
        System.out.println("root = " + rootAST);
        System.out.println("before visualize");
        rootAST.visualizeTree();
        System.out.println("after visualize");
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
        checkLexicalErrors();
        List<TreeNode> leaves = new ArrayList<>();
        while (checkType(TokenType.T_INCLUDE)) {
            int startPosition = pos;
            try {
                leaves.add(parseImport());
            } catch (ParserErrorHandler.ParserException exception) {
                diagnostics.add(exception);
                synchronizeTopLevel(startPosition);
            }
        }
        // Global variables and functions both begin with <type> <ID>
        // So only difference is the token after the ID
        // If it is a semicolon, then it is a global variable, if it is an open parenthesis, then it is a function
        // Also whether the main has been seen yet or not
        boolean primeSeen = false;

        while(!checkType(TokenType.T_EOF)) {
            int startPosition = pos;
            try {
                if (checkType(TokenType.T_DEFINE)) {
                    leaves.add(parseDefine());
                    continue;
                }
                if (checkType(TokenType.T_STRUCT)) {
                    leaves.add(parseStruct());
                    continue;
                }
                if (!isTypeStart()) {
                    throw errors.expectedGlobalDeclaration(current());
                }

                boolean isConstant = checkType(TokenType.T_CONSTANT);
                Token type = parseType();

                Token name;
                if (checkType(TokenType.T_MAIN)) {
                    name = advance();
                } else {
                    name = expect(TokenType.T_IDENTIFIER, "name");
                }

                if (checkType(TokenType.T_OPEN_PARENTHESIS)) {
                    // The function is declared before its body so that it can call itself
                    Symbol function = null;
                    if (name.getDatatype() == TokenType.T_MAIN) {
                        // Checked before the body, so an error inside prime does not also report "no prime"
                        if (primeSeen) {
                            throw errors.multipleMainFunctions(name);
                        }
                        primeSeen = true;
                        // <main> ::= T_INT T_MAIN ( <parameters> ) <block>
                        if (type.getDatatype() != TokenType.T_INT || isConstant) {
                            throw errors.mainMustReturnAura(name);
                        }
                    } else {
                        function = declareSymbol(name, type, SymbolKind.FUNCTION, isConstant);
                    }
                    leaves.add(parseFuncDeclare(type, name, function));
                } else if (name.getDatatype() == TokenType.T_MAIN) {
                    // prime is reserved for the main function
                    throw errors.invalidIdentifier(name);
                } else {
                    rejectVoid(type);
                    Symbol symbol = declareSymbol(name, type, SymbolKind.VARIABLE, isConstant);
                    parseArraySuffix(symbol);
                    leaves.add(parseVarDeclare(name, isConstant));
                }
            } catch (ParserErrorHandler.ParserException exception) {
                diagnostics.add(exception);
                synchronizeTopLevel(startPosition);
            }
        }
        if (!diagnostics.isEmpty()) {
            errors.showErrors(diagnostics);
            throw diagnostics.get(0);
        }
        if (!primeSeen) {
            diagnostics.add(errors.missingMainFunction());
        }
        if (!diagnostics.isEmpty()) {
            errors.showErrors(diagnostics);
            throw diagnostics.get(0);
        }
        System.out.println("Parsing completed successfully.");
        errors.showSuccess();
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
            throw errors.unknownImport(name);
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
        throw errors.expectedImportToken(type, current());
    }

    // <define> ::= T_DEFINE T_IDENTIFIER <literal>
    private TreeNode parseDefine() {
        // Only defines in the global scope are allowed, otherwise throw an error
        if (!symbols.isGlobalScope()) {
            throw errors.definitionsMustBeTopLevel(current());
        }
        Token define = expect(TokenType.T_DEFINE, "delulu");
        // In this case, not necessarily uppercase,
        // but it is a defined constant, so it is not allowed to be declared as a variable or function
        Token name = expect(TokenType.T_IDENTIFIER, "identifier");
        if (definitions.containsKey(name.getValue()) || symbols.lookup(name.getValue()) != null) {
            throw errors.duplicateDeclaration(name);
        }

        // The value of the defined constant must be a literal, so it is parsed as a literal
        TreeNode value = parseLiteral();
        definitions.put(name.getValue(), value);
        List<TreeNode> leaves = new ArrayList<>();
        leaves.add(value);
        return new TreeNode(GrammarType.DEFINE, define, leaves, value.getDataType());
    }

    // <literal> ::= T_INT_LIT | T_FLOAT_LIT | T_TRUE | T_FALSE | T_QUOTATION T_STRING T_QUOTATION
    private TreeNode parseLiteral() {
        Token value = current();
        TokenType type = value.getDatatype();
        if (type == TokenType.T_STRING_LIT) {
            return parseCharLiteral();
        }
        // Now check the other literal types
        if (type == TokenType.T_INT_LIT
                || type == TokenType.T_FLOAT_LIT
                || type == TokenType.T_TRUE
                || type == TokenType.T_FALSE) {
            advance();
            TokenType dataType;
            if (type == TokenType.T_TRUE || type == TokenType.T_FALSE) {
                dataType = TokenType.T_BOOLEAN;
            } else if (type == TokenType.T_INT_LIT) {
                dataType = TokenType.T_INT;
            } else {
                dataType = TokenType.T_FLOAT;
            }
            return new TreeNode(GrammarType.VALUE, value, new ArrayList<>(), dataType);
        }
        throw errors.literalExpected(value);
    }

    /*
    @objective: Parses a char literal, a $...$ with exactly one character inside (e.g. $a$).
    A longer text is only valid in yap or to initialize a yeet array.
    <char-literal> ::= T_STRING_LIT (with exactly one character between the $)
    @parameters: None
    @return: VALUE node of type yeet (TreeNode)
     */
    private TreeNode parseCharLiteral() {
        Token value = expect(TokenType.T_STRING_LIT, "$character$");
        // The lexeme includes both $, so one character means a length of 3
        if (value.getValue().length() != 3) {
            throw errors.charLiteralMustContainOneCharacter(value);
        }
        return new TreeNode(GrammarType.VALUE, value, new ArrayList<>(), TokenType.T_STRING);
    }

    // reject a whole array where only a single value is needed
    private void rejectWholeArray(TreeNode node, Token error) {
        if (node.getGrammarType() == GrammarType.ARRAY_USED) {
            throw errors.wholeArrayNotAllowed(error);
        }
    }

    // <while-statement> ::= T_WHILE <condition-list> <block>
    private TreeNode parseWhile() {
        List<TreeNode> leaves = new ArrayList<>();
        expect(TokenType.T_WHILE, "cooking");

        // leaves : condition-list, block
        leaves.add(parseConditionList());
        loopDepth++;
        try {
            leaves.add(parseBlock());
        } finally {
            loopDepth--;
        }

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
            throw errors.loopCounterMustBeMutableInteger(name);
        }
        expect(TokenType.T_TO, "to");
        Token limit = expect(TokenType.T_INT_LIT, "integer");

        // leaves : counter, limit, block
        leaves.add(new TreeNode(GrammarType.VAR_USED, name, new ArrayList<>(), TokenType.T_INT));
        leaves.add(new TreeNode(GrammarType.VALUE, limit, new ArrayList<>(), TokenType.T_INT));
        loopDepth++;
        try {
            leaves.add(parseBlock());
        } finally {
            loopDepth--;
        }

        return new TreeNode(GrammarType.FOR, null, leaves, null);
    }

    // <switch-statement> ::= T_SWITCH <expression> T_OPEN_BRACKET <switch-case>+ T_CLOSE_BRACKET
    // <switch-case> ::= T_CASE <literal> T_COLON <statement>* | T_DEFAULT T_COLON <statement>*
    private TreeNode parseSwitch() {
        List<TreeNode> leaves = new ArrayList<>();
        expect(TokenType.T_SWITCH, "giving");
        // The expression must be a single value,
        // not a whole array, and it must be an integer, float, boolean, or char
        TreeNode selector = parseExpression();
        // Here it rejects the whole array
        rejectWholeArray(selector, current());
        if (selector.getDataType() != TokenType.T_INT
                && selector.getDataType() != TokenType.T_FLOAT
                && selector.getDataType() != TokenType.T_BOOLEAN
                && selector.getDataType() != TokenType.T_STRING) {
            throw errors.invalidSwitchExpressionType(current());
        }
        // The selector is the first leaf of the switch statement,
        // followed by the cases and default
        leaves.add(selector);
        expect(TokenType.T_OPEN_BRACKET, "six");

        // The switch statement must have at least one case or default,
        // and no duplicate case values -> hash because O(1) to check for duplicates
        Set<String> caseValues = new HashSet<>();
        boolean defaultSeen = false; // Flag to verify that there is only 1 default
        int caseCount = 0; // Case counter
        // This is to keep count of the cases and default statements so that the
        // break statement can be used inside them
        switchDepth++;
        try {
            while (!checkType(TokenType.T_CLOSE_BRACKET)) {
                if (checkType(TokenType.T_EOF)) {
                    throw errors.unexpectedToken(TokenType.T_CLOSE_BRACKET, current());
                }

                // Case and default each get their own node in the tree
                if (checkType(TokenType.T_CASE)) {
                    Token caseToken = advance();
                    TreeNode value = parseSwitchCaseValue(); // The value of the case must be a literal or a defined constant
                    if (value.getDataType() != selector.getDataType()) {
                        throw errors.typeMismatch(selector.getDataType(), value.getDataType(), value.getTokenValue());
                    }
                    // Check for duplicate case values, if it is a duplicate, throw an error
                    String caseKey = value.getDataType() + ":" + value.getTokenValue().getValue();
                    if (!caseValues.add(caseKey)) {
                        throw errors.duplicateSwitchCase(value.getTokenValue());
                    }
                    expect(TokenType.T_COLON, ":");

                    // Add the case value and the body of the case to
                    // the leaves of the switch statement
                    List<TreeNode> caseLeaves = new ArrayList<>();
                    caseLeaves.add(value);
                    caseLeaves.add(parseSwitchCaseBody());
                    leaves.add(new TreeNode(GrammarType.CASE, caseToken, caseLeaves, null));
                    caseCount++; // Increase the case counter for each case statement
                } else if (checkType(TokenType.T_DEFAULT)) {
                    Token defaultToken = advance();
                    if (defaultSeen) {
                        throw errors.multipleSwitchDefaults(defaultToken);
                    }
                    defaultSeen = true; // Flag it as seen to avoid more than one default
                    expect(TokenType.T_COLON, ":");

                    List<TreeNode> defaultLeaves = new ArrayList<>();
                    defaultLeaves.add(parseSwitchCaseBody());
                    leaves.add(new TreeNode(GrammarType.DEFAULT, defaultToken, defaultLeaves, null));
                    caseCount++; // Default is also counted as a case
                } else {
                    throw errors.switchLabelExpected(current());
                }
            }
            expect(TokenType.T_CLOSE_BRACKET, "seven");
        } finally {
            // Decrease the switch depth counter when exiting the switch statement,
            // regardless of success or failure because the break statement needs
            // to know whether it is inside a switch or not
            switchDepth--;
        }

        if (caseCount == 0) {
            throw errors.switchCaseRequired(current());
        }
        return new TreeNode(GrammarType.SWITCH, null, leaves, null);
    }

    private TreeNode parseSwitchCaseValue() {
        Token value = current(); // The value of the case must be a literal or a defined constant
        if (value.getDatatype() == TokenType.T_IDENTIFIER) {
            TreeNode definition = definitions.get(value.getValue());
            if (definition != null) {
                advance(); // Consume the identifier token if it is a defined constant
                // Return a new TreeNode with the value of the defined constant,
                return new TreeNode(
                        GrammarType.VALUE,
                        definition.getTokenValue(),
                        new ArrayList<>(),
                        definition.getDataType());
            }
        }
        // If it is not a defined constant, check if it is a literal,
        // if it is not, throw an error
        TokenType type = value.getDatatype();
        if (type == TokenType.T_INT_LIT
                || type == TokenType.T_FLOAT_LIT
                || type == TokenType.T_TRUE
                || type == TokenType.T_FALSE
                || type == TokenType.T_STRING_LIT) {
            return parseLiteral();
        }
        throw errors.switchValueExpected(value);
    }

    private TreeNode parseSwitchCaseBody() {
        List<TreeNode> leaves = new ArrayList<>();
        // Use scopes for each case and default to allow variables to be declared inside them
        symbols.enterScope();
        try {
            while (!checkType(TokenType.T_CASE)
                    && !checkType(TokenType.T_DEFAULT)
                    && !checkType(TokenType.T_CLOSE_BRACKET)) {
                if (checkType(TokenType.T_EOF)) {
                    throw errors.unexpectedToken(TokenType.T_CLOSE_BRACKET, current());
                }
                leaves.add(parseStatement());
            }
        } finally {
            symbols.exitScope(); // Exit the scope of the case or default when done, regardless of it being a success or failure
        }
        // Return a new TreeNode with the leaves of the case or default body,
        return new TreeNode(GrammarType.BLOCK, null, leaves, null);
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
            throw errors.comparisonOperatorExpected(current());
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
            throw errors.orderedComparisonRequiresNumbers(operator);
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
            int startPosition = pos;
            try {
                leaves.add(parseStatement());
            } catch (ParserErrorHandler.ParserException exception) {
                diagnostics.add(exception);
                synchronizeStatement(startPosition);
            }
        }
        expect(TokenType.T_CLOSE_BRACKET, "seven");
        return new TreeNode(GrammarType.BLOCK, null, leaves, null);
    }

        /*
    @objective: Counts the open symbols (six or four) that were consumed since startPosition
    and are still not closed (by seven or twenty). Used by the error recovery, so that it does
    not take the seven of an inner list or block as the end of the current block.
    @parameters:
        startPosition: Position where the statement or declaration with the error started (int)
        open: Opening token, T_OPEN_BRACKET or T_OPEN_PARENTHESIS (TokenType)
        close: Closing token, T_CLOSE_BRACKET or T_CLOSED_PARENTHESIS (TokenType)
    @return: Number of symbols still open (int)
     */
    private int openSince(int startPosition, TokenType open, TokenType close) {
        int depth = 0;
        for (int i = startPosition; i < pos && i < tokens.size(); i++) {
            TokenType type = tokens.get(i).getDatatype();
            if (type == open) {
                depth++;
            } else if (type == close && depth > 0) {
                depth--;
            }
        }
        return depth;
    }

    /*
    @objective: After an error in a global declaration, skips tokens until the next global
    declaration. Tokens inside a six ... seven (e.g. the body of a function) are skipped whole.
    @parameters:
        startPosition: Position where the declaration with the error started (int)
    @return: None
     */
    private void synchronizeTopLevel(int startPosition) {
        if (pos == startPosition && !checkType(TokenType.T_EOF)) {
            advance();
        }
        int depth = openSince(startPosition, TokenType.T_OPEN_BRACKET, TokenType.T_CLOSE_BRACKET);
        // Also skip the rest of an open four ... twenty (e.g. the parameters of a function)
        int parenthesis = openSince(startPosition, TokenType.T_OPEN_PARENTHESIS, TokenType.T_CLOSED_PARENTHESIS);
        while (!checkType(TokenType.T_EOF)) {
            if (checkType(TokenType.T_CLOSED_PARENTHESIS) && parenthesis > 0) {
                parenthesis--;
            }
            if (depth == 0 && parenthesis == 0 && (checkType(TokenType.T_INCLUDE)
                    || checkType(TokenType.T_DEFINE)
                    || checkType(TokenType.T_STRUCT)
                    || isTypeStart())) {
                return;
            }
            if (checkType(TokenType.T_OPEN_BRACKET)) {
                depth++;
            } else if (checkType(TokenType.T_CLOSE_BRACKET) && depth > 0) {
                depth--;
            }
            advance();
        }
    }

    /*
    @objective: After an error in a statement, skips tokens until the end of that statement:
    its slay, or the seven of the block it is in. A six ... seven inside the statement
    (an array list or a nested block) is skipped whole.
    @parameters:
        startPosition: Position where the statement with the error started (int)
    @return: None
     */
    private void synchronizeStatement(int startPosition) {
        if (pos == startPosition && !checkType(TokenType.T_EOF)
                && !checkType(TokenType.T_CLOSE_BRACKET)) {
            advance();
        }
        int depth = openSince(startPosition, TokenType.T_OPEN_BRACKET, TokenType.T_CLOSE_BRACKET);
        // Some errors are found after the whole statement was read (e.g. an array of size 0):
        // then the next statement must not be skipped
        if (depth == 0 && pos > startPosition && pos - 1 < tokens.size()) {
            TokenType previous = tokens.get(pos - 1).getDatatype();
            if (previous == TokenType.T_SEMICOLON || previous == TokenType.T_CLOSE_BRACKET) {
                return;
            }
        }
        while (!checkType(TokenType.T_EOF)) {
            if (checkType(TokenType.T_CLOSE_BRACKET)) {
                if (depth == 0) {
                    return;     // seven of the current block: parseBlockBody closes it
                }
                depth--;
                advance();
                // A whole block statement was skipped (unless it continues with sahur, tungtung or slay)
                if (depth == 0 && !checkType(TokenType.T_ELSE)
                        && !checkType(TokenType.T_ELIF)
                        && !checkType(TokenType.T_SEMICOLON)) {
                    return;
                }
            } else if (checkType(TokenType.T_SEMICOLON) && depth == 0) {
                advance();
                return;
            } else {
                if (checkType(TokenType.T_OPEN_BRACKET)) {
                    depth++;
                }
                advance();
            }
        }
    }
    
    // <statement> ::= <variable-declaration> | <assignment> | <if-statement>
    //               | <while-statement> | <for-statement> | <switch-statement>
    //               | <break-statement> | <return-statement> | <print-statement>
    //               | <scan-statement> | <exit-statement> | <abort-statement>
    private TreeNode parseStatement() {
        if (isTypeStart()) {
            boolean isConstant = checkType(TokenType.T_CONSTANT);
            Token type = parseType();
            rejectVoid(type);
            Token name = expect(TokenType.T_IDENTIFIER, "a variable name");
            Symbol symbol = declareSymbol(name, type, SymbolKind.VARIABLE, isConstant);
            parseArraySuffix(symbol);
            return parseVarDeclare(name, isConstant);
        }

        switch (current().getDatatype()) {
            case T_IDENTIFIER:
                if (peek(1).getDatatype() == TokenType.T_OPEN_PARENTHESIS) {
                    TreeNode call = parseFunctionCall();
                    expect(TokenType.T_SEMICOLON, "slay");
                    return call;
                }
                return parseAssignment();
            case T_IF:
                return parseIf();
            case T_WHILE:
                return parseWhile();
            case T_FOR:
                return parseFor();
            case T_SWITCH:
                return parseSwitch();
            case T_BREAK:
                return parseBreak();
            case T_RETURN:
                return parseReturn();
            case T_PRINT:
                return parsePrint();
            case T_SCAN:
                return parseScan();
            case T_EXIT:
                return parseExitOrAbort(TokenType.T_EXIT, GrammarType.EXIT, "bounce");
            case T_ABORT:
                return parseExitOrAbort(TokenType.T_ABORT, GrammarType.ABORT, "crashout");
            default:
                throw errors.statementExpected( current());
        }
    }

    private TreeNode parseBreak() {
        // The break statement can only be used inside a loop or switch
        Token dip = expect(TokenType.T_BREAK, "dip");
        if (loopDepth == 0 && switchDepth == 0) {
            throw errors.breakRequiresLoopOrSwitch(dip);
        }
        expect(TokenType.T_SEMICOLON, "slay");
        // The break statement does not have any leaves, so basically return an empty list
        return new TreeNode(GrammarType.BREAK, dip, new ArrayList<>(), null);
    }

    private TreeNode parseExitOrAbort(TokenType keyword, GrammarType type, String spelling) {
        // The exit and abort statements are similar,
        // so we can use the same function to parse them
        Token token = expect(keyword, spelling);
        expect(TokenType.T_SEMICOLON, "slay");
        // Same as the break statement, no leaves, just return an empty list
        return new TreeNode(type, token, new ArrayList<>(), null);
    }

    // <assignment> ::= <identifier> T_EQUAL <expression> T_SEMICOLON
    private TreeNode parseAssignment() {
        List<TreeNode> leaves = new ArrayList<>();
        Token name = expect(TokenType.T_IDENTIFIER, "variable");
        Symbol variable = lookupVariable(name);
        // A locked variable keeps the value it was declared with
        if (variable.isConstant()) {
            throw errors.constantCannotBeAssigned(name);
        }

        GrammarType grammarType = GrammarType.ASSIGNMENT;
        if (checkType(TokenType.T_ARRAY)) {
            leaves.add(parseIndex(name, variable));
            grammarType = GrammarType.ARRAY_ASSIGNMENT;
        } else if (variable.isArray()) {
            throw errors.wholeArrayCannotBeAssigned(name);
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
                throw errors.voidFunctionCannotReturnValue(serving);
            }
            if (value.getDataType() != currentFunctionType) {
                throw errors.typeMismatch(currentFunctionType, value.getDataType(), serving);
            }
        }
        servingSeen = true;
        expect(TokenType.T_SEMICOLON, "slay");

        return new TreeNode (GrammarType.RETURN, serving, leaves, currentFunctionType);
    }

    // <scan-statement> ::= T_SCAN T_QUOTATION T_PERCENT <scan-type> T_QUOTATION T_COMMA T_IDENTIFIER T_SEMICOLON
    // <scan-type> ::= T_INT | T_FLOAT | T_BOOLEAN | T_STRING
    private TreeNode parseScan() {
        List<TreeNode> leaves = new ArrayList<>();
        // Scan token
        Token gimme = expect(TokenType.T_SCAN, "gimme");
        expect(TokenType.T_QUOTATION, "$");
        expect(TokenType.T_PERCENT, "%");
        // This is for the types "%d, %c, %f, %b" in the scan statement
        Token formatType = current();
        switch (formatType.getDatatype()) {
            case T_INT:
                advance();
                break;
            case T_FLOAT:
                advance();
                break;
            case T_BOOLEAN:
                advance();
                break;
            case T_STRING:
                advance();
                break;
            default:
                throw errors.scanTypeExpected(formatType);
        }
        expect(TokenType.T_QUOTATION, "$");
        expect(TokenType.T_COMMA, ",");
        Token name = expect(TokenType.T_IDENTIFIER, "identifier");
        Symbol variable = lookupVariable(name);
        if (variable.isConstant()) {
            throw errors.constantCannotBeScannedInto(name);
        }
        if (variable.isArray()) {
            throw errors.wholeArrayCannotBeScannedInto(name);
        }
        if (variable.getType() != formatType.getDatatype()) {
            throw errors.typeMismatch(formatType.getDatatype(), variable.getType(), name);
        }
        expect(TokenType.T_SEMICOLON, "slay");

        leaves.add(new TreeNode(GrammarType.VAR_USED, name, new ArrayList<>(), variable.getType()));
        return new TreeNode(GrammarType.SCAN, gimme, leaves, variable.getType());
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
        if (checkType(TokenType.T_STRING_LIT)) {
            return parsePrintText();
        }

        Token start = current();
        TreeNode value = parseExpression();

        if (value.getGrammarType() == GrammarType.ARRAY_USED && value.getDataType() != TokenType.T_STRING) {
            throw errors.onlyStringArraysCanBePrintedWhole(start);
        }

        return value;
    }

    // <print-text> ::= T_QUOTATION <text> T_QUOTATION
    // <text> ::= T_STRING <text> | ε
    private TreeNode parsePrintText() {
        List<TreeNode> leaves = new ArrayList<>();
        Token text = expect(TokenType.T_STRING_LIT, "$string$");
        leaves.add(new TreeNode(GrammarType.VALUE, text, new ArrayList<>(), TokenType.T_STRING));

        return new TreeNode(GrammarType.TEXT, null, leaves, TokenType.T_STRING);
    }

    // <type> ::= T_INT | T_CONSTANT T_INT
    //          T_FLOAT | T_CONSTANT T_FLOAT
    //          T_BOOLEAN | T_CONSTANT T_BOOLEAN
    //          T_STRING | T_CONSTANT T_STRING
    //          T_VOID
    private Token parseType() {
        boolean isConstant = match(TokenType.T_CONSTANT);
        Token type = current();
        errors.validateType(type, !isConstant);
        return advance();
    }

    /*
    @objective: backrooms (void) is only valid as the return type of a function,
    so a variable, a parameter or a struct field cannot be declared with it
    @parameters:
        type: Token with the declared type (Token)
    @return: None
     */
    private void rejectVoid(Token type) {
        if (type.getDatatype() == TokenType.T_VOID) {
            throw errors.invalidType(type);
        }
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
            if (checkType(TokenType.T_OPEN_BRACKET)) {
                if (!variable.isArray()) {
                    throw errors.listRequiresArray(name);
                }
                value = parseArrayInit(variable, name);
            } else if (checkType(TokenType.T_STRING_LIT) && variable.isArray()) {
                // A text initializes a yeet array; for a single yeet, $a$ is parsed as an expression below
                if (variable.getType() != TokenType.T_STRING) {
                    throw errors.textRequiresStringArray(name);
                }
                value = parsePrintText();
                int length = textLength(value);
                if (variable.getArraySize() == -1) {
                    variable.setArraySize(length);
                } else if (length > variable.getArraySize()) {
                    throw errors.textDoesNotFitArray(name);
                }
            } else {
                // An array can only be initialized with six ... seven (or a text if it is yeet)
                if (variable.isArray()) {
                    throw errors.arrayRequiresList(name);
                }
                value = parseExpression();
                rejectWholeArray(value, name);
                checkAssignment(variable, value.getDataType(), name);
            }
        } else if (isConstant) {
            throw errors.constantMustBeInitialized(name);
        }
        expect(TokenType.T_SEMICOLON, "slay");

        if (!variable.isArray()) {
            if (value != null) {
                leaves.add(value);
            }
            return new TreeNode(GrammarType.VAR_DECLARE, name, leaves, variable.getType());
        }

        // -1 = no size and no values, 0 = "~ 0" or an empty list "six seven" without a size
        if (variable.getArraySize() <= 0) {
            throw errors.arraySizeRequired(name);
        }

        Token size = new Token(TokenType.T_INT_LIT, String.valueOf(variable.getArraySize()));
        leaves.add(new TreeNode(GrammarType.VALUE, size, new ArrayList<>(), TokenType.T_INT));

        if (value != null) {
            leaves.add(value);
        }

        return new TreeNode(GrammarType.ARRAY_DECLARE, name, leaves, variable.getType());
    }

    private TreeNode parseArrayInit(Symbol variable, Token name) {
        List <TreeNode> values = new ArrayList<>();
        Token open_bracket = expect(TokenType.T_OPEN_BRACKET, "six");

        // "six seven" is an empty list, so only read values if the list is not closed yet
        if (!checkType(TokenType.T_CLOSE_BRACKET)) {
            do {
                TreeNode value = parseExpression();
                rejectWholeArray(value, name);
                checkAssignment(variable, value.getDataType(), name);
                values.add(value);
            } while (match(TokenType.T_COMMA));
        }
        expect(TokenType.T_CLOSE_BRACKET, "seven");

        // check if we set a size for the array
        if (variable.getArraySize() == -1) {
            variable.setArraySize(values.size());
        } else if (values.size() > variable.getArraySize() ) {
            throw errors.tooManyArrayValues(name);
        }

        return new TreeNode(GrammarType.ARRAY_INIT, open_bracket, values, variable.getType());
    }

    private int textLength(TreeNode text) {
        String value = text.getLeaves().getFirst().getTokenValue().getValue();
        return value.length() - 2;
    }

    // <expression> ::= <term> <expression_list>
    // <expression_list> ::= T_PLUS <term> <expression_list>
    //                      | T_MINUS <term> <expression_list>
    //                      | ε
    // Returns the current tree of the code
    private TreeNode parseExpression() {
        TreeNode curr_tree = parseTerm();

        // handles chain of expressions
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
        // <factor> ::= T_MINUS <factor> : unary minus, built as "0 - factor"
        // so that the TAC can treat it as a normal subtraction
        if (checkType(TokenType.T_MINUS)) {
            Token minus = advance();
            TreeNode operand = parseFactor();
            rejectWholeArray(operand, minus);
            TokenType type = operand.getDataType();
            if (type != TokenType.T_INT && type != TokenType.T_FLOAT) {
                throw errors.arithmeticRequiresNumbers(minus);
            }
            // The zero has the same type as the operand (strict typing: no int/float mixing)
            Token zero;
            if (type == TokenType.T_INT) {
                zero = new Token(TokenType.T_INT_LIT, "0", minus.getLine());
            } else {
                zero = new Token(TokenType.T_FLOAT_LIT, "0.0", minus.getLine());
            }
            TreeNode zeroNode = new TreeNode(GrammarType.VALUE, zero, new ArrayList<>(), type);
            return createSubTree(minus, operand, type, zeroNode, GrammarType.EXPRESSION);
        }

        if (match(TokenType.T_INT_LIT)) {
            return new TreeNode(GrammarType.VALUE, curr_token, new ArrayList<>(), TokenType.T_INT);
        }

        if (match(TokenType.T_TRUE ) || match(TokenType.T_FALSE)) {
            return new TreeNode(GrammarType.VALUE, curr_token, new ArrayList<>(),  TokenType.T_BOOLEAN);
        }

        if (match(TokenType.T_FLOAT_LIT)) {
            return new TreeNode(GrammarType.VALUE, curr_token, new ArrayList<>(), TokenType.T_FLOAT);
        }

        // <factor> ::= <char-literal> : a yeet value like $a$
        if (checkType(TokenType.T_STRING_LIT)) {
            return parseCharLiteral();
        }

        if (checkType(TokenType.T_IDENTIFIER)) {
            Token name = advance();
            TreeNode definition = definitions.get(name.getValue());
            if (definition != null) {
                return new TreeNode(
                        GrammarType.VALUE,
                        definition.getTokenValue(),
                        new ArrayList<>(),
                        definition.getDataType());
            }

            if (checkType(TokenType.T_OPEN_PARENTHESIS)) {
                pos--;
                TreeNode call = parseFunctionCall();
                if (call.getDataType() == TokenType.T_VOID) {
                    throw errors.voidFunctionInExpression(name);
                }
                return call;
            }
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

        throw errors.expressionExpected(current());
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
                throw errors.wholeArrayCannotBeAnIndex(curr_token);
            }
            return index;
        }
        throw errors.arrayIndexExpected(current());
    }

    // <index> ::= T_ARRAY <index-value> | ε
    private TreeNode parseIndex(Token name, Symbol variable) {
        Token array = expect(TokenType.T_ARRAY, "~");
        if (!variable.isArray()) {
            throw errors.valueIsNotAnArray(name);
        }
        TreeNode index = parseIndexValue();

        if (index.getDataType() != TokenType.T_INT) {
            throw errors.typeMismatch(TokenType.T_INT, index.getDataType(), array);
        }
        // If the index is a number (or a delulu constant) and the size is known, check the bounds now
        // (parameters have no known size, and a variable index can only be checked at run time)
        Token indexToken = index.getTokenValue();
        if (index.getGrammarType() == GrammarType.VALUE
                && indexToken.getDatatype() == TokenType.T_INT_LIT
                && variable.getArraySize() > 0
                && Integer.parseInt(indexToken.getValue()) >= variable.getArraySize()) {
            throw errors.indexOutOfBounds(name, variable.getArraySize());
        }
        return index;
    }

    // <function-list> ::= <function> <function_plus> | ε
    // <function-plus> ::= <function_list> | ε
    // <function> ::= <type> <identifier> T_OPEN_PARENTHESIS <parameters> T_CLOSED_PARENTHESIS <block>
    private TreeNode parseFuncDeclare(Token type, Token name, Symbol function) {
        List<TreeNode> leaves = new ArrayList<>();
        expect(TokenType.T_OPEN_PARENTHESIS, "four");
        // Remember which function we are in, so that parseReturn can check the type of each serving
        currentFunctionType = type.getDatatype();
        servingSeen = false;
        // The parameters and the body of the function share the same scope,
        // so a local variable cannot have the same name as a parameter
        symbols.enterScope();
        try {
            TreeNode params = parseParameters();
            leaves.add(params);

            if (function != null) {
                List<Symbol> parameterSymbols = new ArrayList<>();
                for (TreeNode param : params.getLeaves()) {
                    parameterSymbols.add(symbols.lookup(param.getTokenValue().getValue()));
                }
                function.setParameters(parameterSymbols);
            }
            expect(TokenType.T_CLOSED_PARENTHESIS, "twenty");
            leaves.add(parseBlockBody());
            // One of the requirements: "if it's giving, it has to serve" -> a function that is not backrooms must return a value
            if (currentFunctionType != TokenType.T_VOID && !servingSeen) {
                throw errors.functionMustReturnValue(name);
            }
            return new TreeNode(GrammarType.FUNCTION_DECLARE, name, leaves, type.getDatatype());
        } finally {
            symbols.exitScope();
            currentFunctionType = null;
        }
    }

    // <function-call> ::= <identifier> T_OPEN_PARENTHESIS <arguments> T_CLOSED_PARENTHESIS
    // <arguments>     ::= <expression> { T_COMMA <expression> } | ε
    private TreeNode parseFunctionCall() {
        Token name = expect(TokenType.T_IDENTIFIER, "a function name");
        Symbol function = symbols.lookup(name.getValue());
        if (function == null) {
            throw errors.unrecognizedVariable(name);
        }

        if (function.getKind() != SymbolKind.FUNCTION || function.getType() == TokenType.T_STRUCT) {
            throw errors.notAFunction(name);
        }

        expect(TokenType.T_OPEN_PARENTHESIS, "four");
        List<TreeNode> arguments = new ArrayList<>();

        if (!checkType(TokenType.T_CLOSED_PARENTHESIS)) {
            do {
                arguments.add(parseExpression());
            } while (match(TokenType.T_COMMA));
        }

        expect(TokenType.T_CLOSED_PARENTHESIS, "twenty");
        List<Symbol> parameters = function.getParameters();
        if (arguments.size() != parameters.size()) {
            throw errors.wrongArgumentCount(name, parameters.size(), arguments.size());
        }

        for (int i = 0; i < arguments.size(); i++) {
            TreeNode argument = arguments.get(i);
            Symbol parameter = parameters.get(i);
            if (parameter.isArray()) {
                if (argument.getGrammarType() != GrammarType.ARRAY_USED) {
                    throw errors.argumentMustBeArray(name);
                }
            } else {
                rejectWholeArray(argument, name);
            }
            if (argument.getDataType() != parameter.getType()) {
                throw errors.typeMismatch(parameter.getType(), argument.getDataType(), name);
            }
        }

        return new TreeNode(GrammarType.FUNCTION_CALL, name, arguments, function.getType());
    }

    // <struct_list> ::= <struct> <struct_list> | ε
    // <struct> ::= T_STRUCT <identifier> T_OPEN_BRACKET <field_list> T_CLOSE_BRACKET
    // <field_list> ::= <field> <field_list> | ε
    // <field> ::= <type> <identifier> T_SEMICOLON
    private TreeNode parseStruct() {
        List<TreeNode> leaves = new ArrayList<>();

        Token struct = expect(TokenType.T_STRUCT, "LARP");
        Token name = expect(TokenType.T_IDENTIFIER, "name");
        // The struct is a type so declare it as a function in the symbol table
        declareSymbol(name, struct, SymbolKind.FUNCTION, false);
        expect(TokenType.T_OPEN_BRACKET, "six");

        // Needs scope because the fields of the struct are variables
        // that can be used in the struct's methods
        symbols.enterScope();
        try {
            while (isTypeStart()) {
                // Check if the field is a constant or not
                boolean isConstant = checkType(TokenType.T_CONSTANT);
                Token type = parseType();
                rejectVoid(type);
                Token var = expect(TokenType.T_IDENTIFIER, "name");
                // declare the field
                declareSymbol(var, type, SymbolKind.VARIABLE, isConstant);
                leaves.add(new TreeNode(GrammarType.VAR_DECLARE, var, new ArrayList<>(), type.getDatatype()));
                expect(TokenType.T_SEMICOLON, "slay");
            }
        } finally {
            symbols.exitScope(); // Exit the scope of the struct fields when done for a clean finish
        }

        expect(TokenType.T_CLOSE_BRACKET, "seven");
        // Return a new TreeNode with the name of the struct and its fields as leaves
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
        rejectVoid(type);
        Token name = expect(TokenType.T_IDENTIFIER, "a parameter name");
        Symbol symbol = declareSymbol(name, type, SymbolKind.PARAMETER, isConstant);

        if (match(TokenType.T_ARRAY)) {
            symbol.setArray(true);
        }

        return new TreeNode(GrammarType.PARAM, name, new ArrayList<>(), type.getDatatype());
    }

}
