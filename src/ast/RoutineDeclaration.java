package ast;

import java.util.List;

/**
 * RoutineDeclaration : routine Identifier ( Parameters ) [ : Type ] [ RoutineBody ]
 * RoutineBody        : is Body end | => Expression
 *
 * {@code returnType} is null for routines that return nothing.
 * At most one of {@code body} and {@code expressionBody} is set;
 * if both are null the declaration is a forward one.
 */
public class RoutineDeclaration extends Declaration {
    public final List<Parameter> parameters;
    public final Type returnType;
    public final Body body;
    public Expression expressionBody;

    public RoutineDeclaration(int line, int column, String name, List<Parameter> parameters,
                              Type returnType, Body body, Expression expressionBody) {
        super(line, column, name);
        this.parameters = parameters;
        this.returnType = returnType;
        this.body = body;
        this.expressionBody = expressionBody;
    }

    public boolean isForward() {
        return body == null && expressionBody == null;
    }
}
