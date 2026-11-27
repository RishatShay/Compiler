package ast;

public abstract class Expression extends Node {
    /** Set by the analyzer: the type of the expression, aliases are already resolved. */
    public Type type;


    protected Expression(int line, int column) {
        super(line, column);
    }
}
