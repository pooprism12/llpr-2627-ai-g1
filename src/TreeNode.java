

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

    public void insertNode(TreeNode leaf) {
        this.leaves.add(leaf);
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
