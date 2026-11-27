package analyzer;

import ast.BinaryExpression;
import ast.BinaryOperator;
import ast.BooleanLiteral;
import ast.Expression;
import ast.IntegerLiteral;
import ast.PrimitiveType;
import ast.RealLiteral;
import ast.UnaryExpression;
import ast.UnaryOperator;

/**
 * Computes expressions made only of literals and operators.
 * Values are Long, Double or Boolean.
 *
 * Expressions must be type-checked first. Division by a constant zero never
 * reaches this class because the analyzer rejects it.
 */
public final class Constants {

    private Constants() {
    }

    /** Returns the value of the expression, or null if it is not a constant. */
    public static Object evaluate(Expression node) {
        if (node instanceof IntegerLiteral) {
            return ((IntegerLiteral) node).value;
        }
        if (node instanceof RealLiteral) {
            return ((RealLiteral) node).value;
        }
        if (node instanceof BooleanLiteral) {
            return ((BooleanLiteral) node).value;
        }
        if (node instanceof UnaryExpression) {
            UnaryExpression unary = (UnaryExpression) node;
            Object operand = evaluate(unary.operand);
            return operand == null ? null : applyUnary(unary.operator, operand);
        }
        if (node instanceof BinaryExpression) {
            BinaryExpression binary = (BinaryExpression) node;
            Object left = evaluate(binary.left);
            Object right = evaluate(binary.right);
            return left == null || right == null ? null : applyBinary(binary.operator, left, right);
        }
        return null;
    }

    /** Builds the literal node for a value returned by {@link #evaluate}. */
    public static Expression toLiteral(Object value, int line, int column) {
        Expression literal;
        if (value instanceof Long) {
            literal = new IntegerLiteral(line, column, (Long) value);
            literal.type = PrimitiveType.INTEGER;
        } else if (value instanceof Double) {
            literal = new RealLiteral(line, column, (Double) value);
            literal.type = PrimitiveType.REAL;
        } else {
            literal = new BooleanLiteral(line, column, (Boolean) value);
            literal.type = PrimitiveType.BOOLEAN;
        }
        return literal;
    }

    public static Object applyUnary(UnaryOperator operator, Object operand) {
        switch (operator) {
            case NOT:
                return !(Boolean) operand;
            case MINUS:
                if (operand instanceof Long) {
                    return -(Long) operand;
                }
                return -(Double) operand;
            default:
                return operand;
        }
    }

    public static Object applyBinary(BinaryOperator operator, Object left, Object right) {
        if (left instanceof Boolean) {
            return applyBoolean(operator, (Boolean) left, (Boolean) right);
        }
        boolean integers = left instanceof Long && right instanceof Long;
        switch (operator) {
            case LESS:          return compare(left, right) < 0;
            case LESS_EQUAL:    return compare(left, right) <= 0;
            case GREATER:       return compare(left, right) > 0;
            case GREATER_EQUAL: return compare(left, right) >= 0;
            case EQUAL:         return compare(left, right) == 0;
            case NOT_EQUAL:     return compare(left, right) != 0;
            default:
                if (integers) {
                    return applyInteger(operator, (Long) left, (Long) right);
                }
                return applyReal(operator, ((Number) left).doubleValue(), ((Number) right).doubleValue());
        }
    }

    private static int compare(Object left, Object right) {
        if (left instanceof Long && right instanceof Long) {
            return Long.compare((Long) left, (Long) right);
        }
        return Double.compare(((Number) left).doubleValue(), ((Number) right).doubleValue());
    }

    private static Object applyBoolean(BinaryOperator operator, boolean left, boolean right) {
        switch (operator) {
            case AND:       return left && right;
            case OR:        return left || right;
            case XOR:       return left != right;
            case EQUAL:     return left == right;
            case NOT_EQUAL: return left != right;
            default:
                throw new IllegalStateException("Not a boolean operator: " + operator);
        }
    }

    private static Object applyInteger(BinaryOperator operator, long left, long right) {
        switch (operator) {
            case PLUS:     return left + right;
            case MINUS:    return left - right;
            case MULTIPLY: return left * right;
            case DIVIDE:   return left / right;
            case MODULO:   return left % right;
            default:
                throw new IllegalStateException("Not an integer operator: " + operator);
        }
    }

    private static Object applyReal(BinaryOperator operator, double left, double right) {
        switch (operator) {
            case PLUS:     return left + right;
            case MINUS:    return left - right;
            case MULTIPLY: return left * right;
            case DIVIDE:   return left / right;
            default:
                throw new IllegalStateException("Not a real operator: " + operator);
        }
    }
}
