package lexer;

/**
 * All kinds of tokens the language may contain.
 */
public enum TokenType {

    // keywords
    ROUTINE,   // routine
    IS,        // is
    END,       // end
    VAR,       // var
    TYPE,      // type
    RECORD,    // record
    ARRAY,     // array
    WHILE,     // while
    LOOP,      // loop
    FOR,       // for
    IN,        // in
    REVERSE,   // reverse
    IF,        // if
    THEN,      // then
    ELSE,      // else
    PRINT,     // print
    RETURN,    // return
    AND,       // and
    OR,        // or
    XOR,       // xor
    NOT,       // not
    INTEGER,   // integer  (type keyword)
    REAL,      // real     (type keyword)
    BOOLEAN,   // boolean  (type keyword)
    TRUE,      // true
    FALSE,     // false

    // literals
    IDENTIFIER,       // main, x, size, ...
    INTEGER_LITERAL,  // 10, 42, ...
    REAL_LITERAL,     // 3.5, 2.0, ...

    // operators and delimiters
    ASSIGN,        // :=
    COLON,         // :
    SEMICOLON,     // ;
    COMMA,         // ,
    DOT,           // .
    RANGE,         // ..
    ARROW,         // =>
    LPAREN,        // (
    RPAREN,        // )
    LBRACKET,      // [
    RBRACKET,      // ]
    PLUS,          // +
    MINUS,         // -
    STAR,          // *
    SLASH,         // /
    PERCENT,       // %
    LESS,          // <
    LESS_EQUAL,    // <=
    GREATER,       // >
    GREATER_EQUAL, // >=
    EQUAL,         // =
    NOT_EQUAL,     // /=

    // service tokens
    EOF,           // end of input
    ERROR          // illegal character / lexical error
}
