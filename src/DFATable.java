import java.io.IOException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Transition table of the DFA, loaded from DFAtable.csv
public class DFATable {

    static final int TABLE_SIZE = 1007;  // prime to avid collisions, bigger than the number of transitions

    static final int DOT = 0x10000;
    static final int LETTER = 0x10001;
    static final int DIGIT = 0x10002;
    static final int ANY = 0x10003;     // any other character (only used inside a $string$)

    // One transition: (state, symbol) -> next. "link" = next node in the same slot
    private static class Node {
        int state, symbol, next;
        Node link;

        Node(int state, int symbol, int next, Node link) {
            this.state = state;
            this.symbol = symbol;
            this.next = next;
            this.link = link;
        }
    }

    private final Node[] slots = new Node[TABLE_SIZE];               // hash table: one linked list per slot
    private final Map<String, Integer> stateIds = new HashMap<>();   // CSV state name -> state number
    private final List<TokenType> accept = new ArrayList<>();        // token of each state (null = not final)

    // temporal hashFunction
    static int hashFunction(int symbol, int state) {
        long hash = (long) state + ((long) symbol << 6) + ((long) symbol << 16) - symbol;
        return (int) (hash % TABLE_SIZE);
    }

    // Adds a transition at the front of its slot's list
    // First we compute the slot with the hashFunction and then we create a node that will point to the new slot
    // This function solves collision problem using a linked list
    private void put(int state, int symbol, int next) {
        int slot = hashFunction(symbol, state);
        slots[slot] = new Node(state, symbol, next, slots[slot]);
    }

    // Walks the slot's list comparing the full key (state, symbol)
    public int get(int state, int symbol) {
        // Go to the slot the hash function gives, it goes through all the linked list
        for (Node n = slots[hashFunction(symbol, state)]; n != null; n = n.link) {
            // Case a node has the same symbol and state
            if (n.state == state && n.symbol == symbol) {
                return n.next;
            }
        }
        return -1; // It did not find it (error)
    }

    // Loads the CSV: columns 0-2 are state, accept, lexeme; the rest are symbols
    public static DFATable csvToTable(String path) throws IOException {
        DFATable table = new DFATable();
        List<String> lines = Files.readAllLines(Path.of(path));
        String[] header = lines.get(0).split(",");

        // Pass 1: number each state and read its accept token
        // (needed first because a transition can point to a state defined later)
        for (int i = 1; i < lines.size(); i++) {
            String[] row = lines.get(i).split(",", -1);
            table.stateIds.put(row[0], i - 1);
            table.accept.add(row[1].isEmpty() ? null : TokenType.valueOf(row[1]));
        }

        // Pass 2: store every non-empty cell as a transition
        for (int i = 1; i < lines.size(); i++) {
            String[] row = lines.get(i).split(",", -1);
            for (int col = 3; col < row.length; col++) {
                if (!row[col].isEmpty()) {
                    table.put(i - 1, symbolOf(header[col]), table.stateIds.get(row[col]));
                }
            }
        }
        // TODO: validate the CSV (unknown states, wrong number of columns...) with clear errors
        return table;
    }

    // Column name of the header -> symbol code
    private static int symbolOf(String column) {
        switch (column) {
            case "QMARK":
                return '?';
            case "TILDE":
                return '~';
            case "DOLLAR":
                return '$';
            case "DOT":
                return DOT;
            case "LETTER":
                return LETTER;
            case "DIGIT":
                return DIGIT;
            case "PERCENT":
                return '%';
            case "COMMA":
                return ',';
            case "BACKSLASH":
                return '\\';
            case "PLUS":
                return '+';
            case "MINUS":
                return '-';
            case "STAR":
                return '*';
            case "SLASH":
                return '/';
            case "EXCLAMATION":
                return '!';
            case "ANY":
                return ANY;

            default:
                return column.charAt(0);  // single-character columns: a, b, L...
        }
    }

    public int nextState(int state, char c) {
        int next = get(state, c);
        int cls = charClass(c);
        if (next == -1 && cls != -1) {
            next = get(state, cls);
        }
        if (next == -1) {
            next = get(state, ANY);
        }
        return next;
    }

    // Class of a character (only ASCII letters and digits count)
    private static int charClass(char c) {
        if (c == '.') return DOT;
        if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) return LETTER;
        if (c >= '0' && c <= '9') return DIGIT;
        return -1;  // no class (space, ';', '@'...)
    }

    // Token returned if the scanner stops in this state (null = not final)
    public TokenType acceptToken(int state) {
        return accept.get(state);
    }

    public int startState() {
        return stateIds.get("S");
    }
}
