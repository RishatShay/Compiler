package ast;

public class RealLiteral extends Expression {
    public final double value;

    public RealLiteral(int line, int column, double value) {
        super(line, column);
        this.value = value;
    }
}
