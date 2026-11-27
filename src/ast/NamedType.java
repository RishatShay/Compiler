package ast;

/** A type referred to by the name introduced in a type declaration. */
public class NamedType extends Type {
    public final String name;

    /** Set by the analyzer: the type declaration this name refers to. */
    public TypeDeclaration declaration;

    public NamedType(int line, int column, String name) {
        super(line, column);
        this.name = name;
    }
}
