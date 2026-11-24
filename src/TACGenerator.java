import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class TACGenerator {
    private List<String> TAC_code = new ArrayList<>();
    private TreeNode rootAST;

    public TACGenerator (TreeNode rootAST) {
        this.rootAST = rootAST;
    }


    public void writeTACFile(String path) {
        generateTAC(rootAST);
        try (FileWriter writer = new FileWriter(path)) {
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
    private String convertValues (TreeNode leaf) {
        switch (leaf.getTokenValue().getDatatype()) {
            case T_TRUE:
                return "true";
            case T_FALSE:
                return "false";
            case T_STRING:
            case T_CHAR:
                return "\"" + leaf.getTokenValue().getValue() + "\"";
            case T_INT_LIT:
            case T_FLOAT_LIT:
                return leaf.getTokenValue().getValue();
            default: throw new RuntimeException( leaf.getTokenValue().getValue() + " is an invalid value");
        }
    }
    // to edit to analyze with arrays
    private String convertType(TokenType t) {
        switch (t) {
            case T_INT:
                return "int";
            case T_BOOLEAN:
                return "bool";
            case T_FLOAT:
                return "float";
            case T_CHAR:
                return "string";
            default: throw new RuntimeException(t + " is not a valid type");
        }
    }
    // fix this later
    private String convertText (TreeNode leaf) {
        return null;
    }
    private String generateTAC (TreeNode leaf) {
        List<TreeNode> temp_leaves;
        switch (leaf.getGrammarType()) {
            case PROGRAM:
            case BLOCK:
                temp_leaves = leaf.getLeaves();
                for (int i = 0; i < temp_leaves.size(); i++) {
                    generateTAC(temp_leaves.get(i));
                }
                return null;
            case IMPORT:
            case DEFINE:
            // Struct not usable within the TAC
            case STRUCT:
                return null;
            case FUNCTION_DECLARE:
                generateTAC(leaf.getLeaves().get(1));
                TAC_code.add(convertTripleToString("HALT", null, null));
                return null;
            case VAR_DECLARE:
                TAC_code.add(convertTripleToString("DECL", leaf.getTokenValue().getValue(), convertType(leaf.getDataType())));
                if (!leaf.getLeaves().isEmpty()) {
                    TAC_code.add(convertTripleToString("MOV", leaf.getTokenValue().getValue(), generateTAC(leaf.getLeaves().getFirst())));
                }
                return null;
            case ASSIGNMENT:
                TAC_code.add(convertTripleToString("MOV", leaf.getTokenValue().getValue(), generateTAC(leaf.getLeaves().getFirst())));
                return null;
            case VALUE:
                return convertValues(leaf);
            case PRINT:
                temp_leaves = leaf.getLeaves();
                for (int i = 0; i < temp_leaves.size(); i++) {
                    generateTAC(temp_leaves.get(i));
                }
                TAC_code.add(convertTripleToString("WRITELN", null, null));
                return null;
            case SCAN:
                TAC_code.add(convertTripleToString("READ", convertType(leaf.getDataType()), null));
                String reg = "(" + (TAC_code.size() - 1) + ")";
                TAC_code.add(convertTripleToString("MOV", leaf.getLeaves().getFirst().getTokenValue().getValue(), reg));
                return null;
            case EXPRESSION:
            case TERM:
            case CONDITION:
            case LOGIC_OPS:
                TokenType op = leaf.getTokenValue().getDatatype();
                String arg1 = generateTAC(leaf.getLeaves().getFirst());
                if (op == TokenType.T_NOT) {
                    TAC_code.add(convertTripleToString("NOT", arg1, null));
                    return "(" + (TAC_code.size() - 1) + ")";
                }
                String arg2 = generateTAC(leaf.getLeaves().get(1));
                TAC_code.add(convertTripleToString(convertOpName(op), arg1, arg2));
                return "(" + (TAC_code.size() - 1) + ")";
            case VAR_USED:
                return leaf.getTokenValue().getValue();
            case EXIT:
            case ABORT:
            case RETURN:
                TAC_code.add(convertTripleToString("HALT", null, null));
                return null;

        }
        return null;
    }




}
