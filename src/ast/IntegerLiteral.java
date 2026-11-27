package ast;

public class IntegerLiteral extends Expression {
    public final long value;

    public IntegerLiteral(int line, int column, long value) {
        super(line, column);
        this.value = value;
    }
}
