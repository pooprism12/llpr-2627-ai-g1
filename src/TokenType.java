// Tokens returned by the scanner. Must match the "accept" column of DFAtable.csv
public enum TokenType {
    T_NO_STATE, T_ERROR,

    // identifiers and literals
    T_IDENTIFIER, T_INT_LIT, T_FLOAT_LIT, T_STRING_LIT,

    // types
    T_INT, T_FLOAT, T_BOOLEAN, T_VOID, T_CONSTANT, T_STRUCT, T_STRING,

    // control flow
    T_IF, T_ELIF, T_ELSE, T_WHILE, T_FOR, T_TO, T_SWITCH, T_CASE, T_DEFAULT,
    T_BREAK, T_RETURN, T_EXIT, T_ABORT,

    // other keywords
    T_MAIN, T_INCLUDE, T_DEFINE, T_PRINT, T_SCAN, T_NULL, T_TRUE, T_FALSE,

    // operators
    T_EQUAL, T_EQUAL_EQUAL, T_GREATER, T_GREAT_EQUAL, T_AND, T_OR,
    T_PLUS, T_MINUS, T_STAR, T_SLASH, T_PERCENT, T_NOT,

    // delimiters and symbols
    T_SEMICOLON, T_COLON, T_COMMA, T_OPEN_BRACKET, T_CLOSE_BRACKET,
    T_OPEN_PARENTHESIS, T_CLOSED_PARENTHESIS, T_QUOTATION, T_ARRAY, T_NEWLINE, T_TABULATE,

    // end of input (needed by the parser)
    T_EOF
}