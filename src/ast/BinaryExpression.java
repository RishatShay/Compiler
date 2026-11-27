package ast;

public class BinaryExpression extends Expression {
    public final BinaryOperator operator;
    public Expression left;
    public Expression right;

    public BinaryExpression(int line, int column, BinaryOperator operator, Expression left, Expression right) {
        super(line, column);
        this.operator = operator;
        this.left = left;
        this.right = right;
    }
}
