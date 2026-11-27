package ast;

import java.util.List;

/**
 * RoutineCall : Identifier [ ( Expression { , Expression } ) ]
 *
 * {@code arguments} is empty for "f()" and for a call statement "f" without parentheses.
 */
public class RoutineCall extends Expression {
    public final String name;
    public final List<Expression> arguments;

    /** Set by the analyzer: the routine being called. */
    public RoutineDeclaration declaration;

    public RoutineCall(int line, int column, String name, List<Expression> arguments) {
        super(line, column);
        this.name = name;
        this.arguments = arguments;
    }
}
