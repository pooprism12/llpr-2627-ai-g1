import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/*
TAC Generator: Uses the rootAST that was generated from the parser to write down a .tac file to be used to run the code
of the programming language on a TAC runner.
 */
public class TACGenerator {
    private List<String> TAC_code = new ArrayList<>();
    private TreeNode rootAST;
    private int label_count = 0;
    private List<String> breakAddresses = new ArrayList<>();
    private String mainLabel;
    private boolean mainScope = false;
    public TACGenerator (TreeNode rootAST) {
        this.rootAST = rootAST;
    }


    /*
    @objective: Writes the TAC_code string list into the path specified
    @parameters:
    path: Path of the .tac file to write (String)
    @return: None
    */
    public void writeTACFile(String path) {
        generateTAC(rootAST);
        try (FileWriter writer = new FileWriter(path)) {
            // For loop to write each Three Address code one line at a time
            for (int i = 0; i < TAC_code.size(); i++) {
                writer.write(TAC_code.get(i));
                writer.write("\n");
            }
            System.out.println("Successfully wrote to the file.");
        } catch (IOException e) {
            System.out.println("An error occurred.");
            e.printStackTrace();
        }
    }

    /*
    @objective: Create unique label names for the TAC to use
    @parameters: None
    @return: unique name to give to labels (String)
    */
    private String createLabel () {
        label_count++;
        return "L" + label_count;
    }

    /*
    @objective: Create a string that represent a Three Address Code line
    @parameters:
    op: Operator (String)
    arg1: First argument of the line (String)
    arg2: Second argument of the line (String)
    @return: returns the Three Address Code line (String)
    */
    private String convertTripleToString(String op, String arg1, String arg2) {
        StringBuilder command_line = new StringBuilder();
        command_line.append("(");
        command_line.append(TAC_code.size());
        command_line.append(")   ");
        command_line.append(op);
        if (arg1 != null) {
            command_line.append("\t");
            command_line.append(arg1);
            if (arg2 != null) {
                command_line.append(", ");
                command_line.append(arg2);
            }
        }
        return command_line.toString();
    }

    /*
    @objective: Helper function to convert the operation to a string to be written onto the tac file
    @parameters:
    t: Token of the operator (TokenType)
    @return: converts the token type to a string name representing an operation within the TAC (String)
    */
    private String convertOpName (TokenType t) {
        switch (t) {
            case T_EQUAL_EQUAL:
                return "EQ";
            case T_NOT:
                return "NOT";
            case T_GREAT_EQUAL:
                return "GE";
            case T_GREATER:
                return "GT";
            case T_PLUS:
                return "ADD";
            case T_MINUS:
                return "SUB";
            case T_STAR:
                return "MUL";
            case T_SLASH:
                return "DIV";
            case T_PERCENT:
                return "MOD";
            case T_AND:
                return "AND";
            case T_OR:
                return "OR";
            default: throw new RuntimeException(t + " is not a valid Operator");
        }
    }

    /*
      @objective: Switch case to get the literal values of the variables
      @parameters:
      leaf: Node of the value (TreeNode)
      @return: extracts the literal value from the node and creates a string used for writing the TAC line
      */
    private String convertValues (TreeNode leaf) {
        switch (leaf.getTokenValue().getDatatype()) {
            case T_TRUE:
                return "true";
            case T_FALSE:
                return "false";
            case T_STRING_LIT:
                String text = leaf.getTokenValue().getValue();
                return "\"" + text.substring(1, text.length() - 1) + "\"";
            case T_INT_LIT:
            case T_FLOAT_LIT:
                return leaf.getTokenValue().getValue();
            default: throw new RuntimeException( leaf.getTokenValue().getValue() + " is an invalid value");
        }
    }

    /*
    @objective: Switch case to convert the token type to the datatypes found in the TAC excluding the vector datatype
    @parameters:
        t: datatype found in the token (TokenType)
    @return: String containing the datatype equivalent of the TAC
    */
    private String convertType(TokenType t) {
        switch (t) {
            case T_INT:
                return "int";
            case T_BOOLEAN:
                return "bool";
            case T_FLOAT:
                return "float";
            case T_STRING:
                return "string";
            default: throw new RuntimeException(t + " is not a valid type");
        }
    }

    /*
    @objective: Converts the AST node that contains the for loop into TAC
    @parameters:
        leaf: Node containing the subtree of the for loop (TreeNode)
    @return: None
    */
    private void generateFor(TreeNode leaf) {
        String counter = leaf.getLeaves().get(0).getTokenValue().getValue();
        String loop_count = generateTAC(leaf.getLeaves().get(1));
        String start = createLabel();
        String end = createLabel();

        TAC_code.add(convertTripleToString("LABEL", start, null));
        TAC_code.add(convertTripleToString("GE", counter, loop_count));
        TAC_code.add(convertTripleToString("JMPT", "(" + (TAC_code.size() - 1) + ")", end));

        breakAddresses.add(end);
        generateTAC(leaf.getLeaves().get(2));
        breakAddresses.removeLast();

        TAC_code.add(convertTripleToString("ADD", counter, "1"));
        TAC_code.add(convertTripleToString("MOV", counter, "(" + (TAC_code.size() - 1) + ")"));
        TAC_code.add(convertTripleToString("JMP", start, null));
        TAC_code.add(convertTripleToString("LABEL", end, null));
    }

    /*
    @objective: Converts the AST node that contains the switch statement into TAC
    @parameters:
        leaf: Node containing the subtree of the switch statement (TreeNode)
    @return: None
    */
    private void generateSwitch(TreeNode leaf) {
        List<TreeNode> temp_leaves = leaf.getLeaves();
        String target;
        String var_con = generateTAC(temp_leaves.getFirst());
        String endAddress = createLabel();
        String defaultAddress = null;
        int i;
        List<String> caseLabels = new ArrayList<>();
        // loop through all the cases of the switch
        for (i = 1; i < temp_leaves.size(); i++) {
            TreeNode switchCase = temp_leaves.get(i);
            String caseLabel = createLabel();
            caseLabels.add(caseLabel);
            if (switchCase.getGrammarType() == GrammarType.CASE) {
                String caseValue = generateTAC(switchCase.getLeaves().getFirst());
                TAC_code.add(convertTripleToString("EQ", var_con, caseValue));
                TAC_code.add(convertTripleToString("JMPT", "(" + (TAC_code.size() - 1) + ")", caseLabel));
            } else {
                defaultAddress = caseLabel;
            }
        }
        if (defaultAddress != null) {
            target = defaultAddress;
        } else {
            target = endAddress;
        }

        TAC_code.add(convertTripleToString("JMP", target, null));

        breakAddresses.add(endAddress);
        for (i = 1; i < temp_leaves.size(); i++) {     // part 2: the bodies
            TAC_code.add(convertTripleToString("LABEL", caseLabels.get(i - 1), null));
            generateTAC(temp_leaves.get(i).getLeaves().getLast());   // BLOCK is last in CASE and DEFAULT
        }
        breakAddresses.removeLast();

        TAC_code.add(convertTripleToString("LABEL", endAddress, null));
    }

    /*
    @objective: Converts the AST node that contains the return into TAC
    @parameters:
        leaf: Node containing the return node (TreeNode)
    @return: None
    */
    private void generateReturn (TreeNode leaf) {
        if (mainScope) {
            TAC_code.add(convertTripleToString("HALT", null, null));
        } else {
            if (leaf.getLeaves().isEmpty()) {
                TAC_code.add(convertTripleToString("RET", null, null));
            } else {
                String retValue = generateTAC(leaf.getLeaves().getFirst());
                TAC_code.add(convertTripleToString("RET", retValue, null));
            }
        }
    }

    /*
    @objective: Converts the AST node that contains the function declaration into TAC
    @parameters:
        leaf: Node containing the subtree of the function declare (TreeNode)
    @return: None
    */
    private void generateFuncDeclare (TreeNode leaf) {
        TreeNode params = leaf.getLeaves().getFirst();
        TreeNode body = leaf.getLeaves().get(1);
        if (leaf.getTokenValue().getDatatype() == TokenType.T_MAIN) {
            TAC_code.add(convertTripleToString("LABEL", mainLabel, null));
            mainScope = true;
            generateTAC(body);
            mainScope = false;
            TAC_code.add(convertTripleToString("HALT", null, null));
        }
        else {
            String name = leaf.getTokenValue().getValue();
            TAC_code.add(convertTripleToString("FUNC", name, null));
            for (int i = 0; i < params.getLeaves().size(); i++)
                TAC_code.add(convertTripleToString("FORMAL", params.getLeaves().get(i).getTokenValue().getValue(), String.valueOf(i)));
            generateTAC(body);
            if (leaf.getDataType() == TokenType.T_VOID)
                TAC_code.add(convertTripleToString("RET", null, null));
            TAC_code.add(convertTripleToString("ENDFUNC", name, null));
        }
    }

    /*
    @objective: Converts the AST node that contains the function call into TAC
    @parameters:
        leaf: Node containing the subtree of the function call (TreeNode)
    @return: Represents the register of the operation being used (String)
    */
    private String generateFuncCall (TreeNode leaf) {
        int i;
        List<String> args = new ArrayList<>();
        List<TreeNode> temp_leaves = leaf.getLeaves();
        for (i = 0; i < temp_leaves.size(); i++) {
            args.add(generateTAC(temp_leaves.get(i)));
        }
        for (i = 0; i < args.size(); i++) {
            TAC_code.add(convertTripleToString("PARAM", args.get(i), null));
        }
        TAC_code.add(convertTripleToString("CALL", leaf.getTokenValue().getValue(), String.valueOf(args.size())));
        return "(" + (TAC_code.size() - 1) + ")";
    }


    /*
    @objective: Converts the AST node that contains the while loop into TAC
    @parameters:
        leaf: Node containing the subtree of the while loop (TreeNode)
    @return: None
    */
    private void generateWhile (TreeNode leaf) {
        String start = createLabel();
        String end = createLabel();
        TAC_code.add(convertTripleToString("LABEL", start, null));
        String cond = generateTAC(leaf.getLeaves().getFirst());
        TAC_code.add(convertTripleToString("JMPF", cond, end));
        breakAddresses.add(end);
        generateTAC(leaf.getLeaves().get(1));
        breakAddresses.removeLast();
        TAC_code.add(convertTripleToString("JMP", start, null));
        TAC_code.add(convertTripleToString("LABEL", end, null));
    }

    /*
    @objective: Function that creates the structure of the program onto the TAC through converting the global statements before the functions
    @parameters:
        leaf: Node containing the tree of the whole program (TreeNode)
    @return: None
    */
    private void generateProgram (TreeNode leaf) {
        int i;
        mainLabel = createLabel();
        List<TreeNode> temp_leaves = leaf.getLeaves();
        for (i = 0; i < temp_leaves.size(); i++) {
            if (temp_leaves.get(i).getGrammarType() != GrammarType.FUNCTION_DECLARE) {
                generateTAC(temp_leaves.get(i));
            }
        }

        TAC_code.add(convertTripleToString("JMP", mainLabel, null));

        for (i = 0; i < temp_leaves.size(); i++) {
            if (temp_leaves.get(i).getGrammarType() == GrammarType.FUNCTION_DECLARE) {
                generateTAC(temp_leaves.get(i));
            }
        }
    }


    /*
    @objective: Converts the AST node that contains the print statement into TAC
    @parameters:
        leaf: Node containing the subtree of the print statement (TreeNode)
    @return: None
    */
    private void generatePrint (TreeNode leaf) {
        List<TreeNode> temp_leaves = leaf.getLeaves();
        for (int i = 0; i < temp_leaves.size(); i++) {
            String item = generateTAC(temp_leaves.get(i));
            TAC_code.add(convertTripleToString("WRITE", item, null));
            if ((temp_leaves.get(i).getGrammarType() != GrammarType.TEXT) && (i + 1 < temp_leaves.size() && temp_leaves.get(i + 1).getGrammarType() == GrammarType.TEXT)) {
                TAC_code.add(convertTripleToString("WRITE", "\" \"", null));
            }
        }
        TAC_code.add(convertTripleToString("WRITELN", null, null));
    }


    /*
    @objective: Converts the AST node that contains the array declaration statement into TAC
    @parameters:
        leaf: Node containing the subtree of the array declaration statement (TreeNode)
    @return: None
    */
    private void generateArrayDeclare (TreeNode leaf) {
        List<TreeNode> temp_leaves = leaf.getLeaves();
        String var_name = leaf.getTokenValue().getValue();
        String arr_size = generateTAC(temp_leaves.getFirst());
        TAC_code.add(convertTripleToString("DECL", var_name, "vector[" + arr_size + "]:" + convertType(leaf.getDataType())));
        if (temp_leaves.size() > 1 && temp_leaves.get(1).getGrammarType() == GrammarType.TEXT) {
            // yeet array initialized with a text ($hello$): one char per position, without the two $
            String text = temp_leaves.get(1).getLeaves().getFirst().getTokenValue().getValue();
            for (int i = 1; i < text.length() - 1; i++) {
                TAC_code.add(convertTripleToString("ADDR", var_name, String.valueOf(i - 1)));
                TAC_code.add(convertTripleToString("MOV", "(" + (TAC_code.size() - 1) + ")", "\"" + text.charAt(i) + "\""));
            }
        } else if (temp_leaves.size() > 1) {
            // Array initialized with a list (six ... seven)
            List<TreeNode> values = temp_leaves.get(1).getLeaves();
            for (int i = 0; i < values.size(); i++) {
                String v = generateTAC(values.get(i));         // evaluate the value FIRST
                TAC_code.add(convertTripleToString("ADDR", var_name, String.valueOf(i)));
                TAC_code.add(convertTripleToString("MOV", "(" + (TAC_code.size() - 1) + ")", v));
            }
        }
    }

    /*
    @objective: Converts the AST node that contains the if statement into TAC
    @parameters:
        leaf: Node containing the subtree of the if statement (TreeNode)
    @return: None
    */
    private void generateIfStatement (TreeNode leaf) {
        List<TreeNode> temp_leaves = leaf.getLeaves();
        String endLabel = createLabel();

        String next = createLabel();
        String condition = generateTAC(temp_leaves.getFirst());
        TAC_code.add(convertTripleToString("JMPF", condition, next));
        generateTAC(temp_leaves.get(1));
        TAC_code.add(convertTripleToString("JMP", endLabel, null));
        TAC_code.add(convertTripleToString("LABEL", next, null));


        for (int i = 2; i < temp_leaves.size(); i++) {
            TreeNode part = temp_leaves.get(i);
            if (part.getLeaves().size() == 2) {
                String nextElif = createLabel();
                String elifCond = generateTAC(part.getLeaves().get(0));
                TAC_code.add(convertTripleToString("JMPF", elifCond, nextElif));
                generateTAC(part.getLeaves().get(1));
                TAC_code.add(convertTripleToString("JMP", endLabel, null));
                TAC_code.add(convertTripleToString("LABEL", nextElif, null));
            } else {
                generateTAC(part.getLeaves().getFirst());
            }
        }

        TAC_code.add(convertTripleToString("LABEL", endLabel, null));
    }

    /*
    @objective: Converts each statement within the block
    @parameters:
        leaf: Node that contains the subtree of statements within a block of code
    @return: None
    */
    private void generateBlock (TreeNode leaf) {
        List<TreeNode> temp_leaves = leaf.getLeaves();
        for (int i = 0; i < temp_leaves.size(); i++) {
            generateTAC(temp_leaves.get(i));
        }
    }

    /*
    @objective: Converts the AST node that contains the scan statement into TAC
    @parameters:
        leaf: Node containing the subtree of the scan statement (TreeNode)
    @return: None
    */
    private void generateScan (TreeNode leaf) {
        TAC_code.add(convertTripleToString("READ", convertType(leaf.getDataType()), null));
        String reg = "(" + (TAC_code.size() - 1) + ")";
        TAC_code.add(convertTripleToString("MOV", leaf.getLeaves().getFirst().getTokenValue().getValue(), reg));
    }

    /*
    @objective: Converts the AST node that contains the operations of a statement into TAC
    @parameters:
        leaf: Node containing the subtree of the operations of a statement (TreeNode)
    @return: Represents the register holding the result (String)
    */
    private String generateOperation (TreeNode leaf) {
        TokenType op = leaf.getTokenValue().getDatatype();
        String arg1 = generateTAC(leaf.getLeaves().getFirst());
        if (op == TokenType.T_NOT) {
            TAC_code.add(convertTripleToString("NOT", arg1, null));
            return "(" + (TAC_code.size() - 1) + ")";
        }
        String arg2 = generateTAC(leaf.getLeaves().get(1));
        TAC_code.add(convertTripleToString(convertOpName(op), arg1, arg2));
        return "(" + (TAC_code.size() - 1) + ")";
    }

    /*
    @objective: Converts the AST node that contains the array being accessed into TAC
    @parameters:
        leaf: Node containing the subtree of the array (TreeNode)
    @return: Represents the register of the value within the array index (String)
    */
    private String generateArrayAccess (TreeNode leaf) {
        String index = generateTAC(leaf.getLeaves().getFirst());
        TAC_code.add(convertTripleToString("LOAD", leaf.getTokenValue().getValue(), index));
        return "(" + (TAC_code.size() - 1) + ")";
    }

    /*
    @objective: Converts the AST node that contains the variable declaration statement into TAC
    @parameters:
        leaf: Node containing the variable declaration statement (TreeNode)
    @return: None
    */
    private void generateVarDeclare (TreeNode leaf) {
        TAC_code.add(convertTripleToString("DECL", leaf.getTokenValue().getValue(), convertType(leaf.getDataType())));
        if (!leaf.getLeaves().isEmpty()) {
            TAC_code.add(convertTripleToString("MOV", leaf.getTokenValue().getValue(), generateTAC(leaf.getLeaves().getFirst())));
        }
    }

    /*
    @objective: Converts the AST node that contains the array assignment statement into TAC
    @parameters:
        leaf: Node containing the array assignment statement (TreeNode)
    @return: None
    */
    private void generateArrayAssignment (TreeNode leaf) {
        String index = generateTAC(leaf.getLeaves().getFirst());
        String value = generateTAC(leaf.getLeaves().get(1));
        TAC_code.add(convertTripleToString("ADDR", leaf.getTokenValue().getValue(), index));
        TAC_code.add(convertTripleToString("MOV", "(" + (TAC_code.size() - 1) + ")", value));
    }

    /*
    @objective: Recursive function to process the AST to be turned into a .tac file
    @parameters:
        leaf: Node contains the value to be processed to TAC (TreeNode)
    @return: null values for parts of the TAC that do not need to return a value while others return the register that points to a value
    */
    private String generateTAC (TreeNode leaf) {
        switch (leaf.getGrammarType()) {
            case PROGRAM:
                generateProgram(leaf);
                return null;
            case BLOCK:
                generateBlock(leaf);
                return null;
            case IMPORT:
            case DEFINE:
            case STRUCT:
                return null;
            case FUNCTION_DECLARE:
                generateFuncDeclare(leaf);
                return null;
            case FUNCTION_CALL:
                return generateFuncCall(leaf);
            case RETURN:
                generateReturn(leaf);
                return null;
            case VAR_DECLARE:
                generateVarDeclare(leaf);
                return null;
            case ASSIGNMENT:
                TAC_code.add(convertTripleToString("MOV", leaf.getTokenValue().getValue(), generateTAC(leaf.getLeaves().getFirst())));
                return null;
            case VALUE:
                return convertValues(leaf);
            case TEXT:
                return convertValues(leaf.getLeaves().getFirst());
            case PRINT:
                generatePrint(leaf);
                return null;
            case SCAN:
                generateScan(leaf);
                return null;
            case EXPRESSION:
            case TERM:
            case CONDITION:
            case LOGIC_OPS:
                return generateOperation(leaf);
            case VAR_USED:
                return leaf.getTokenValue().getValue();
            case EXIT:
            case ABORT:
                TAC_code.add(convertTripleToString("HALT", null, null));
                return null;
            case WHILE:
                generateWhile(leaf);
                return null;
            case IF_STATEMENT:
                generateIfStatement(leaf);
                return null;
            case ARRAY_DECLARE:
                generateArrayDeclare(leaf);
                return null;
            case ARRAY_ASSIGNMENT:
                generateArrayAssignment(leaf);
                return null;
            case ARRAY_ACCESS:
                return generateArrayAccess(leaf);
            case ARRAY_USED:
                return leaf.getTokenValue().getValue();
            case BREAK:
                TAC_code.add(convertTripleToString("JMP", breakAddresses.get(breakAddresses.size() - 1), null));
                return null;
            case SWITCH:
                generateSwitch(leaf);
                return null;
            case FOR:
                generateFor(leaf);
                return null;

        }
        return null;
    }




}
