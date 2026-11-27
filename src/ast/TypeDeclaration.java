package ast;

/** TypeDeclaration : type Identifier is Type */
public class TypeDeclaration extends Declaration {
    public final Type type;

    public TypeDeclaration(int line, int column, String name, Type type) {
        super(line, column, name);
        this.type = type;
    }
}
