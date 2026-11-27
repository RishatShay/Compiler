package ast;

/**
 * IfStatement : if Expression then Body [ else Body ] end
 *
 * {@code elseBody} is null when there is no else part.
 */
public class IfStatement extends Statement {
    public Expression condition;
    public final Body thenBody;
    public final Body elseBody;

    public IfStatement(int line, int column, Expression condition, Body thenBody, Body elseBody) {
        super(line, column);
        this.condition = condition;
        this.thenBody = thenBody;
        this.elseBody = elseBody;
    }
}
