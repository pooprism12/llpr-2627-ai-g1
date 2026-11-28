import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Unit tests of the scoped symbol table
class SymbolTableTest {

    // Creates an aura variable with the given name
    private Symbol variable(String name) {
        Token token = new Token(TokenType.T_IDENTIFIER, name, 1);
        return new Symbol(name, TokenType.T_INT, SymbolKind.VARIABLE, false, token);
    }

    // @Objective: A declared symbol can be found
    // @Input: declare "x"
    // @Output: lookup("x") returns it, lookup("y") returns null
    @Test
    void declareAndLookup() {
        SymbolTable table = new SymbolTable();
        Symbol x = variable("x");
        assertTrue(table.declare(x));
        assertSame(x, table.lookup("x"));
        assertNull(table.lookup("y"));
    }

    // @Objective: The same name cannot be declared twice in the same scope
    // @Input: declare "x" twice
    // @Output: the second declare returns false
    @Test
    void duplicateInSameScope() {
        SymbolTable table = new SymbolTable();
        assertTrue(table.declare(variable("x")));
        assertFalse(table.declare(variable("x")));
    }

    // @Objective: An inner scope can declare the same name (shadowing), and it disappears when it closes
    // @Input: "x" in the global scope and another "x" in an inner scope
    // @Output: lookup finds the inner one, and after exitScope the global one
    @Test
    void shadowingAndExitScope() {
        SymbolTable table = new SymbolTable();
        Symbol outer = variable("x");
        Symbol inner = variable("x");
        table.declare(outer);
        table.enterScope();
        assertTrue(table.declare(inner));
        assertSame(inner, table.lookup("x"));
        table.exitScope();
        assertSame(outer, table.lookup("x"));
    }

    // @Objective: A variable of an inner scope does not exist outside it
    // @Input: declare "y" inside a scope and close it
    // @Output: lookup("y") returns null
    @Test
    void innerVariableDisappears() {
        SymbolTable table = new SymbolTable();
        table.enterScope();
        table.declare(variable("y"));
        table.exitScope();
        assertNull(table.lookup("y"));
    }

    // @Objective: The global scope cannot be closed
    // @Input: exitScope on a new table
    // @Output: IllegalStateException, and isGlobalScope is still true
    @Test
    void cannotExitGlobalScope() {
        SymbolTable table = new SymbolTable();
        assertTrue(table.isGlobalScope());
        assertThrows(IllegalStateException.class, table::exitScope);
        table.enterScope();
        assertFalse(table.isGlobalScope());
    }
}