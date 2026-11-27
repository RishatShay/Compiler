package ast;

/**
 * Base class of every node of the program tree.
 *
 * Every node remembers the position (line, column) of the token it was built
 * from. For binary expressions, member and index access this is the position
 * of the operator ('+', '.', '['), for all other nodes it is the position of
 * the first token of the construct.
 */
public abstract class Node {
    public final int line;
    public final int column;

    protected Node(int line, int column) {
        this.line = line;
        this.column = column;
    }
}
