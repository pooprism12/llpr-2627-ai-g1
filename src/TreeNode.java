

import java.util.ArrayList;
import java.util.List;

public class TreeNode {
    private final GrammarType type;
    private final Token value;
    private final List<TreeNode> leaves = new ArrayList<>();
    private final TokenType datatype;
    public TreeNode(GrammarType type, Token value, List<TreeNode> leaves, TokenType datatype) {
        this.type = type;
        this.value = value;
        this.datatype = datatype;
        this.leaves.addAll(leaves);
    }

    public void visualizeTree() {
        visualizeTree(0);                      // start at the root, depth 0
    }

    private void visualizeTree(int depth) {
        List<TreeNode> leaves = this.getLeaves();
        for (int i = 0; i < depth; i++) {
            System.out.print("\t");
        }

        System.out.print(getGrammarType());
        if (getTokenValue() != null) {
            System.out.print(" ");
            System.out.print(getTokenValue().getValue());
        }
        if (getDataType() != null) {
            System.out.print(" : ");
            System.out.print(getDataType());
        }
        System.out.println();
        // print each child, one level deeper

        for (int i = 0; i < leaves.size(); i++) {
            leaves.get(i).visualizeTree(depth + 1);
        }

    }
    public TokenType getDataType() {
        return this.datatype;
    }

    public Token getTokenValue() {
        return this.value;
    }

    public GrammarType getGrammarType() {
        return this.type;
    }

    public List<TreeNode> getLeaves() {
        return this.leaves;
    }

}
