package ast;

import java.util.List;

/**
 * Body : { SimpleDeclaration | Statement }
 *
 * Every item is either a {@link VariableDeclaration}, a {@link TypeDeclaration}
 * or a {@link Statement}, in source order.
 */
public class Body extends Node {
    public final List<Node> items;

    public Body(int line, int column, List<Node> items) {
        super(line, column);
        this.items = items;
    }
}
