import java.util.List;
import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {
        String excerpt = "fanumtax $ stdio.h $\n" +
                "aura prime four twenty six\n" +
                "    aura blewxji homo 2 slay\n" +
                "    aura n homo 32 slay\n" +
                "    aura r slay\n" +
                "    yap $ lol $ slay\n" +
                "    serving 0 slay\n" +
                "seven";

        List<Token> tokens = new Scanner(excerpt).tokenize();
        for (Token t : tokens) {
            System.out.println(t);
        }

        Parser parser = new Parser(tokens);
        parser.run();
        //  TACGenerator tac = new TACGenerator(parser.getRootAST());
        //  tac.writeTACFile("code.tac");
    }
}