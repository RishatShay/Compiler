package lexer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hand-written lexical analyzer (scanner) for the "Project I" language.
 *
 * The scanner reads the whole source text and returns the complete list of
 * tokens (the "buffer" strategy). Internally it works character by character
 * using a big switch statement.
 *
 * Design notes:
 *   - white space and line breaks are just separators and produce no tokens
 *     (the only real separator in the language is ';');
 *   - single-line comments "// ..." are dropped;
 *   - illegal characters do not stop the scanner: an ERROR token is emitted,
 *     the problem is recorded, and scanning continues;
 *   - the token stream always ends with an EOF token.
 */
public class Lexer {
    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();

    static {
        KEYWORDS.put("routine", TokenType.ROUTINE);
        KEYWORDS.put("is",      TokenType.IS);
        KEYWORDS.put("end",     TokenType.END);
        KEYWORDS.put("var",     TokenType.VAR);
        KEYWORDS.put("type",    TokenType.TYPE);
        KEYWORDS.put("record",  TokenType.RECORD);
        KEYWORDS.put("array",   TokenType.ARRAY);
        KEYWORDS.put("while",   TokenType.WHILE);
        KEYWORDS.put("loop",    TokenType.LOOP);
        KEYWORDS.put("for",     TokenType.FOR);
        KEYWORDS.put("in",      TokenType.IN);
        KEYWORDS.put("reverse", TokenType.REVERSE);
        KEYWORDS.put("if",      TokenType.IF);
        KEYWORDS.put("then",    TokenType.THEN);
        KEYWORDS.put("else",    TokenType.ELSE);
        KEYWORDS.put("print",   TokenType.PRINT);
        KEYWORDS.put("return",  TokenType.RETURN);
        KEYWORDS.put("and",     TokenType.AND);
        KEYWORDS.put("or",      TokenType.OR);
        KEYWORDS.put("xor",     TokenType.XOR);
        KEYWORDS.put("not",     TokenType.NOT);
        KEYWORDS.put("integer", TokenType.INTEGER);
        KEYWORDS.put("real",    TokenType.REAL);
        KEYWORDS.put("boolean", TokenType.BOOLEAN);
        KEYWORDS.put("true",    TokenType.TRUE);
        KEYWORDS.put("false",   TokenType.FALSE);
    }

    private final String source;
    private final List<Token> tokens = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    // Current position in the source.
    private int pos = 0;
    private int line = 1;
    private int column = 1;

    // Start position of the token being scanned right now.
    private int tokenStart = 0;
    private int tokenLine = 1;
    private int tokenColumn = 1;

    public Lexer(String source) {
        this.source = source;
    }

    public List<Token> tokenize() {
        while (true) {
            skipWhitespaceAndComments();
            if (isAtEnd()) {
                break;
            }
            scanToken();
        }
        addTokenAt(TokenType.EOF, "", line, column);
        return tokens;
    }

    /** Lexical errors collected during scanning (empty if the input is clean). */
    public List<String> getErrors() {
        return errors;
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    // Core scanning

    /** Recognizes a single token starting at the current position. */
    private void scanToken() {
        tokenStart = pos;
        tokenLine = line;
        tokenColumn = column;

        char c = advance();
        switch (c) {
            // one-character delimiters
            case ';': addToken(TokenType.SEMICOLON); break;
            case ',': addToken(TokenType.COMMA);     break;
            case '(': addToken(TokenType.LPAREN);    break;
            case ')': addToken(TokenType.RPAREN);    break;
            case '[': addToken(TokenType.LBRACKET);  break;
            case ']': addToken(TokenType.RBRACKET);  break;
            case '+': addToken(TokenType.PLUS);      break;
            case '-': addToken(TokenType.MINUS);     break;
            case '*': addToken(TokenType.STAR);      break;
            case '%': addToken(TokenType.PERCENT);   break;

            // operators needing one character of look-ahead
            case ':': addToken(match('=') ? TokenType.ASSIGN : TokenType.COLON); break;
            case '<': addToken(match('=') ? TokenType.LESS_EQUAL : TokenType.LESS); break;
            case '>': addToken(match('=') ? TokenType.GREATER_EQUAL : TokenType.GREATER); break;
            case '=': addToken(match('>') ? TokenType.ARROW : TokenType.EQUAL); break;

            case '/': addToken(match('=') ? TokenType.NOT_EQUAL : TokenType.SLASH); break;

            case '.': addToken(match('.') ? TokenType.RANGE : TokenType.DOT); break;

            default:
                if (isDigit(c)) {
                    scanNumber();
                } else if (isIdentifierStart(c)) {
                    scanIdentifierOrKeyword();
                } else {
                    // illegal character, record and continue
                    String lexeme = String.valueOf(c);
                    errors.add(String.format(
                            "Lexical error at [%d:%d]: illegal character '%s'",
                            tokenLine, tokenColumn, lexeme));
                    addToken(TokenType.ERROR);
                }
                break;
        }
    }

    /** Reads an integer or a real literal (real = digits '.' digits). */
    private void scanNumber() {
        while (isDigit(peek())) {
            advance();
        }

        boolean isReal = peek() == '.' && isDigit(peekNext());
        if (isReal) {
            advance(); // consume '.'
            while (isDigit(peek())) {
                advance();
            }
        }

        String lexeme = source.substring(tokenStart, pos);
        if (isReal) {
            tokens.add(Token.real(lexeme, tokenLine, tokenColumn, Double.parseDouble(lexeme)));
        } else {
            try {
                tokens.add(Token.integer(lexeme, tokenLine, tokenColumn, Long.parseLong(lexeme)));
            } catch (NumberFormatException e) {
                errors.add(String.format(
                        "Lexical error at [%d:%d]: integer literal '%s' is too large",
                        tokenLine, tokenColumn, lexeme));
                addToken(TokenType.ERROR);
            }
        }
    }

    /** Reads an identifier and turns it into a keyword token if it is reserved. */
    private void scanIdentifierOrKeyword() {
        while (isIdentifierPart(peek())) {
            advance();
        }
        String lexeme = source.substring(tokenStart, pos);
        TokenType type = KEYWORDS.getOrDefault(lexeme, TokenType.IDENTIFIER);
        addToken(type);
    }


    // White space and comments

    private void skipWhitespaceAndComments() {
        while (!isAtEnd()) {
            char c = peek();
            if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                advance();
            } else if (c == '/' && peekNext() == '/') {
                while (!isAtEnd() && peek() != '\n') {
                    advance();
                }
            } else {
                break;
            }
        }
    }

    // Helpers

    private boolean isAtEnd() {
        return pos >= source.length();
    }

    /** Returns the current character and moves one step forward. */
    private char advance() {
        char c = source.charAt(pos);
        pos++;
        if (c == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }
        return c;
    }

    /** Consumes the current character only if it equals {@code expected}. */
    private boolean match(char expected) {
        if (isAtEnd() || source.charAt(pos) != expected) {
            return false;
        }
        advance();
        return true;
    }

    /** Current character without consuming it ('\0' at the end of input). */
    private char peek() {
        return isAtEnd() ? '\0' : source.charAt(pos);
    }

    /** Character right after the current one ('\0' if there is none). */
    private char peekNext() {
        return (pos + 1 >= source.length()) ? '\0' : source.charAt(pos + 1);
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean isIdentifierStart(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }

    private static boolean isIdentifierPart(char c) {
        return isIdentifierStart(c) || isDigit(c);
    }

    /** Adds a token whose lexeme is the text between tokenStart and pos. */
    private void addToken(TokenType type) {
        String lexeme = source.substring(tokenStart, pos);
        addTokenAt(type, lexeme, tokenLine, tokenColumn);
    }

    private void addTokenAt(TokenType type, String lexeme, int line, int column) {
        tokens.add(new Token(type, lexeme, line, column));
    }
}
