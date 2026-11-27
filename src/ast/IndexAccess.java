package ast;

/** ModifiablePrimary part: target [ Expression ] */
public class IndexAccess extends Expression {
    public Expression target;
    public Expression index;

    public IndexAccess(int line, int column, Expression target, Expression index) {
        super(line, column);
        this.target = target;
        this.index = index;
    }
}
