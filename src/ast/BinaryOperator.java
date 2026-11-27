package ast;

public enum BinaryOperator {
    AND("and"),
    OR("or"),
    XOR("xor"),

    LESS("<"),
    LESS_EQUAL("<="),
    GREATER(">"),
    GREATER_EQUAL(">="),
    EQUAL("="),
    NOT_EQUAL("/="),

    PLUS("+"),
    MINUS("-"),

    MULTIPLY("*"),
    DIVIDE("/"),
    MODULO("%");

    private final String symbol;

    BinaryOperator(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }
}
