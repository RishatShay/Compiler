package analyzer;

import ast.ArrayType;
import ast.Assignment;
import ast.BinaryExpression;
import ast.BinaryOperator;
import ast.Body;
import ast.BooleanLiteral;
import ast.CallStatement;
import ast.Declaration;
import ast.Expression;
import ast.ForLoop;
import ast.IfStatement;
import ast.IndexAccess;
import ast.IntegerLiteral;
import ast.MemberAccess;
import ast.Name;
import ast.NamedType;
import ast.Node;
import ast.Parameter;
import ast.PrimitiveType;
import ast.PrintStatement;
import ast.Program;
import ast.RealLiteral;
import ast.RecordType;
import ast.ReturnStatement;
import ast.RoutineCall;
import ast.RoutineDeclaration;
import ast.Statement;
import ast.Type;
import ast.TypeDeclaration;
import ast.UnaryExpression;
import ast.UnaryOperator;
import ast.VariableDeclaration;
import ast.WhileLoop;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Semantic checks. Does not change the structure of the tree.
 *
 * Walks the tree once in source order: since everything is declared before
 * its use, a name can be looked up the moment it is met. There is one method
 * per node category, like in AstPrinter. The check stops at the first error
 * by throwing {@link SemanticError}.
 *
 * The walk also fills the fields left empty by the parser: the type of every
 * expression and the declaration behind every name.
 */
public class Analyzer {
    private Scope scope = new Scope(null);
    private RoutineDeclaration currentRoutine;

    private final Set<VariableDeclaration> loopVariables = new HashSet<>();

    public void analyze(Program program) {
        for (Declaration declaration : program.declarations) {
            checkDeclaration(declaration);
        }
        checkForwardBodies(program);
        checkMain(program);
    }

    /** The type of a variable, aliases resolved. Inferred types come from the initializer. */
    private static Type typeOf(VariableDeclaration variable) {
        return variable.type != null ? resolve(variable.type) : variable.initializer.type;
    }

    /**
     * True if running the node always ends with a return. A loop does not
     * count because its body may run zero times.
     */
    public static boolean alwaysReturns(Node node) {
        if (node instanceof ReturnStatement) {
            return true;
        }
        if (node instanceof Body) {
            for (Node item : ((Body) node).items) {
                if (alwaysReturns(item)) {
                    return true;
                }
            }
        }
        if (node instanceof IfStatement) {
            IfStatement statement = (IfStatement) node;
            return statement.elseBody != null
                    && alwaysReturns(statement.thenBody) && alwaysReturns(statement.elseBody);
        }
        return false;
    }

    // Declarations

    private void checkDeclaration(Declaration node) {
        if (node instanceof VariableDeclaration) {
            checkVariable((VariableDeclaration) node);
        } else if (node instanceof TypeDeclaration) {
            checkTypeDeclaration((TypeDeclaration) node);
        } else if (node instanceof RoutineDeclaration) {
            checkRoutine((RoutineDeclaration) node);
        } else {
            throw unknown(node);
        }
    }

    // The name is declared last, so in "var x is x + 1" the right x is the outer one.
    private void checkVariable(VariableDeclaration variable) {
        checkNotDeclared(variable);
        if (variable.type != null) {
            checkType(variable.type, false);
        }
        if (variable.initializer != null) {
            checkExpression(variable.initializer);
            if (variable.type != null) {
                checkAssignable(resolve(variable.type), variable.initializer);
            }
        }
        scope.declare(variable);
    }

    // The name is declared last, so a type cannot refer to itself.
    private void checkTypeDeclaration(TypeDeclaration node) {
        checkNotDeclared(node);
        checkType(node.type, false);
        scope.declare(node);
    }

    private void checkRoutine(RoutineDeclaration routine) {
        Declaration previous = scope.findInScope(routine.name);
        boolean completesForward = previous instanceof RoutineDeclaration
                && ((RoutineDeclaration) previous).isForward() && !routine.isForward();
        if (!completesForward) {
            checkNotDeclared(routine);
        }

        for (Parameter parameter : routine.parameters) {
            checkType(parameter.type, true);
        }
        if (routine.returnType != null) {
            checkType(routine.returnType, false);
        }
        if (completesForward) {
            checkSameSignature((RoutineDeclaration) previous, routine);
        }
        scope.declare(routine);

        if (routine.isForward()) {
            return;
        }
        currentRoutine = routine;
        openScope();
        for (Parameter parameter : routine.parameters) {
            checkNotDeclared(parameter);
            scope.declare(parameter);
        }
        if (routine.body != null) {
            checkBody(routine.body);
            if (routine.returnType != null && !alwaysReturns(routine.body)) {
                throw error(routine, "routine '" + routine.name + "' does not return a value on every path");
            }
        } else {
            checkExpressionBody(routine);
        }
        closeScope();
    }

    private void checkExpressionBody(RoutineDeclaration routine) {
        if (routine.returnType == null) {
            throw error(routine, "routine '" + routine.name + "' uses '=>' but has no return type");
        }
        checkExpression(routine.expressionBody);
        checkAssignable(resolve(routine.returnType), routine.expressionBody);
    }

    private void checkSameSignature(RoutineDeclaration forward, RoutineDeclaration routine) {
        boolean same = forward.parameters.size() == routine.parameters.size();
        for (int i = 0; same && i < forward.parameters.size(); i++) {
            same = sameType(forward.parameters.get(i).type, routine.parameters.get(i).type);
        }
        if (forward.returnType == null || routine.returnType == null) {
            same = same && forward.returnType == routine.returnType;
        } else {
            same = same && sameType(forward.returnType, routine.returnType);
        }
        if (!same) {
            throw error(routine, "routine '" + routine.name + "' does not match its forward declaration");
        }
    }

    private void checkForwardBodies(Program program) {
        for (Declaration declaration : program.declarations) {
            if (declaration instanceof RoutineDeclaration) {
                RoutineDeclaration last = (RoutineDeclaration) scope.find(declaration.name);
                if (last.isForward()) {
                    throw error(last, "routine '" + last.name + "' has no body");
                }
            }
        }
    }

    private void checkMain(Program program) {
        if (!(scope.find("main") instanceof RoutineDeclaration)) {
            throw error(program, "program has no routine 'main'");
        }
    }

    private void checkNotDeclared(Declaration declaration) {
        if (scope.findInScope(declaration.name) != null) {
            throw error(declaration, "'" + declaration.name + "' is already declared in this scope");
        }
    }

    // Types

    private void checkType(Type node, boolean sizelessAllowed) {
        if (node instanceof NamedType) {
            checkNamedType((NamedType) node);
        } else if (node instanceof ArrayType) {
            ArrayType array = (ArrayType) node;
            if (array.size != null) {
                checkArraySize(array);
            } else if (!sizelessAllowed) {
                throw error(array, "array without a size is allowed only for parameters");
            }
            checkType(array.elementType, false);
        } else if (node instanceof RecordType) {
            openScope();
            for (VariableDeclaration field : ((RecordType) node).fields) {
                checkVariable(field);
            }
            closeScope();
        } else if (!(node instanceof PrimitiveType)) {
            throw unknown(node);
        }
    }

    private void checkNamedType(NamedType node) {
        Declaration declaration = scope.find(node.name);
        if (declaration == null) {
            throw error(node, "'" + node.name + "' is not declared");
        }
        if (!(declaration instanceof TypeDeclaration)) {
            throw error(node, "'" + node.name + "' is not a type");
        }
        node.declaration = (TypeDeclaration) declaration;
    }

    private void checkArraySize(ArrayType array) {
        Type type = checkExpression(array.size);
        if (!isInteger(type)) {
            throw error(array.size, "array size must be integer, found " + describe(type));
        }
        Object size = Constants.evaluate(array.size);
        if (size == null) {
            throw error(array.size, "array size must be a constant expression");
        }
        if ((Long) size <= 0) {
            throw error(array.size, "array size must be positive, found " + size);
        }
    }

    // Follows aliases until the real type. Cycles are impossible, see checkTypeDeclaration.
    public static Type resolve(Type type) {
        while (type instanceof NamedType) {
            type = ((NamedType) type).declaration.type;
        }
        return type;
    }

    // Arrays are compared by size and element type, records by their declaration.
    private static boolean sameType(Type first, Type second) {
        Type left = resolve(first);
        Type right = resolve(second);
        if (left instanceof PrimitiveType && right instanceof PrimitiveType) {
            return ((PrimitiveType) left).kind == ((PrimitiveType) right).kind;
        }
        if (left instanceof ArrayType && right instanceof ArrayType) {
            ArrayType leftArray = (ArrayType) left;
            ArrayType rightArray = (ArrayType) right;
            return sameSize(leftArray, rightArray) && sameType(leftArray.elementType, rightArray.elementType);
        }
        return left == right;
    }

    private static boolean sameSize(ArrayType left, ArrayType right) {
        if (left.size == null || right.size == null) {
            return left.size == right.size;
        }
        return Constants.evaluate(left.size).equals(Constants.evaluate(right.size));
    }

    /** The assignment table of the language. Also used for arguments and return values. */
    private void checkAssignable(Type target, Expression value) {
        Type source = value.type;
        if (target instanceof PrimitiveType && source instanceof PrimitiveType) {
            if (isBoolean(target) && isReal(source)) {
                throw error(value, "cannot use real as boolean");
            }
            if (isBoolean(target) && isInteger(source)) {
                checkBooleanConstant(value);
            }
            return;
        }
        boolean sizeless = target instanceof ArrayType && ((ArrayType) target).size == null
                && source instanceof ArrayType
                && sameType(((ArrayType) target).elementType, ((ArrayType) source).elementType);
        if (!sizeless && !sameType(target, source)) {
            throw error(value, "cannot use " + describe(source) + " as " + describe(target));
        }
    }

    private void checkBooleanConstant(Expression value) {
        Object constant = Constants.evaluate(value);
        if (constant != null && !constant.equals(0L) && !constant.equals(1L)) {
            throw error(value, "integer " + constant + " cannot be converted to boolean");
        }
    }

    private static boolean isInteger(Type type) {
        return type instanceof PrimitiveType && ((PrimitiveType) type).kind == PrimitiveType.Kind.INTEGER;
    }

    private static boolean isReal(Type type) {
        return type instanceof PrimitiveType && ((PrimitiveType) type).kind == PrimitiveType.Kind.REAL;
    }

    private static boolean isBoolean(Type type) {
        return type instanceof PrimitiveType && ((PrimitiveType) type).kind == PrimitiveType.Kind.BOOLEAN;
    }

    private static boolean isNumber(Type type) {
        return isInteger(type) || isReal(type);
    }

    private static String describe(Type type) {
        Type resolved = resolve(type);
        if (resolved instanceof PrimitiveType) {
            return ((PrimitiveType) resolved).kind.name().toLowerCase();
        }
        if (resolved instanceof ArrayType) {
            ArrayType array = (ArrayType) resolved;
            String size = array.size == null ? "" : String.valueOf(Constants.evaluate(array.size));
            return "array [" + size + "] of " + describe(array.elementType);
        }
        return "record from line " + resolved.line;
    }

    // Statements

    private void checkBody(Body body) {
        openScope();
        for (Node item : body.items) {
            if (item instanceof Declaration) {
                checkDeclaration((Declaration) item);
            } else {
                checkStatement((Statement) item);
            }
        }
        closeScope();
    }

    private void checkStatement(Statement node) {
        if (node instanceof Assignment) {
            checkAssignment((Assignment) node);
        } else if (node instanceof CallStatement) {
            checkCall(((CallStatement) node).call);
        } else if (node instanceof WhileLoop) {
            WhileLoop loop = (WhileLoop) node;
            checkCondition(loop.condition);
            checkBody(loop.body);
        } else if (node instanceof ForLoop) {
            checkFor((ForLoop) node);
        } else if (node instanceof IfStatement) {
            IfStatement statement = (IfStatement) node;
            checkCondition(statement.condition);
            checkBody(statement.thenBody);
            if (statement.elseBody != null) {
                checkBody(statement.elseBody);
            }
        } else if (node instanceof PrintStatement) {
            checkPrint((PrintStatement) node);
        } else if (node instanceof ReturnStatement) {
            checkReturn((ReturnStatement) node);
        } else {
            throw unknown(node);
        }
    }

    private void checkAssignment(Assignment node) {
        if (node.target instanceof Name) {
            String name = ((Name) node.target).name;
            if (scope.find(name) instanceof RoutineDeclaration) {
                throw error(node.target, "cannot assign to routine '" + name + "'");
            }
        }
        Type target = checkExpression(node.target);
        checkWritable(node.target);
        checkExpression(node.value);
        checkAssignable(target, node.value);
    }

    private void checkWritable(Expression target) {
        if (target instanceof Name) {
            Name name = (Name) target;
            if (loopVariables.contains(name.declaration)) {
                throw error(target, "loop variable '" + name.name + "' is read-only");
            }
        } else if (target instanceof MemberAccess) {
            if (((MemberAccess) target).target.type instanceof ArrayType) {
                throw error(target, "array size is read-only");
            }
        }
    }

    private void checkCondition(Expression condition) {
        Type type = checkExpression(condition);
        if (!isBoolean(type)) {
            throw error(condition, "condition must be boolean, found " + describe(type));
        }
    }

    private void checkFor(ForLoop node) {
        Type variableType;
        Type from = checkExpression(node.from);
        if (node.to != null) {
            Type to = checkExpression(node.to);
            if (!isInteger(from)) {
                throw error(node.from, "range bounds must be integer, found " + describe(from));
            }
            if (!isInteger(to)) {
                throw error(node.to, "range bounds must be integer, found " + describe(to));
            }
            variableType = PrimitiveType.INTEGER;
        } else {
            if (!(from instanceof ArrayType)) {
                throw error(node.from, "loop without '..' needs an array, found " + describe(from));
            }
            variableType = resolve(((ArrayType) from).elementType);
        }

        node.declaration = new VariableDeclaration(node.line, node.column, node.variable, variableType, null);
        loopVariables.add(node.declaration);
        openScope();
        scope.declare(node.declaration);
        checkBody(node.body);
        closeScope();
    }

    private void checkPrint(PrintStatement node) {
        for (Expression value : node.values) {
            Type type = checkExpression(value);
            if (!(type instanceof PrimitiveType)) {
                throw error(value, "cannot print " + describe(type));
            }
        }
    }

    private void checkReturn(ReturnStatement node) {
        if (currentRoutine.returnType == null) {
            if (node.value != null) {
                throw error(node, "routine '" + currentRoutine.name + "' has no return type, it cannot return a value");
            }
            return;
        }
        if (node.value == null) {
            throw error(node, "routine '" + currentRoutine.name + "' must return a value");
        }
        checkExpression(node.value);
        checkAssignable(resolve(currentRoutine.returnType), node.value);
    }

    // Expressions

    /** Checks the expression, stores its type in the node and returns it. Never returns null. */
    private Type checkExpression(Expression node) {
        node.type = computeType(node);
        return node.type;
    }

    private Type computeType(Expression node) {
        if (node instanceof BinaryExpression) {
            return checkBinary((BinaryExpression) node);
        } else if (node instanceof UnaryExpression) {
            return checkUnary((UnaryExpression) node);
        } else if (node instanceof IntegerLiteral) {
            return PrimitiveType.INTEGER;
        } else if (node instanceof RealLiteral) {
            return PrimitiveType.REAL;
        } else if (node instanceof BooleanLiteral) {
            return PrimitiveType.BOOLEAN;
        } else if (node instanceof Name) {
            return checkName((Name) node);
        } else if (node instanceof MemberAccess) {
            return checkMember((MemberAccess) node);
        } else if (node instanceof IndexAccess) {
            return checkIndex((IndexAccess) node);
        } else if (node instanceof RoutineCall) {
            RoutineCall call = (RoutineCall) node;
            Type type = checkCall(call);
            if (type == null) {
                throw error(call, "routine '" + call.name + "' does not return a value");
            }
            return type;
        }
        throw unknown(node);
    }

    private Type checkBinary(BinaryExpression node) {
        Type left = checkExpression(node.left);
        Type right = checkExpression(node.right);
        boolean valid;
        Type result;
        switch (node.operator) {
            case AND: case OR: case XOR:
                valid = isBoolean(left) && isBoolean(right);
                result = PrimitiveType.BOOLEAN;
                break;
            case LESS: case LESS_EQUAL: case GREATER: case GREATER_EQUAL:
                valid = isNumber(left) && isNumber(right);
                result = PrimitiveType.BOOLEAN;
                break;
            case EQUAL: case NOT_EQUAL:
                valid = (isNumber(left) && isNumber(right)) || (isBoolean(left) && isBoolean(right));
                result = PrimitiveType.BOOLEAN;
                break;
            case MODULO:
                valid = isInteger(left) && isInteger(right);
                result = PrimitiveType.INTEGER;
                break;
            default:
                valid = isNumber(left) && isNumber(right);
                result = isInteger(left) && isInteger(right) ? PrimitiveType.INTEGER : PrimitiveType.REAL;
                break;
        }
        if (!valid) {
            throw error(node, "operator '" + node.operator.getSymbol() + "' cannot be applied to "
                    + describe(left) + " and " + describe(right));
        }
        checkDivisor(node);
        return result;
    }

    private void checkDivisor(BinaryExpression node) {
        if (node.operator != BinaryOperator.DIVIDE && node.operator != BinaryOperator.MODULO) {
            return;
        }
        Object divisor = Constants.evaluate(node.right);
        if (divisor != null && ((Number) divisor).doubleValue() == 0) {
            throw error(node, "division by zero");
        }
    }

    private Type checkUnary(UnaryExpression node) {
        Type operand = checkExpression(node.operand);
        boolean valid = node.operator == UnaryOperator.NOT ? isBoolean(operand) : isNumber(operand);
        if (!valid) {
            throw error(node, "operator '" + node.operator.getSymbol() + "' cannot be applied to " + describe(operand));
        }
        return operand;
    }

    // A bare name may also be a call of a routine without parameters.
    private Type checkName(Name node) {
        Declaration declaration = scope.find(node.name);
        if (declaration == null) {
            throw error(node, "'" + node.name + "' is not declared");
        }
        node.declaration = declaration;
        if (declaration instanceof VariableDeclaration) {
            return typeOf((VariableDeclaration) declaration);
        }
        if (declaration instanceof Parameter) {
            return resolve(((Parameter) declaration).type);
        }
        if (declaration instanceof RoutineDeclaration) {
            RoutineDeclaration routine = (RoutineDeclaration) declaration;
            if (!routine.parameters.isEmpty()) {
                throw error(node, argumentCountMessage(routine, 0));
            }
            if (routine.returnType == null) {
                throw error(node, "routine '" + node.name + "' does not return a value");
            }
            return resolve(routine.returnType);
        }
        throw error(node, "'" + node.name + "' is a type, not a value");
    }

    private Type checkMember(MemberAccess node) {
        Type target = checkExpression(node.target);
        if (target instanceof ArrayType && node.member.equals("size")) {
            return PrimitiveType.INTEGER;
        }
        if (target instanceof RecordType) {
            for (VariableDeclaration field : ((RecordType) target).fields) {
                if (field.name.equals(node.member)) {
                    return typeOf(field);
                }
            }
        }
        throw error(node, describe(target) + " has no member '" + node.member + "'");
    }

    private Type checkIndex(IndexAccess node) {
        Type target = checkExpression(node.target);
        if (!(target instanceof ArrayType)) {
            throw error(node, "cannot index " + describe(target));
        }
        Type index = checkExpression(node.index);
        if (!isInteger(index)) {
            throw error(node.index, "array index must be integer, found " + describe(index));
        }
        ArrayType array = (ArrayType) target;
        checkBounds(array, node.index);
        return resolve(array.elementType);
    }

    // Only a constant index of an array with a known size can be checked here.
    private void checkBounds(ArrayType array, Expression index) {
        Object value = Constants.evaluate(index);
        if (value == null || array.size == null) {
            return;
        }
        long size = (Long) Constants.evaluate(array.size);
        if ((Long) value < 1 || (Long) value > size) {
            throw error(index, "array index " + value + " is out of bounds 1.." + size);
        }
    }

    /** Checks a call and returns the type of its result, null for a routine without one. */
    private Type checkCall(RoutineCall call) {
        Declaration declaration = scope.find(call.name);
        if (declaration == null) {
            throw error(call, "'" + call.name + "' is not declared");
        }
        if (!(declaration instanceof RoutineDeclaration)) {
            throw error(call, "'" + call.name + "' is not a routine");
        }
        RoutineDeclaration routine = (RoutineDeclaration) declaration;
        call.declaration = routine;

        List<Parameter> parameters = routine.parameters;
        if (call.arguments.size() != parameters.size()) {
            throw error(call, argumentCountMessage(routine, call.arguments.size()));
        }
        for (int i = 0; i < parameters.size(); i++) {
            checkExpression(call.arguments.get(i));
            checkAssignable(resolve(parameters.get(i).type), call.arguments.get(i));
        }
        return routine.returnType == null ? null : resolve(routine.returnType);
    }

    private static String argumentCountMessage(RoutineDeclaration routine, int found) {
        return "routine '" + routine.name + "' expects " + routine.parameters.size()
                + " argument(s), found " + found;
    }

    // Helpers

    private void openScope() {
        scope = new Scope(scope);
    }

    private void closeScope() {
        scope = scope.getEnclosing();
    }

    private static SemanticError error(Node node, String message) {
        return new SemanticError(node.line, node.column, message);
    }

    private static IllegalStateException unknown(Node node) {
        return new IllegalStateException("Unknown node: " + node.getClass().getSimpleName());
    }
}
