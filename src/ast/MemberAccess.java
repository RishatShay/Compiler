package ast;

/**
 * ModifiablePrimary part: target . Identifier
 *
 * Used both for record members and for the array attribute "size".
 */
public class MemberAccess extends Expression {
    public Expression target;
    public final String member;

    public MemberAccess(int line, int column, Expression target, String member) {
        super(line, column);
        this.target = target;
        this.member = member;
    }
}
