package ast;

/** A routine call used as a statement; the returned value (if any) is discarded. */
public class CallStatement extends Statement {
    public final RoutineCall call;

    public CallStatement(int line, int column, RoutineCall call) {
        super(line, column);
        this.call = call;
    }
}
