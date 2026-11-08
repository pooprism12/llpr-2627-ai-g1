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

// Imports for data structures
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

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
    @objective: Handles errors that occur during parsing, such as invalid types, identifiers, and declarations.
    It acts as a stack, LIFO.
    @parameters: None
    @return: None
     */
    private final Deque<Set<String>> scopes = new ArrayDeque<Set<String>>();

    /*
    @objective: Initializes the parser error handler with a global scope (the global one)
    @parameters: None
    @return: None
     */
    public ParserErrorHandler() {
        scopes.push(new HashSet<>());
    }

    /*
    @objective: Enters a new scope for variable declarations -> pushes into the stack
    This method is called when entering a new block of code (e.g., a function or a loop).
    @parameters: None
    @return: None
     */
    public void enterScope() {
        scopes.push(new HashSet<>());
    }

    /*
    @objective: Exits the current scope for variable declarations -> pops from the stack
    This method is called when exiting a block of code (e.g., a function or a loop).
    @parameters: None
    @return: None
     */
    public void exitScope() {
        // If the only scope left is global, it cannot pop it
        if (scopes.size() == 1) {
            throw new IllegalStateException("Cannot exit the global parser scope");
        }
        scopes.pop();
    }

    /*
    @objective: Declares a new identifier in the current scope.
    If the identifier is already declared in the current scope,
    it throws a ParserException for duplicate declaration.
    @parameters:
        identifier: The token representing the identifier to be declared (Token)
    @return: None
     */
    public void declare(Token identifier) {
        if (identifier == null) {
            throw invalidIdentifier(null);
        }
        validateIdentifier(identifier);
        String name = identifier.getValue();
        // If peeking at the scope it cannot add the name, it's a duplication
        if (!scopes.peek().add(name)) {
            throw error(ErrorKind.DUPLICATE_DECLARATION,
                    "Duplicate declaration of '" + name + "'", identifier);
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
                || tokenType == TokenType.T_CHAR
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
