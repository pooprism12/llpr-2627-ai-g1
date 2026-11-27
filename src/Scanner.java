import java.io.IOException;
import java.io.UncheckedIOException;

import java.util.ArrayList;
import java.util.List;



public class Scanner {
    private String input;
    private static final String path = "DFAtable.csv";
    private static final DFATable dfaTable;


    static {
        try {
            dfaTable = DFATable.csvToTable(path);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public Scanner (String input) {
        this.input = input;
    }

    // use the following code for reference ^^
    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        int line = 1;
        Token token;
        String token_string;
        int begin_index = 0;
        while (i < input.length()) {
            while (i < input.length() && Character.isWhitespace(input.charAt(i))) {   // línea 35
                if (input.charAt(i) == '\n') {
                    line++;
                }
                i++;
            }
            if (i >= input.length()) {
                break;
            }
            begin_index = i;
            int tokenLine = line;

            // read from $ to the next $, including the spaces
            if (input.charAt(i) == '$' && i + 1 < input.length() && !Character.isWhitespace(input.charAt(i + 1))){
                int close = input.indexOf('$', i + 1);
                if (close == -1) {
                    tokens.add(new Token(TokenType.T_ERROR, input.substring(i), tokenLine));
                    break;
                }
                tokens.add(new Token(TokenType.T_STRING_LIT, input.substring(i, close + 1), tokenLine));
                // Count the line breaks inside the string, so that the next tokens keep the right line
                for (int k = i; k <= close; k++) {
                    if (input.charAt(k) == '\n') {
                        line++;
                    }
                }
                i = close + 1;
                continue;
            }

            while (i < input.length() && !Character.isWhitespace(input.charAt(i))) {  // línea 39
                i++;
            }
            token_string = input.substring(begin_index,i);
            token = nextToken(token_string, begin_index, tokenLine);

            if (token != null) {
                tokens.add(token);
            } else {
                throw new RuntimeException("Unknown character: " + input.charAt(i)); // double check this condition
            }
            if (i < input.length() && input.charAt(i) == '\n') {
                line++;
            }
            i++;
        }
        tokens.add(new Token(TokenType.T_EOF, "", line));
        return tokens;
    }

    private Token nextToken(String token_string, int curr_pos, int line) {
        int state = dfaTable.startState();
        int state_flag;
        int i = 0;
        int ascii_char;
        int next;
        TokenType final_token_type;
        Token lastAcceptedType = null;
        boolean invalid = false;

        if (curr_pos >= input.length()) {
            return null;
        }
        while (i < token_string.length()) {
             next = dfaTable.nextState(state, token_string.charAt(i));
             state = next;
             if (state == -1) {
                 invalid = true;
                 break;
             }
             i++;
        }
        if (invalid) {
            if (token_string.matches("[A-Za-z_][A-Za-z0-9_]*\\.[hH]")
                    && Includes.fromName(token_string) != Includes.T_UNKNOWN) {
                return new Token(TokenType.T_IDENTIFIER, token_string, line);
            }
            lastAcceptedType = new Token(TokenType.T_NO_STATE, token_string, line);
        }
        else {
            final_token_type = dfaTable.acceptToken(state);
            // The word ended in a non-final state (ex "3."), so it is not a valid token
            if (final_token_type == null) {
                return new Token(TokenType.T_NO_STATE, token_string, line);
            }
            lastAcceptedType = new Token(final_token_type, token_string, line);
        }
        return lastAcceptedType;
    }




}

