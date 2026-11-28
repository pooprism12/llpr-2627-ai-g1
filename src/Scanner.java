import java.io.IOException;

import java.util.ArrayList;
import java.util.List;

/*
Lexical analyzer: splits the source code into tokens by simulating the DFA of DFAtable.csv
character by character (no regular expressions are used).
 */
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

    /*
    @objective: Splits the whole input into tokens. Words are separated by whitespace,
    except strings ($ followed by a non-space character), which can contain spaces.
    @parameters: None
    @return: List of tokens, always ending with T_EOF (List<Token>)
    */
    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        int line = 1;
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

            // A $ followed by a non-space character opens a string, read with the DFA until the closing $
            if (input.charAt(i) == '$' && i + 1 < input.length() && !Character.isWhitespace(input.charAt(i + 1))){
                Token string = nextString(i, tokenLine);
                tokens.add(string);
                // Count the line breaks inside the string, so that the next tokens keep the right line
                for (int k = 0; k < string.getValue().length(); k++) {
                    if (string.getValue().charAt(k) == '\n') {
                        line++;
                    }
                }
                i += string.getValue().length();
                continue;
            }

            while (i < input.length() && !Character.isWhitespace(input.charAt(i))) {  // línea 39
                i++;
            }
            token_string = input.substring(begin_index,i);
            tokens.add(nextToken(token_string, tokenLine));

            if (i < input.length() && input.charAt(i) == '\n') {
                line++;
            }
            i++;
        }
        tokens.add(new Token(TokenType.T_EOF, "", line));
        return tokens;
    }

    /*
    @objective: Runs the DFA over one word and returns the token of the state where it stops
    @parameters:
        token_string: The word to recognize (String)
        line: Line where the word starts (int)
    @return: The recognized token, or T_NO_STATE if the word is not part of the language (Token)
     */
    private Token nextToken(String token_string, int line) {
        int state = runDFA(token_string);

        if (state == -1) {
            // Library names of fanumtax (e.g. stdio.h)
            if (isLibraryName(token_string)) {
                return new Token(TokenType.T_IDENTIFIER, token_string, line);
            }
            return new Token(TokenType.T_NO_STATE, token_string, line);
        }
        TokenType final_token_type = dfaTable.acceptToken(state);
        // The word ended in a non-final state (ex "3."), so it is not a valid token
        if (final_token_type == null) {
            return new Token(TokenType.T_NO_STATE, token_string, line);
        }
        return new Token(final_token_type, token_string, line);
    }

    /*
    @objective: Simulates the DFA character by character from the start state
    @parameters:
        word: Characters to read (String)
    @return: The state where the DFA stops, or -1 if there is no transition (int)
     */
    private int runDFA(String word) {
        int state = dfaTable.startState();
        for (int i = 0; i < word.length() && state != -1; i++) {
            state = dfaTable.nextState(state, word.charAt(i));
        }
        return state;
    }

    /*
    @objective: Reads a string starting at a $ with the DFA. Spaces and line breaks are inside
    the string (ANY column), and it stops as soon as the DFA reaches the T_STRING_LIT state (closing $).
    @parameters:
        start: Position of the opening $ (int)
        line: Line where the string starts (int)
    @return: T_STRING_LIT, or T_ERROR if the string is never closed (Token)
     */
    private Token nextString(int start, int line) {
        int state = dfaTable.startState();
        int end = start;
        while (end < input.length()) {
            int next = dfaTable.nextState(state, input.charAt(end));
            if (next == -1) {
                break;
            }
            state = next;
            end++;
            if (dfaTable.acceptToken(state) == TokenType.T_STRING_LIT) {
                return new Token(TokenType.T_STRING_LIT, input.substring(start, end), line);
            }
        }
        return new Token(TokenType.T_ERROR, input.substring(start, end), line);
    }

    /*
    @objective: Checks a library name like "stdio.h". The DFA has no '.' after an identifier,
    so the part before ".h" is recognized with the DFA and the library with the Includes enum.
    @parameters:
        word: The word to check (String)
    @return: True if it is the name of a known library (boolean)
     */
    private boolean isLibraryName(String word) {
        if (word.length() < 3 || !word.endsWith(".h")) {
            return false;
        }
        int state = runDFA(word.substring(0, word.length() - 2));
        return state != -1
                && dfaTable.acceptToken(state) == TokenType.T_IDENTIFIER
                && Includes.fromName(word) != Includes.T_UNKNOWN;
    }
}