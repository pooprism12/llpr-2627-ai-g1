package src;

/**
 * Grammar Type enumeration to get all the important grammar portions for creating the syntax tree to be used for the TAC
 */
public enum GrammarType {
    PROGRAM,
    WHILE,
    FOR,
    CONDITION,
    BLOCK,
    STATEMENT,
    ASSIGNMENT,
    IF_STATEMENT,
    ELIF_STATEMENT,
    ELSE_STATEMENT,
    RETURN,
    PRINT,
    VAR_DECLARE,
    EXPRESSION,
    TERM,
    FACTOR,
    FUNCTION_DECLARE,
    STRUCT,
    PARAMS,
    PARAM,
    ARITHMETIC_OPS,
    BOOLEAN_OPS,
    LOGIC_OPS,
    VAR_USED,
    VALUE
}
