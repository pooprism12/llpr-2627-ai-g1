import java.util.List;
import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {

        // String excerpt = "fanumtax $ stdio $ aura prime four twenty six serving 0 slay seven";
        String excerpt = "fanumtax $ stdio $ " +
                "aura prime four twenty six " +
                "yap ( $ Hello $ ) slay" +
                "serving 0 slay " +
                "seven";

        List<Token> tokens = new Scanner(excerpt).tokenize();
        for (Token t : tokens) {
            System.out.println(t);
        }

        Parser parser = new Parser(tokens);
        parser.run();
    }
}