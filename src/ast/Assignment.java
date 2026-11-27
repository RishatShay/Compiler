package ast;

/**
 * Assignment : ModifiablePrimary := Expression
 *
 * {@code target} is a {@link Name}, {@link MemberAccess} or {@link IndexAccess}.
 */
public class Assignment extends Statement {
    public Expression target;
    public Expression value;

    public Assignment(int line, int column, Expression target, Expression value) {
        super(line, column);
        this.target = target;
        this.value = value;
    }
}
