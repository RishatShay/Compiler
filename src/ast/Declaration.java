package ast;

/**
 * Any named entity: variable, type, routine or routine parameter.
 * Declaration nodes play the role of symbol table entries.
 */
public abstract class Declaration extends Node {
    public final String name;

    protected Declaration(int line, int column, String name) {
        super(line, column);
        this.name = name;
    }
}
