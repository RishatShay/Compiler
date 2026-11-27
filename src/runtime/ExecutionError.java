package runtime;

import ast.Node;

public class ExecutionError extends RuntimeException {
    private static final long serialVersionUID = 1L;

    ExecutionError(Node node, String message) {
        this("[" + node.line + ":" + node.column + "]", message);
    }

    ExecutionError(String site, String message) {
        super("Runtime error at " + site + ": " + message);
    }
}
