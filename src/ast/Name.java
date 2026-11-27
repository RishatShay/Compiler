package ast;

/**
 * A bare identifier inside an expression.
 *
 * Syntactically it may denote a variable, a parameter or a call of a routine
 * without parameters written without parentheses; which one it is can only
 * be decided by the semantic analysis.
 */
public class Name extends Expression {
    public final String name;

    /** Set by the analyzer: the entity this name refers to. */
    public Declaration declaration;

    public Name(int line, int column, String name) {
        super(line, column);
        this.name = name;
    }
}
