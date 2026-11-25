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

/*
Enumeration on the type of errors that can occur during parsing
 */
public class ParserErrorHandler {
    // The extends means it's a kind of Java runtime exception, so it can be thrown with throw
    // Static means that this class is associated with the outer class, and can be used without an instance of ParserErrorHandler
    public static final class ParserException extends RuntimeException {
        private final ErrorKind errorKind;

        /*
        @objective: Constructs a new ParserException with the specified error kind and message.
        @parameters:
            errorKind: The kind of error that occurred during parsing (ErrorKind)
            message: A detailed message describing the error (String)
        @return: None
         */
        private ParserException(ErrorKind errorKind, String message) {
            // Call the constructor of the superclass (RuntimeException) with the message
            super(message);
            this.errorKind = errorKind; // Whatever kind of error it is
        }

        /*
        @objective: Returns the kind of error that occurred during parsing.
        @parameters: None
        @return: The kind of error that occurred during parsing (ErrorKind)
         */
        public ErrorKind getErrorKind() {
            return errorKind;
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
            throw error(ErrorKind.INVALID_TYPE,
                    "Invalid type '" + type.getValue() + "'", type);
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
            throw error(ErrorKind.INVALID_IDENTIFIER, "Invalid identifier", null);
        }
        // Check the type and value of the token to ensure it is a valid identifier
        if (identifier.getDatatype() != TokenType.T_IDENTIFIER
                || identifier.getValue() == null
                || !identifier.getValue().matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw error(ErrorKind.INVALID_IDENTIFIER, "Invalid identifier", identifier);
        }
    }

    /*
    @objective: Creates a ParserException for an invalid type error with the given token.
    @parameters:
        token: The token that caused the invalid type error (Token)
    @return: A ParserException representing the invalid type error
     */
    public ParserException invalidType(Token token) {
        return error(ErrorKind.INVALID_TYPE, "Invalid type", token);
    }

    /*
    @objective: Creates a ParserException for an invalid identifier error with the given token.
    @parameters:
        token: The token that caused the invalid identifier error (Token)
    @return: A ParserException representing the invalid identifier error
     */
    public ParserException invalidIdentifier(Token token) {
        return error(ErrorKind.INVALID_IDENTIFIER, "Invalid identifier", token);
    }

    /*
    @objective: Creates a ParserException for an invalid declaration error with
    the given details and token.
    @parameters:
        details: Additional details about the invalid declaration (String)
        token: The token that caused the invalid declaration error (Token)
    @return: A ParserException representing the invalid declaration error
     */
    public ParserException invalidDeclaration(String details, Token token) {
        return error(ErrorKind.INVALID_DECLARATION, details, token);
    }

    public ParserException unexpectedToken(TokenType expected, Token actual) {
        return error(ErrorKind.UNEXPECTED_TOKEN,
                "Expected " + expected + " but found " + actual.getDatatype(), actual);
    }

    /*
    @objective: Creates a ParserException for an invalid import error with
    the given details and token.
    @parameters:
        details: Additional details about the invalid import (String)
        token: The token that caused the invalid import error (Token)
    @return: A ParserException representing the invalid import error
     */
    public ParserException invalidImport(String details, Token token) {
        return error(ErrorKind.INVALID_IMPORT, details, token);
    }

    /*
    @objective: Creates a ParserException for an invalid struct error
    with the given details and token.
    @parameters:
        details: Additional details about the invalid struct (String)
        token: The token that caused the invalid struct error (Token)
    @return: A ParserException representing the invalid struct error
     */
    public ParserException invalidStruct(String details, Token token) {
        return error(ErrorKind.INVALID_STRUCT, details, token);
    }

    /*
    @objective: Creates a ParserException for an invalid function error
    with the given details and token.
    @parameters:
        details: Additional details about the invalid function (String)
        token: The token that caused the invalid function error (Token)
    @return: A ParserException representing the invalid function error
     */
    public ParserException invalidFunction(String details, Token token) {
        return error(ErrorKind.INVALID_FUNCTION, details, token);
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
                "Duplicate declaration of '" + identifier.getValue() + "'", identifier);
    }

    /*
    @objective: Creates a ParserException for an invalid use of a constant (locked)
    with the given details and token.
    @parameters:
        details: Additional details about the invalid use of the constant (String)
        token: The token of the constant (Token)
    @return: A ParserException representing the invalid constant error
     */
    public ParserException invalidConstant(String details, Token token) {
        return error(ErrorKind.INVALID_CONSTANT, details, token);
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
                "Type mismatch: expected " + typeName(expected) + " but found " + typeName(found), token);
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
    @objective: Creates a ParserException for a segmentation fault
    error with the given details and token.
    @parameters:
        details: Additional details about the segmentation fault (String)
        token: The token that caused the segmentation fault error (Token)
    @return: A ParserException representing the segmentation fault error
     */
    public ParserException segmentationFault(String details, Token token) {
        return error(ErrorKind.SEGMENTATION_FAULT, details, token);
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
        showImage(image, "Parser error", message, JOptionPane.ERROR_MESSAGE);
        return new ParserException(kind, message);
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
