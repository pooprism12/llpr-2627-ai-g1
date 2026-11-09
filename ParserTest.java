import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ParserTest {

    @Test
    void acceptsSimpleDeclaration() {
        Scanner scanner = new Scanner("aura x homo 5");
        List<Token> tokens = scanner.tokenize();
        Parser parser = new Parser(tokens);
        assertDoesNotThrow(() -> parser.run());
    }

}