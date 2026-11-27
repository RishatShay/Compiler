package ast;

import java.util.List;

/** PrintStatement : print Expression { , Expression } */
public class PrintStatement extends Statement {
    public final List<Expression> values;

    public PrintStatement(int line, int column, List<Expression> values) {
        super(line, column);
        this.values = values;
    }
}
