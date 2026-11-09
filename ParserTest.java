import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ParserTest {

    // helper so every test doesnt repeat the parser + scanner setup
    private void parse(String code) throws Exception {
        Scanner scanner = new Scanner(code);
        List<Token> tokens = scanner.tokenize();
        Parser parser = new Parser(tokens);
        parser.run();
    }

    @Test
    void acceptMainProgramDeclaration() {
        assertDoesNotThrow(() -> parse("aura prime four twenty six serving 0 slay seven"));
    }

    @Test
    void acceptSimpleDeclaration() {
        assertDoesNotThrow(() -> parse("aura prime four twenty six aura x homo 5 slay serving 0 slay seven"));
    }

}