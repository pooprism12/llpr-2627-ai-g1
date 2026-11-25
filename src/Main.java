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

        List<Token> tokens = new Scanner(excerpt.toString()).tokenize();
        for (Token t : tokens) {
            System.out.println(t);
        }

        Parser parser = new Parser(tokens);
        parser.run();
        //  TACGenerator tac = new TACGenerator(parser.getRootAST());
        //  tac.writeTACFile("code.tac");
    }
}