package ast;

/** Type : PrimitiveType | ArrayType | RecordType | Identifier */
public abstract class Type extends Node {

    protected Type(int line, int column) {
        super(line, column);
    }
}
