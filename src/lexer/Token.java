package lexer;

/**
 * A single token produced by the lexer.
 *
 * Every token knows:
 *   - its {@link TokenType},
 *   - the exact piece of source text it was built from ({@code lexeme}),
 *   - its position in the source ({@code line}, {@code column} of the first character.
 *
 * For literals the already-parsed value is stored too:
 *   - {@code intValue}  is meaningful only for INTEGER_LITERAL,
 *   - {@code realValue} is meaningful only for REAL_LITERAL.
 */
public class Token {

    private final TokenType type;
    private final String lexeme;
    private final int line;
    private final int column;

    // parsed literal values
    private final long intValue;
    private final double realValue;

    /** Full constructor, used internally (and for literals). */
    public Token(TokenType type, String lexeme, int line, int column,
                 long intValue, double realValue) {
        this.type = type;
        this.lexeme = lexeme;
        this.line = line;
        this.column = column;
        this.intValue = intValue;
        this.realValue = realValue;
    }

    /** Constructor for ordinary tokens */
    public Token(TokenType type, String lexeme, int line, int column) {
        this(type, lexeme, line, column, 0L, 0.0);
    }

    /** Factory for an integer literal */
    public static Token integer(String lexeme, int line, int column, long value) {
        return new Token(TokenType.INTEGER_LITERAL, lexeme, line, column, value, 0.0);
    }

    /** Factory for a real literal */
    public static Token real(String lexeme, int line, int column, double value) {
        return new Token(TokenType.REAL_LITERAL, lexeme, line, column, 0L, value);
    }

    // getters
    public TokenType getType() {
        return type;
    }

    public String getLexeme() {
        return lexeme;
    }

    public int getLine() {
        return line;
    }

    public int getColumn() {
        return column;
    }

    public long getIntValue() {
        return intValue;
    }

    public double getRealValue() {
        return realValue;
    }

    @Override
    public String toString() {
        String position = String.format("[%d:%d]", line, column);
        String value = "";
        if (type == TokenType.INTEGER_LITERAL) {
            value = " -> " + intValue;
        } else if (type == TokenType.REAL_LITERAL) {
            value = " -> " + realValue;
        }
        return String.format("%-9s %-16s '%s'%s", position, type, lexeme, value);
    }
}
