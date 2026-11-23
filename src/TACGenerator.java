import java.util.ArrayList;
import java.util.List;

public class TACGenerator {
    private List<String> TAC_code = new ArrayList<>();
    private TreeNode rootAST;

    public TACGenerator (TreeNode rootAST) {
        this.rootAST = rootAST;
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
            if (arg1 != null) {
                command_line.append(" ");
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
                return "NE";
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
            default: throw new RuntimeException(t + " is not a valid Operator");
        }
    }



}
