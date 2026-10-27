import java.io.*;
import java.util.*;

public class Parser {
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

        token = getToken();
        parseCode(token);
    }

    private void parseCode(String token) throws IOException {
        do {
            parseStmt(token, true); // TODO: It would be parse<token for <>>
            token = getToken();
        } while (!token.equals("."));
    }

    private void parseStmt (String token, boolean isStmt) {
        symbol = getNextSymbol;

    }


}
