package analyzer;

import ast.ArrayType;
import ast.Assignment;
import ast.BinaryExpression;
import ast.Body;
import ast.BooleanLiteral;
import ast.CallStatement;
import ast.Declaration;
import ast.Expression;
import ast.ForLoop;
import ast.IfStatement;
import ast.IndexAccess;
import ast.MemberAccess;
import ast.Name;
import ast.Node;
import ast.Parameter;
import ast.PrimitiveType;
import ast.PrintStatement;
import ast.Program;
import ast.RecordType;
import ast.ReturnStatement;
import ast.RoutineCall;
import ast.RoutineDeclaration;
import ast.Statement;
import ast.Type;
import ast.TypeDeclaration;
import ast.UnaryExpression;
import ast.VariableDeclaration;
import ast.WhileLoop;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Optimizations. Changes the tree in place and must run after the analyzer.
 *
 * The first walk goes in source order and does everything except removing
 * variables: it computes constant expressions, simplifies 'if' and 'while'
 * with a constant condition and cuts the code after 'return'. Code that is
 * thrown away is not visited, so the walk collects exactly the names that
 * stay in the tree. The second walk removes variables that are not among them.
 */
public class Optimizer {
    private final Set<Declaration> used = new HashSet<>();

    public void optimize(Program program) {
        for (Declaration declaration : program.declarations) {
            optimizeDeclaration(declaration);
        }
        removeUnusedVariables(program);
    }

    // Declarations

    private void optimizeDeclaration(Declaration node) {
        if (node instanceof VariableDeclaration) {
            optimizeVariable((VariableDeclaration) node);
        } else if (node instanceof TypeDeclaration) {
            optimizeType(((TypeDeclaration) node).type);
        } else if (node instanceof RoutineDeclaration) {
            optimizeRoutine((RoutineDeclaration) node);
        } else {
            throw unknown(node);
        }
    }

    private void optimizeVariable(VariableDeclaration variable) {
        if (variable.type != null) {
            optimizeType(variable.type);
        }
        if (variable.initializer != null) {
            variable.initializer = fold(variable.initializer);
        }
    }

    private void optimizeRoutine(RoutineDeclaration routine) {
        for (Parameter parameter : routine.parameters) {
            optimizeType(parameter.type);
        }
        if (routine.returnType != null) {
            optimizeType(routine.returnType);
        }
        if (routine.body != null) {
            optimizeBody(routine.body);
        }
        if (routine.expressionBody != null) {
            routine.expressionBody = fold(routine.expressionBody);
        }
    }

    // Types

    private void optimizeType(Type node) {
        if (node instanceof ArrayType) {
            ArrayType array = (ArrayType) node;
            if (array.size != null) {
                array.size = fold(array.size);
            }
            optimizeType(array.elementType);
        } else if (node instanceof RecordType) {
            for (VariableDeclaration field : ((RecordType) node).fields) {
                optimizeVariable(field);
            }
        }
    }

    // Statements

    private void optimizeBody(Body body) {
        List<Node> items = new ArrayList<>();
        for (Node item : body.items) {
            if (item instanceof Declaration) {
                optimizeDeclaration((Declaration) item);
                items.add(item);
            } else {
                optimizeStatement((Statement) item, items);
            }
            if (!items.isEmpty() && Analyzer.alwaysReturns(items.get(items.size() - 1))) {
                break;
            }
        }
        body.items.clear();
        body.items.addAll(items);
    }

    /** Adds to {@code items} what remains of the statement, which may be nothing. */
    private void optimizeStatement(Statement node, List<Node> items) {
        if (node instanceof IfStatement) {
            optimizeIf((IfStatement) node, items);
            return;
        }
        if (node instanceof WhileLoop) {
            optimizeWhile((WhileLoop) node, items);
            return;
        }
        if (node instanceof Assignment) {
            Assignment assignment = (Assignment) node;
            assignment.target = fold(assignment.target);
            assignment.value = fold(assignment.value);
        } else if (node instanceof CallStatement) {
            fold(((CallStatement) node).call);
        } else if (node instanceof ForLoop) {
            ForLoop loop = (ForLoop) node;
            loop.from = fold(loop.from);
            if (loop.to != null) {
                loop.to = fold(loop.to);
            }
            optimizeBody(loop.body);
        } else if (node instanceof PrintStatement) {
            foldAll(((PrintStatement) node).values);
        } else if (node instanceof ReturnStatement) {
            ReturnStatement statement = (ReturnStatement) node;
            if (statement.value != null) {
                statement.value = fold(statement.value);
            }
        } else {
            throw unknown(node);
        }
        items.add(node);
    }

    private void optimizeIf(IfStatement node, List<Node> items) {
        node.condition = fold(node.condition);
        if (!(node.condition instanceof BooleanLiteral)) {
            optimizeBody(node.thenBody);
            if (node.elseBody != null) {
                optimizeBody(node.elseBody);
            }
            items.add(node);
            return;
        }

        Body chosen = ((BooleanLiteral) node.condition).value ? node.thenBody : node.elseBody;
        if (chosen == null) {
            return;
        }
        optimizeBody(chosen);
        if (hasDeclarations(chosen)) {
            // Moved out of its block, a declaration could clash with an outer name.
            Expression always = Constants.toLiteral(true, node.condition.line, node.condition.column);
            items.add(new IfStatement(node.line, node.column, always, chosen, null));
        } else {
            items.addAll(chosen.items);
        }
    }

    private void optimizeWhile(WhileLoop node, List<Node> items) {
        node.condition = fold(node.condition);
        boolean neverRuns = node.condition instanceof BooleanLiteral && !((BooleanLiteral) node.condition).value;
        if (!neverRuns) {
            optimizeBody(node.body);
            items.add(node);
        }
    }

    private static boolean hasDeclarations(Body body) {
        for (Node item : body.items) {
            if (item instanceof Declaration) {
                return true;
            }
        }
        return false;
    }

    // Expressions

    /** Returns the simplified expression, which may be a new node. */
    private Expression fold(Expression node) {
        if (node instanceof Name) {
            used.add(((Name) node).declaration);
            return node;
        }
        if (node instanceof BinaryExpression) {
            BinaryExpression binary = (BinaryExpression) node;
            binary.left = fold(binary.left);
            binary.right = fold(binary.right);
            return foldConstant(node);
        }
        if (node instanceof UnaryExpression) {
            UnaryExpression unary = (UnaryExpression) node;
            unary.operand = fold(unary.operand);
            return foldConstant(node);
        }
        if (node instanceof MemberAccess) {
            MemberAccess access = (MemberAccess) node;
            access.target = fold(access.target);
        } else if (node instanceof IndexAccess) {
            IndexAccess access = (IndexAccess) node;
            access.target = fold(access.target);
            access.index = fold(access.index);
        } else if (node instanceof RoutineCall) {
            foldAll(((RoutineCall) node).arguments);
        }
        return node;
    }

    private void foldAll(List<Expression> nodes) {
        for (int i = 0; i < nodes.size(); i++) {
            nodes.set(i, fold(nodes.get(i)));
        }
    }

    private static Expression foldConstant(Expression node) {
        Object value = Constants.evaluate(node);
        return value == null ? node : Constants.toLiteral(value, node.line, node.column);
    }

    // Removing unused variables

    private void removeUnusedVariables(Program program) {
        program.declarations.removeIf(this::isUnusedVariable);
        for (Declaration declaration : program.declarations) {
            if (declaration instanceof RoutineDeclaration && ((RoutineDeclaration) declaration).body != null) {
                removeUnusedVariables(((RoutineDeclaration) declaration).body);
            }
        }
    }

    private void removeUnusedVariables(Body body) {
        body.items.removeIf(this::isUnusedVariable);
        for (Node item : body.items) {
            if (item instanceof IfStatement) {
                IfStatement statement = (IfStatement) item;
                removeUnusedVariables(statement.thenBody);
                if (statement.elseBody != null) {
                    removeUnusedVariables(statement.elseBody);
                }
            } else if (item instanceof WhileLoop) {
                removeUnusedVariables(((WhileLoop) item).body);
            } else if (item instanceof ForLoop) {
                removeUnusedVariables(((ForLoop) item).body);
            }
        }
    }

    private boolean isUnusedVariable(Node node) {
        if (!(node instanceof VariableDeclaration) || used.contains(node)) {
            return false;
        }
        VariableDeclaration variable = (VariableDeclaration) node;
        if (variable.initializer == null) {
            // Constructing a record (even inside an array) may run field initializers.
            return Analyzer.resolve(variable.type) instanceof PrimitiveType;
        }
        // Constant expressions were folded and their conversions checked by the analyzer.
        return Constants.evaluate(variable.initializer) != null;
    }

    private static IllegalStateException unknown(Node node) {
        return new IllegalStateException("Unknown node: " + node.getClass().getSimpleName());
    }
}
