// Class to read code snippets from a text file for testing the parser

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

final class TestSnippetReaderParser {
    // Read a code snippet from the test-codes-for-the-parser.txt file based on the provided id
    private TestSnippetReaderParser() {
    }

    // This method is not private because it is used in the ParserTestSuccessful and ParserTestFailure classes
    static String readSnippet(String id) throws IOException {
        // Read all lines from the test-codes-for-the-parser.txt file using UTF-8 encoding
        List<String> lines = Files.readAllLines(
                Paths.get("test_snippets", "test-codes-for-the-parser.txt"),
                StandardCharsets.UTF_8);

        // Define the start and end markers for the snippet based on the unique id
        String startMarker = "# BEGIN " + id;
        String endMarker = "# END " + id;
        // Use a StringBuilder to accumulate the lines of the snippet
        StringBuilder snippet = new StringBuilder();
        // Use a boolean flag to indicate when we are reading the snippet lines
        boolean reading = false;

        // Iterate through each line in the file
        // If it encounters the start marker, it sets reading to true
        // If it encounters the end marker, it returns the accumulated snippet
        // If it is reading, it appends the line to the snippet
        for (String line : lines) {
            if (!reading) {
                if (line.equals(startMarker)) {
                    reading = true;
                }
            } else if (line.equals(endMarker)) {
                return snippet.toString();
            } else {
                snippet.append(line).append(System.lineSeparator());
            }
        }

        throw new IllegalArgumentException("Snippet markers not found for: " + id);
    }
}
