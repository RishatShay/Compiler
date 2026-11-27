package ast;

/**
 * VariableDeclaration
 *   : var Identifier : Type [ is Expression ]
 *   | var Identifier is Expression
 *
 * {@code type} is null when it has to be inferred from the initializer,
 * {@code initializer} is null when it is not given. At least one of them is set.
 */
public class VariableDeclaration extends Declaration {
    public final Type type;
    public Expression initializer;

    public VariableDeclaration(int line, int column, String name, Type type, Expression initializer) {
        super(line, column, name);
        this.type = type;
        this.initializer = initializer;
    }
}
