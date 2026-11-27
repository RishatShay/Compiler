package ast;

/** PrimitiveType : integer | real | boolean */
public class PrimitiveType extends Type {

    public enum Kind {
        INTEGER, REAL, BOOLEAN
    }

    // Shared instances for the types of expressions; they have no place in the source.
    public static final PrimitiveType INTEGER = new PrimitiveType(0, 0, Kind.INTEGER);
    public static final PrimitiveType REAL = new PrimitiveType(0, 0, Kind.REAL);
    public static final PrimitiveType BOOLEAN = new PrimitiveType(0, 0, Kind.BOOLEAN);

    public final Kind kind;

    public PrimitiveType(int line, int column, Kind kind) {
        super(line, column);
        this.kind = kind;
    }
}
