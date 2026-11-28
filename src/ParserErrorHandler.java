// Imports for image handling and GUI components
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/*
Enumeration on the type of errors that can occur during parsing
 */
public class ParserErrorHandler {
    // The extends means it's a kind of Java runtime exception, so it can be thrown with throw
    // Static means that this class is associated with the outer class, and can be used without an instance of ParserErrorHandler
    public static final class ParserException extends RuntimeException {
        private final ErrorKind errorKind;
        private final String image;

        /*
        @objective: Constructs a new ParserException with the specified error kind and message.
        @parameters:
            errorKind: The kind of error that occurred during parsing (ErrorKind)
            message: A detailed message describing the error (String)
        @return: None
         */
        private ParserException(ErrorKind errorKind, String message, String image) {
            // Call the constructor of the superclass (RuntimeException) with the message
            super(message);
            this.errorKind = errorKind; // Whatever kind of error it is
            this.image = image;
        }

        /*
        @objective: Returns the kind of error that occurred during parsing.
        @parameters: None
        @return: The kind of error that occurred during parsing (ErrorKind)
         */
        public ErrorKind getErrorKind() {
            return errorKind;
        }

        private String getImage() {
            return image;
        }
    }

    /*
    @objective: Validates that the given token represents a valid type.
    If the token is null or does not represent a valid type, it throws a ParserException
    @parameters:
        type: The token representing the type to be validated (Token)
        allowVoid: A boolean indicating whether the 'void' type is allowed (boolean)
    @return: None
     */
    public void validateType(Token type, boolean allowVoid) {
        // If no type at all
        if (type == null) {
            throw error(ErrorKind.INVALID_TYPE, "Expected a type", null);
        }

        TokenType tokenType = type.getDatatype();
        // Check available types, also if void is allowed (e.g., a function)
        boolean valid = tokenType == TokenType.T_INT
                || tokenType == TokenType.T_FLOAT
                || tokenType == TokenType.T_BOOLEAN
                || tokenType == TokenType.T_STRING
                || (allowVoid && tokenType == TokenType.T_VOID);
        if (!valid) {
            throw invalidType(type);
        }
    }

    /*
    @objective: Validates that the given token represents a valid identifier.
    @parameters:
        identifier: The token representing the identifier to be validated (Token)
    @return: None
     */
    public void validateIdentifier(Token identifier) {
        // Check if the token is null
        if (identifier == null) {
            throw error(ErrorKind.INVALID_IDENTIFIER, "Invalid identifier ", null);
        }
        // Check the type and value of the token to ensure it is a valid identifier
        if (identifier.getDatatype() != TokenType.T_IDENTIFIER
                || identifier.getValue() == null
                || !identifier.getValue().matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw invalidIdentifier(identifier);
        }
    }

    /*
    @objective: Creates a ParserException for an invalid type error with the given token.
    @parameters:
        token: The token that caused the invalid type error (Token)
    @return: A ParserException representing the invalid type error
     */
    public ParserException invalidType(Token token) {
        return error(ErrorKind.INVALID_TYPE, "Invalid type '" + token.getValue() + "'", token);
    }

    /*
    @objective: Creates a ParserException for an invalid identifier error with the given token.
    @parameters:
        token: The token that caused the invalid identifier error (Token)
    @return: A ParserException representing the invalid identifier error
     */
    public ParserException invalidIdentifier(Token token) {
        return error(ErrorKind.INVALID_IDENTIFIER, "Invalid identifier" + " in line " + token.getLine(), token);
    }

    public ParserException expectedGlobalDeclaration(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Expected global variable or function" + " in line " + token.getLine(), token);
    }

    public ParserException functionUsedAsVariable(Token token) {
        return error(ErrorKind.INVALID_FUNCTION,
                "'" + token.getValue() + "' is a function, not a variable" + " in line " + token.getLine(), token);
    }

    public ParserException arithmeticRequiresNumbers(Token token) {
        return error(ErrorKind.INVALID_TYPE, "Arithmetic operations need numbers" + " in line " + token.getLine(), token);
    }

    public ParserException multipleMainFunctions(Token token) {
        return error(ErrorKind.INVALID_FUNCTION, "Multiple prime functions found " + " in line " + token.getLine(), token);
    }

    public ParserException unknownImport(Token token) {
        return error(ErrorKind.INVALID_IMPORT, "Unknown include '" + token.getValue() + "'" + " in line " + token.getLine(), token);
    }

    public ParserException expectedImportToken(TokenType expected, Token actual) {
        return error(ErrorKind.INVALID_IMPORT, "Expected token of type " + expected, actual);
    }

    public ParserException definitionsMustBeTopLevel(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Definitions are only allowed at the top level" + " in line " + token.getLine(), token);
    }

    public ParserException charLiteralMustContainOneCharacter(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "A char literal must contain exactly one character" + " in line " + token.getLine(), token);
    }

    public ParserException literalExpected(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Expected a literal value" + " in line " + token.getLine(), token);
    }

    public ParserException wholeArrayNotAllowed(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "A whole array cannot be used here. Use ~ to pick one element" + "in line " + token.getLine(), token);
    }

    public ParserException loopCounterMustBeMutableInteger(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "Counter of farming loop must be an aura variable" + " in line " + token.getLine(), token);
    }

    public ParserException invalidSwitchExpressionType(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "Switch expression must be an integer, float, boolean, or char" + " in line " + token.getLine(), token);
    }

    public ParserException duplicateSwitchCase(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Duplicate switch case value" + " in line " + token.getLine(), token);
    }

    public ParserException multipleSwitchDefaults(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "A switch can only have one default case" + " in line " + token.getLine(), token);
    }

    public ParserException switchLabelExpected(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Expected a case or default label", token);
    }

    public ParserException switchCaseRequired(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "A switch must contain at least one case or default label" + " in line " + token.getLine(), token);
    }

    public ParserException switchValueExpected(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "Expected a literal or defined constant as the case value", token);
    }

    public ParserException comparisonOperatorExpected(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Expected a comparison operator" + " in line " + token.getLine(), token);
    }

    public ParserException orderedComparisonRequiresNumbers(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "lowdiff and highdiff can only compare numbers" + " in line " + token.getLine(), token);
    }

    public ParserException statementExpected(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Error parsing the statement" + " in line " + token.getLine(), token);
    }

    public ParserException breakRequiresLoopOrSwitch(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "'dip' can only be used inside a loop or switch" + " in line " + token.getLine(), token);
    }

    public ParserException constantCannotBeAssigned(Token token) {
        return error(ErrorKind.INVALID_CONSTANT,
                "Cannot assign a value to the constant '" + token.getValue() + "'" + "in line " + token.getLine(), token);
    }

    public ParserException wholeArrayCannotBeAssigned(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "Cannot assign a whole array, use ~ to assign one element" + " in line " + token.getLine(), token);
    }

    public ParserException voidFunctionCannotReturnValue(Token token) {
        return error(ErrorKind.INVALID_FUNCTION, "A backrooms function cannot serve a value" + " in line " + token.getLine(), token);
    }

    public ParserException notAFunction(Token token) {
        return error(ErrorKind.INVALID_FUNCTION, "'" + token.getValue()
                + "' is not a function, it cannot be called", token);
    }

    public ParserException wrongArgumentCount(Token token, int expected, int found) {
        return error(ErrorKind.INVALID_FUNCTION, "'" + token.getValue()
                + "' expects " + expected + " argument(s) but got " + found, token);
    }

    public ParserException voidFunctionInExpression(Token token) {
        return error(ErrorKind.INVALID_TYPE, "'" + token.getValue()
                + "' is backrooms, it does not give a value", token);
    }

    public ParserException argumentMustBeArray(Token token) {
        return error(ErrorKind.INVALID_TYPE, "This argument of '" + token.getValue()
                + "' must be a whole array", token);
    }

    public ParserException scanTypeExpected(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Expected a type after the scan format specifier"
                + " in line " + token.getLine(), token);
    }

    public ParserException constantCannotBeScannedInto(Token token) {
        return error(ErrorKind.INVALID_CONSTANT,"Cannot scan input into the constant '"
                + token.getValue() + "'" + " in line " + token.getLine(), token);
    }

    public ParserException wholeArrayCannotBeScannedInto(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Cannot scan input into a whole array" + " in line " + token.getLine(), token);
    }

    public ParserException onlyStringArraysCanBePrintedWhole(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "Only yeet arrays can be printed whole, use ~ to print one element" + " in line " + token.getLine(), token);
    }

    public ParserException textRequiresStringArray(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Text can only be stored in a yeet array" + " in line " + token.getLine(), token);
    }

    public ParserException textDoesNotFitArray(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "The text does not fit in '" + token.getValue() + "'" + " in line " + token.getLine(), token);
    }

    public ParserException constantMustBeInitialized(Token token) {
        return error(ErrorKind.INVALID_CONSTANT,
                "The constant '" + token.getValue() + "' must be initialized" + " in line " + token.getLine(), token);
    }

    public ParserException arraySizeRequired(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "The array '" + token.getValue() + "' needs a size" + " in line " + token.getLine(), token);
    }

    public ParserException listRequiresArray(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "A list of values can only initialize an array, but '" +
                token.getValue() + "' is not an array" + " in line " + token.getLine(), token);
    }

    public ParserException tooManyArrayValues(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "Too many values for the array '"
                + token.getValue() + "'" + " in line " + token.getLine(), token);
    }

    public ParserException expressionExpected(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "Expected a number, variable, or an expression enclosed in parentheses", token);
    }

    public ParserException wholeArrayCannotBeAnIndex(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "A whole array cannot be used as an index" + " in line " + token.getLine(), token);
    }

    public ParserException arrayIndexExpected(Token token) {
        return error(ErrorKind.INVALID_DECLARATION,
                "Expected a number, variable or four...twenty after ~", token);
    }

    public ParserException valueIsNotAnArray(Token token) {
        return error(ErrorKind.INVALID_DECLARATION, "'" + token.getValue() + "' is not an array" + " in line " + token.getLine(), token);
    }

    public ParserException functionMustReturnValue(Token token) {
        return error(ErrorKind.INVALID_FUNCTION,
                "The function '" + token.getValue() + "' must serve a value" + " in line " + token.getLine(), token);
    }

    public ParserException unexpectedToken(TokenType expected, Token actual) {
        return error(ErrorKind.UNEXPECTED_TOKEN,
                "Expected " + expected + " but found " + actual.getDatatype() + " in line " + actual.getLine(), actual);
    }

    /*
    @objective: Creates a ParserException for a duplicate declaration error
    with the given identifier token.
    @parameters:
        identifier: The token representing the identifier declared twice (Token)
    @return: A ParserException representing the duplicate declaration error
     */
    public ParserException duplicateDeclaration(Token identifier) {
        return error(ErrorKind.DUPLICATE_DECLARATION,
                "Duplicate declaration of '" + identifier.getValue() + "'" + "in line " + identifier.getLine(), identifier);
    }

    /*
    @objective: Creates a ParserException for a type mismatch: the type found
    is not the one that was expected (there are no implicit conversions)
    @parameters:
        expected: The type that was expected (TokenType)
        found: The type that was found (TokenType)
        token: The token where the mismatch was found (Token)
    @return: A ParserException representing the invalid type error
     */
    public ParserException typeMismatch(TokenType expected, TokenType found, Token token) {
        return error(ErrorKind.INVALID_TYPE,
                "Type mismatch: expected " + typeName(expected) + " but found " + typeName(found) + " in line " + token.getLine(),
                token);
    }

    /*
    @objective: Translates a type token into the keyword of our language, so that the errors are readable
    @parameters:
        type: The type to translate (TokenType)
    @return: The keyword of the type, e.g. "aura" for T_INT (String)
     */
    private String typeName(TokenType type) {
        switch (type) {
            case T_INT:
                return "aura";
            case T_FLOAT:
                return "decimalaura";
            case T_BOOLEAN:
                return "fr?";
            case T_STRING:
                return "yeet";
            case T_VOID:
                return "backrooms";
            default:
                return type.toString();
        }
    }

    /*
    @objective: Creates a ParserException for an unrecognized variable error
    with the given identifier token.
    @parameters:
        identifier: The token representing the unrecognized variable (Token)
    @return: A ParserException representing the unrecognized variable error
     */
    public ParserException unrecognizedVariable(Token identifier) {
        return error(ErrorKind.UNRECOGNIZED_VARIABLE,
                "Unrecognized variable '" + identifier.getValue() + "'", identifier);
    }

    /*
    @objective: Creates the error for a word that the scanner could not recognize
    @parameters:
        token: The T_NO_STATE or T_ERROR token returned by the scanner (Token)
    @return: A ParserException describing the lexical error
     */
    public ParserException lexicalError(Token token) {
        if (token.getValue().startsWith("$")) {
            return error(ErrorKind.LEXICAL_ERROR, "String not closed, missing the final '$'", token);
        }
        return error(ErrorKind.LEXICAL_ERROR, "Invalid word, it does not belong to the language", token);
    }

    /*
    @objective: Displays a success message indicating that parsing completed successfully.
    @parameters: None
    @return: None
     */
    public void showSuccess() {
        showImage("code_works.png", "Success",
                "Parsing completed successfully.", JOptionPane.INFORMATION_MESSAGE);
    }

    public void showErrors(List<ParserException> diagnostics) {
        StringBuilder message = new StringBuilder();
        for (int i = 0; i < diagnostics.size(); i++) {
            message.append(i + 1).append(". ")
                    .append(diagnostics.get(i).getMessage()).append("<br>");
        }
        showImage(diagnostics.get(0).getImage(), "Parser errors",
                "<html>" + message + "</html>", JOptionPane.ERROR_MESSAGE);
    }

    /*
    @objective: Creates a ParserException with the specified error kind, details, and token.
    @parameters:
        kind: The kind of error that occurred during parsing (ErrorKind)
        details: Additional details about the error (String)
        token: The token that caused the error (Token)
    @return: A ParserException representing the specified error
     */
    private ParserException error(ErrorKind kind, String details, Token token) {
        String message = kind + ": " + details;
        // If there is no token, then provide an approximate location
        if (token != null) {
            message += " near '" + token.getValue() + "'";
            if (token.getLine() > 0) {
                message += " in line " + token.getLine();
            }
        }
        String image = "error_message.png";
        if (kind == ErrorKind.UNRECOGNIZED_VARIABLE) {
            image = "unrecognized_var.png";
        } else if (kind == ErrorKind.SEGMENTATION_FAULT) {
            image = "segmentation_fault.png";
        } else if (kind == ErrorKind.UNEXPECTED_TOKEN) {
            image = "UnexpectedToken.png";
        } else if (kind == ErrorKind.DUPLICATE_DECLARATION) {
            image = "duplicates.png";
        } else if (kind == ErrorKind.INVALID_FUNCTION) {
            image = "invalid_function.png";
        } else if (kind == ErrorKind.INVALID_IDENTIFIER) {
            image = "invalid_ID.png";
        }
        return new ParserException(kind, message, image);
    }

    /*
    @objective: Displays an image with a message in a dialog box.
    @parameters:
        filename: The name of the image file to be displayed (String)
        title: The title of the dialog box (String)
        message: The message to be displayed alongside the image (String)
        messageType: The type of message (e.g., JOptionPane.INFORMATION_MESSAGE) (int)
    @return: None
     */
    private void showImage(String filename, String title, String message, int messageType) {
        Path imagePath = Paths.get("images", filename);
        if (!Files.isRegularFile(imagePath)) {
            throw new IllegalStateException("Image file not found: " + imagePath.toAbsolutePath());
        }

        if (GraphicsEnvironment.isHeadless()) {
            System.out.println(message + " (image: " + imagePath + ")");
            return;
        }

        // Load the image and display it in a dialog box
        try {
            BufferedImage image = ImageIO.read(imagePath.toFile());
            if (image == null) {
                throw new IOException("Unsupported or invalid image: " + imagePath);
            }
            // Scale the image to a width of 480 pixels while maintaining the aspect ratio
            Image scaledImage = image.getScaledInstance(480, -1, Image.SCALE_SMOOTH);
            // Create a JLabel with the message and the scaled image, and display it in a JOptionPane
            JLabel content = new JLabel(message, new ImageIcon(scaledImage), JLabel.CENTER);
            // Display the dialog box with the specified title and message type
            JOptionPane.showMessageDialog(null, content, title, messageType);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load image: " + imagePath, e);
        }
    }
}
