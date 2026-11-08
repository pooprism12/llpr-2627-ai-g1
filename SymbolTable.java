import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/*
Memory of the compiler about which identifiers exist at every moment.
Declare them as scopes. Each scope is a HashMap.
There is a global scope below.
 */
public class SymbolTable {
    private final Deque<Map<String, Symbol>> scopes = new ArrayDeque<>();

    /*
    @objective: Creates the symbol table with the global scope already open
    @parameters: None
    @return: None
     */
    public SymbolTable() {
        scopes.push(new HashMap<>());
    }

    /*
    @objective: Opens a new scope when entering a block -> pushes into the stack
    @parameters: None
    @return: None
     */
    public void enterScope() {
        scopes.push(new HashMap<>());
    }

    /*
    @objective: Closes the current scope when leaving a block -> pops from the stack.
    All the identifiers declared inside the block stop existing.
    @parameters: None
    @return: None
     */
    public void exitScope() {
        // The global scope can never be closed
        if (scopes.size() == 1) {
            throw new IllegalStateException("Cannot exit the global scope");
        }
        scopes.pop();
    }

    /*
    @objective: Tells whether we are in the global scope (outside of any block)
    @parameters: None
    @return: True if the only open scope is the global one (boolean)
     */
    public boolean isGlobalScope() {
        return scopes.size() == 1;
    }
}