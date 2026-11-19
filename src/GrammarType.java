
/**
 * Grammar Type enumeration to get all the important grammar portions for creating the syntax tree to be used for the TAC
 */
public enum GrammarType {
    PROGRAM,
    IMPORT,
    WHILE,
    FOR,
    SWITCH,
    CASE,
    DEFAULT,
    BREAK,
    EXIT,
    ABORT,
    DEFINE,
    BLOCK,
    STATEMENT,
    ASSIGNMENT,
    IF_STATEMENT,
    ELIF_STATEMENT,
    ELSE_STATEMENT,
    RETURN,
    PRINT,
    SCAN,
    TEXT,                   // literal array of chars
    VAR_DECLARE,
    EXPRESSION,
    TERM,
    FACTOR,
    FUNCTION_DECLARE,
    STRUCT,
    PARAMS,
    PARAM,
    LOGIC_OPS,
    CONDITION,
    VAR_USED,
    VALUE,
    ARRAY_ACCESS,           // nums-i - one element, leaf is the index
    ARRAY_USED,              // nums - whole array
    ARRAY_ASSIGNMENT,        // leaves become [index, value]
    ARRAY_DECLARE
}
