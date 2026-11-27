package ast;

public class UnaryExpression extends Expression {
    public final UnaryOperator operator;
    public Expression operand;

    public UnaryExpression(int line, int column, UnaryOperator operator, Expression operand) {
        super(line, column);
        this.operator = operator;
        this.operand = operand;
    }
}
