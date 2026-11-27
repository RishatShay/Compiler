package ast;

/**
 * ForLoop : for Identifier in Range [ reverse ] loop Body end
 * Range   : Expression [ .. Expression ]
 *
 * {@code to} is null when the range is a single expression
 * (iteration over the elements of an array).
 * The loop variable is declared implicitly, so the parser creates no declaration for it.
 */
public class ForLoop extends Statement {
    public final String variable;
    public Expression from;
    public Expression to;
    public final boolean reverse;
    public final Body body;

    /** Set by the analyzer: the implicit declaration of the loop variable. */
    public VariableDeclaration declaration;

    public ForLoop(int line, int column, String variable, Expression from, Expression to,
                   boolean reverse, Body body) {
        super(line, column);
        this.variable = variable;
        this.from = from;
        this.to = to;
        this.reverse = reverse;
        this.body = body;
    }
}
