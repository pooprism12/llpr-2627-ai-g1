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
        parser.run();

        // Generate the TAC file from the AST
        TACGenerator tac = new TACGenerator(parser.getRootAST());
        tac.writeTACFile("code.tac");
    }
}