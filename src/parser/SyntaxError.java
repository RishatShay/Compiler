package parser;

/**
 * Thrown by the parser at the first syntax error.
 * {@link #getMessage()} gives the full text: "Syntax error at [line:column]: ...".
 */
public class SyntaxError extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final int line;
    private final int column;

    public SyntaxError(int line, int column, String message) {
        super(String.format("Syntax error at [%d:%d]: %s", line, column, message));
        this.line = line;
        this.column = column;
    }

    public int getLine() {
        return line;
    }

    public int getColumn() {
        return column;
    }
}
