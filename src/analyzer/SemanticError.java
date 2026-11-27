package analyzer;

/**
 * Thrown by the analyzer at the first semantic error.
 * {@link #getMessage()} gives the full text: "Semantic error at [line:column]: ...".
 */
public class SemanticError extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final int line;
    private final int column;

    public SemanticError(int line, int column, String message) {
        super(String.format("Semantic error at [%d:%d]: %s", line, column, message));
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
