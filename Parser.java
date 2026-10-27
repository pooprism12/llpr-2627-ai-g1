import java.io.*;
import java.util.*;

public class Parser {
    private List<Token> tokens;
    private int pos;
    private String line;
    private Scanner scan;
    private int[] vars;
    private String[] vars_id;

    public Parser() {
        line = "";
        scan = new Scanner(System.in);
        vars = new int[256];
        vars_id = new String[256];

        for (int i = 0; i < 256; i++) {
            vars[i] = 0;
            vars_id[i] = "";
        }
    }

    public void run() throws IOException {
        String token;

        System.out.println("Welcome to Programming Languages...");
        String input = new String(System.in.readAllBytes());
        tokens = new Scanner(input).tokenize();
        pos = 0;

        getToken();
        parseCode();
    }

    private void parseCode(String token) throws IOException {
        do {
            parseStmt(token, true); // TODO: It would be parse<token for <>>
            towen = getToken();
        } while (!token.equals("."));
    }
}
