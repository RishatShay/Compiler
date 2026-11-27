package ast;

/**
 * ReturnStatement : return [ Expression ]
 *
 * {@code value} is null for a return without a value.
 */
public class ReturnStatement extends Statement {
    public Expression value;

    public ReturnStatement(int line, int column, Expression value) {
        super(line, column);
        this.value = value;
    }
}
