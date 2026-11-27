package ast;

import java.util.List;

/**
 * Prints the program tree as indented text, one node per line:
 *
 *   [label: ]NodeKind details [line:column]
 *
 * Children are printed one level deeper; the label tells the role of a child.
 */
public class AstPrinter {
    private final StringBuilder out = new StringBuilder();
    private int depth = 0;
    private String label = "";

    public static String print(Node node) {
        AstPrinter printer = new AstPrinter();
        printer.printNode(node);
        return printer.out.toString();
    }

    private void printNode(Node node) {
        if (node instanceof Program) {
            printProgram((Program) node);
        } else if (node instanceof Body) {
            printBody((Body) node);
        } else if (node instanceof Declaration) {
            printDeclaration((Declaration) node);
        } else if (node instanceof Type) {
            printType((Type) node);
        } else if (node instanceof Statement) {
            printStatement((Statement) node);
        } else if (node instanceof Expression) {
            printExpression((Expression) node);
        } else {
            throw unknown(node);
        }
    }

    // Program and declarations

    private void printProgram(Program node) {
        line(node, "Program");
        children("", node.declarations);
    }

    private void printBody(Body node) {
        line(node, "Body");
        children("", node.items);
    }

    private void printDeclaration(Declaration node) {
        if (node instanceof VariableDeclaration) {
            VariableDeclaration variable = (VariableDeclaration) node;
            line(node, "VariableDeclaration " + variable.name);
            if (variable.type != null) {
                child("type", variable.type);
            }
            if (variable.initializer != null) {
                child("init", variable.initializer);
            }
        } else if (node instanceof TypeDeclaration) {
            TypeDeclaration type = (TypeDeclaration) node;
            line(node, "TypeDeclaration " + type.name);
            child("type", type.type);
        } else if (node instanceof RoutineDeclaration) {
            RoutineDeclaration routine = (RoutineDeclaration) node;
            line(node, "RoutineDeclaration " + routine.name + (routine.isForward() ? " (forward)" : ""));
            children("param", routine.parameters);
            if (routine.returnType != null) {
                child("returns", routine.returnType);
            }
            if (routine.body != null) {
                child("body", routine.body);
            }
            if (routine.expressionBody != null) {
                child("=>", routine.expressionBody);
            }
        } else if (node instanceof Parameter) {
            Parameter parameter = (Parameter) node;
            line(node, "Parameter " + parameter.name);
            child("type", parameter.type);
        } else {
            throw unknown(node);
        }
    }

    // Types

    private void printType(Type node) {
        if (node instanceof PrimitiveType) {
            line(node, "PrimitiveType " + ((PrimitiveType) node).kind.name().toLowerCase());
        } else if (node instanceof ArrayType) {
            ArrayType array = (ArrayType) node;
            line(node, "ArrayType" + (array.size == null ? " (sizeless)" : ""));
            if (array.size != null) {
                child("size", array.size);
            }
            child("element", array.elementType);
        } else if (node instanceof RecordType) {
            line(node, "RecordType");
            children("field", ((RecordType) node).fields);
        } else if (node instanceof NamedType) {
            line(node, "NamedType " + ((NamedType) node).name);
        } else {
            throw unknown(node);
        }
    }

    // Statements

    private void printStatement(Statement node) {
        if (node instanceof Assignment) {
            Assignment assignment = (Assignment) node;
            line(node, "Assignment");
            child("target", assignment.target);
            child("value", assignment.value);
        } else if (node instanceof CallStatement) {
            line(node, "CallStatement");
            child("", ((CallStatement) node).call);
        } else if (node instanceof WhileLoop) {
            WhileLoop loop = (WhileLoop) node;
            line(node, "WhileLoop");
            child("condition", loop.condition);
            child("body", loop.body);
        } else if (node instanceof ForLoop) {
            ForLoop loop = (ForLoop) node;
            line(node, "ForLoop " + loop.variable + (loop.reverse ? " reverse" : ""));
            if (loop.to == null) {
                child("in", loop.from);
            } else {
                child("from", loop.from);
                child("to", loop.to);
            }
            child("body", loop.body);
        } else if (node instanceof IfStatement) {
            IfStatement statement = (IfStatement) node;
            line(node, "IfStatement");
            child("condition", statement.condition);
            child("then", statement.thenBody);
            if (statement.elseBody != null) {
                child("else", statement.elseBody);
            }
        } else if (node instanceof PrintStatement) {
            line(node, "PrintStatement");
            children("", ((PrintStatement) node).values);
        } else if (node instanceof ReturnStatement) {
            ReturnStatement statement = (ReturnStatement) node;
            line(node, "ReturnStatement");
            if (statement.value != null) {
                child("value", statement.value);
            }
        } else {
            throw unknown(node);
        }
    }

    // Expressions

    private void printExpression(Expression node) {
        if (node instanceof BinaryExpression) {
            BinaryExpression binary = (BinaryExpression) node;
            line(node, "BinaryExpression " + binary.operator.getSymbol());
            child("", binary.left);
            child("", binary.right);
        } else if (node instanceof UnaryExpression) {
            UnaryExpression unary = (UnaryExpression) node;
            line(node, "UnaryExpression " + unary.operator.getSymbol());
            child("", unary.operand);
        } else if (node instanceof IntegerLiteral) {
            line(node, "IntegerLiteral " + ((IntegerLiteral) node).value);
        } else if (node instanceof RealLiteral) {
            line(node, "RealLiteral " + ((RealLiteral) node).value);
        } else if (node instanceof BooleanLiteral) {
            line(node, "BooleanLiteral " + ((BooleanLiteral) node).value);
        } else if (node instanceof Name) {
            line(node, "Name " + ((Name) node).name);
        } else if (node instanceof MemberAccess) {
            MemberAccess access = (MemberAccess) node;
            line(node, "MemberAccess " + access.member);
            child("target", access.target);
        } else if (node instanceof IndexAccess) {
            IndexAccess access = (IndexAccess) node;
            line(node, "IndexAccess");
            child("target", access.target);
            child("index", access.index);
        } else if (node instanceof RoutineCall) {
            RoutineCall call = (RoutineCall) node;
            line(node, "RoutineCall " + call.name);
            children("arg", call.arguments);
        } else {
            throw unknown(node);
        }
    }

    // Helpers

    private void line(Node node, String text) {
        out.append("  ".repeat(depth))
           .append(label)
           .append(text)
           .append(String.format(" [%d:%d]", node.line, node.column))
           .append('\n');
        label = "";
    }

    private void child(String role, Node node) {
        depth++;
        label = role.isEmpty() ? "" : role + ": ";
        printNode(node);
        depth--;
    }

    private void children(String role, List<? extends Node> nodes) {
        for (Node node : nodes) {
            child(role, node);
        }
    }

    private static IllegalStateException unknown(Node node) {
        return new IllegalStateException("Unknown node: " + node.getClass().getSimpleName());
    }
}
