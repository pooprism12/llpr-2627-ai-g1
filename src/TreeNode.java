package src;

import java.util.ArrayList;
import java.util.List;

public class TreeNode {
    public final GrammarType type;
    public final Token value;
    public final List<TreeNode> leaves = new ArrayList<TreeNode>();

    public TreeNode(GrammarType type, Token value, List<TreeNode> leaves) {
        this.type = type;
        this.value = value;
        this.leaves.addAll(leaves);
    }

    public void insertNode(TreeNode leaf) {
        this.leaves.add(leaf);
    }

}
