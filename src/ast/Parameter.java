package ast;

/** ParameterDeclaration : Identifier : Type */
public class Parameter extends Declaration {
    public final Type type;

    public Parameter(int line, int column, String name, Type type) {
        super(line, column, name);
        this.type = type;
    }
}
