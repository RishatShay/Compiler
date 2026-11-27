package ast;

/**
 * ArrayType : array [ [ Expression ] ] Type
 *
 * {@code size} is null for a sizeless array ("array [] T").
 */
public class ArrayType extends Type {
    public Expression size;
    public final Type elementType;

    public ArrayType(int line, int column, Expression size, Type elementType) {
        super(line, column);
        this.size = size;
        this.elementType = elementType;
    }
}
