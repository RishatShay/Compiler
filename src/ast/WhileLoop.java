package ast;

/** WhileLoop : while Expression loop Body end */
public class WhileLoop extends Statement {
    public Expression condition;
    public final Body body;

    public WhileLoop(int line, int column, Expression condition, Body body) {
        super(line, column);
        this.condition = condition;
        this.body = body;
    }
}
