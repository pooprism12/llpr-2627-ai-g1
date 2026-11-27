import java.util.ArrayList;
import java.util.List;

/*
Entry of the symbol table: all the information we need to know about a declared identifier
 */
public class Symbol {
    private final String name;          // Name of the identifier (e.g. "blewxji")
    private final TokenType type;       // Declared type: T_INT, T_FLOAT, T_BOOLEAN, T_CHAR or T_VOID
    private final SymbolKind kind;      // Variable, parameter or function
    private final boolean isConstant;   // True if it was declared with "locked"
    private final Token token;          // Token of the declaration, used for the error messages
    private boolean isArray = false;
    private int arraySize = -1;

    /*
    @objective: Creates a new symbol with all its attributes
    @parameters:
        name: Name of the identifier (String)
        type: Declared type of the identifier (TokenType)
        kind: Kind of identifier: variable, parameter or function (SymbolKind)
        isConstant: Whether it was declared with "locked" (boolean)
        token: Token where the identifier was declared (Token)
    @return: None
     */
    public Symbol(String name, TokenType type, SymbolKind kind, boolean isConstant, Token token) {
        this.name = name;
        this.type = type;
        this.kind = kind;
        this.isConstant = isConstant;
        this.token = token;
    }

    public String getName() { return name; }

    public TokenType getType() { return type; }

    public SymbolKind getKind() { return kind; }

    public boolean isConstant() { return isConstant; }

    public Token getToken() { return token; }

    public boolean isArray() { return isArray; }

    public void setArray(boolean isArray) {
        this.isArray = isArray;
    }

    public int getArraySize() {
        return arraySize;
    }

    public void setArraySize(int arraySize) {
        this.arraySize = arraySize;
    }

    /*
    @objective: Returns a readable description of the symbol, useful for debugging
    @parameters: None
    @return: Description of the symbol (String)
     */
    public String toString() {
        String constant = "";
        if (isConstant) {
            constant = "locked ";
        }
        return kind + " " + constant + type + " " + name;
    }

    private List<Symbol> parameters = new ArrayList<>();
    public List<Symbol> getParameters() { return parameters; };
    public void setParameters(List<Symbol> parameters ) { this.parameters = parameters; }

}