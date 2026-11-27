package ast;

public class BooleanLiteral extends Expression {
    public final boolean value;

    public BooleanLiteral(int line, int column, boolean value) {
        super(line, column);
        this.value = value;
    }
}
