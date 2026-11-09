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

    /*
    @objective: Declares a new identifier in the current scope.
    It only checks the current scope, so a block can declare a variable
    with the same name as one of an outer block (shadowing).
    @parameters:
        symbol: The symbol to be declared (Symbol)
    @return: True if it was declared, false if the name already existed in the current scope (boolean)
     */
    public boolean declare(Symbol symbol) {
        Map<String, Symbol> current = scopes.peek();
        if (current.containsKey(symbol.getName())) {
            return false;
        }
        current.put(symbol.getName(), symbol);
        return true;
    }

    /*
    @objective: Looks for an identifier starting from the innermost scope
    and going out until the global scope
    @parameters:
        name: Name of the identifier (String)
    @return: The symbol if it is declared in any open scope, null otherwise (Symbol)
     */
    public Symbol lookup(String name) {
        // The iterator of the stack goes from the top (innermost scope) to the bottom (global)
        for (Map<String, Symbol> scope : scopes) {
            Symbol symbol = scope.get(name);
            if (symbol != null) {
                return symbol;
            }
        }
        return null;
    }
}