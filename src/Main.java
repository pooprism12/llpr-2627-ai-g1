import java.io.BufferedReader;
import java.io.FileReader;
import java.util.List;
import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {
        BufferedReader reader = new BufferedReader(new FileReader("code.txt"));
        String line = null;
        StringBuilder excerpt = new StringBuilder();
        String ls = System.getProperty("line.separator");
        try {
            while((line = reader.readLine()) != null) {
                excerpt.append(line);
                excerpt.append(ls);
            }

        } finally {
            reader.close();
        }

        // Tokenize the text file containing the code and print all the tokens within the code
        List<Token> tokens = new Scanner(excerpt.toString()).tokenize();
        for (int i = 0; i < tokens.size(); i++) {
            System.out.println(tokens.get(i));
        }

        // Parse and create the AST from the tokens
        Parser parser = new Parser(tokens);
        try {
            parser.run();
        } catch (ParserErrorHandler.ParserException e) {
            // The errors were already shown in the window, here they are also listed in the console
            System.out.println("Compilation failed with " + parser.getDiagnostics().size() + " error(s):");
            for (ParserErrorHandler.ParserException error : parser.getDiagnostics()) {
                System.out.println("  " + error.getMessage());
            }
            return;     // The TAC is only generated if the code has no errors
        }

        // Generate the TAC file from the AST
        TACGenerator tac = new TACGenerator(parser.getRootAST());
        tac.writeTACFile("code.tac");
    }
}