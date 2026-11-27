package jasmin;

import analyzer.Analyzer;
import analyzer.Constants;
import ast.*;
import java.util.*;

/** Emits one JVM method per routine. Language values occupy one reference slot. */
public final class Generator {
    private static final String OBJ = "Ljava/lang/Object;";
    private static final String STR = "Ljava/lang/String;";
    private static final String ARGS = "[" + OBJ;
    private static final String SIGNATURE = "(" + ARGS + ")" + OBJ;
    private final StringBuilder output = new StringBuilder();
    private final StringBuilder code = new StringBuilder();
    private final Set<Declaration> globals = new HashSet<>();
    private final Map<Declaration,Integer> locals = new HashMap<>();
    private int slots, labels, depth, maxDepth;
    private Type returnType;

    public String generate(Program program) {
        output.append(".class public Program\n.super java/lang/Object\n");
        RoutineDeclaration main = null;
        for (Declaration d : program.declarations) {
            if (d instanceof VariableDeclaration) {
                globals.add(d);
                output.append(".field private static g_").append(d.name).append(' ').append(OBJ).append('\n');
            }
            if (d instanceof RoutineDeclaration r && !r.isForward() && r.name.equals("main")) main = r;
        }
        for (Declaration d : program.declarations)
            if (d instanceof RoutineDeclaration r && !r.isForward()) routine(r);
        entry(program, main);
        return output.toString();
    }

    private void emit(String instruction) { code.append("    ").append(instruction).append('\n'); }
    private String label() { return "L" + labels++; }
    private void mark(String label) { code.append(label).append(":\n"); }
    private void number(int n) { emit("ldc " + n); }
    private void string(String s) { emit("ldc \"" + s + "\""); }
    private void site(Node n) { string("[" + n.line + ":" + n.column + "]"); }
    private void support(String name, String args, String result) {
        emit("invokestatic runtime/Support/" + name + "(" + args + ")" + result);
    }
    private void invoke(String name) { emit("invokestatic Program/r_" + name + SIGNATURE); }
    private void load(int slot) { emit("aload " + slot); }
    private int save() {
        int slot = slots++;
        emit("astore " + slot);
        return slot;
    }
    private void enterExpression() { maxDepth = Math.max(maxDepth, ++depth); }
    private void finish(String header) {
        // Each nested expression can retain at most four slots while emitting a child.
        output.append("\n.method ").append(header).append("\n.limit stack ").append(12 + 4 * maxDepth)
              .append("\n.limit locals ").append(slots).append('\n').append(code).append(".end method\n");
        code.setLength(0);
        locals.clear();
        maxDepth = 0;
    }

    private void routine(RoutineDeclaration r) {
        slots = 1;
        returnType = r.returnType;
        for (int i = 0; i < r.parameters.size(); i++) {
            load(0);
            number(i);
            emit("aaload");
            locals.put(r.parameters.get(i), save());
        }
        if (r.expressionBody != null) converted(r.expressionBody, returnType);
        else {
            body(r.body);
            emit("aconst_null");
        }
        emit("areturn");
        finish("private static r_" + r.name + SIGNATURE);
    }

    private void entry(Program p, RoutineDeclaration main) {
        slots = 1;
        emit(".catch runtime/ExecutionError from Start to Done using Failure");
        mark("Start");
        load(0);
        number(main.parameters.size());
        site(main);
        support("count", "[" + STR + "I" + STR, "V");
        objectArray(main.parameters.size());
        int args = save();
        for (int i = 0; i < main.parameters.size(); i++) {
            Parameter param = main.parameters.get(i);
            load(args);
            number(i);
            load(0);
            number(i);
            emit("aaload");
            string(schema(param.type));
            string(param.name);
            number(param.line);
            number(param.column);
            support("argument", STR + STR + STR + "II", OBJ);
            emit("aastore");
        }
        for (Declaration d : p.declarations) if (d instanceof VariableDeclaration v) {
            initializer(v);
            emit("putstatic Program/g_" + v.name + " " + OBJ);
        }
        load(args);
        invoke("main");
        emit("pop");
        mark("Done");
        emit("return");
        mark("Failure");
        emit("invokevirtual java/lang/Throwable/getMessage()" + STR);
        emit("getstatic java/lang/System/out Ljava/io/PrintStream;");
        emit("swap");
        emit("invokevirtual java/io/PrintStream/println(" + STR + ")V");
        emit("iconst_1");
        emit("invokestatic java/lang/System/exit(I)V");
        emit("return");
        finish("public static main([Ljava/lang/String;)V");
    }

    private String schema(Type type) {
        Type t = Analyzer.resolve(type);
        if (t instanceof PrimitiveType p) return p.kind.name();
        if (t instanceof ArrayType a)
            return "array " + (a.size == null ? -1 : Constants.evaluate(a.size)) + " " + schema(a.elementType);
        RecordType r = (RecordType)t;
        StringBuilder s = new StringBuilder("record " + r.fields.size());
        for (VariableDeclaration f : r.fields)
            s.append(' ').append(f.name).append(' ').append(schema(f.type == null ? f.initializer.type : f.type));
        return s.toString();
    }

    private void initializer(VariableDeclaration v) {
        if (v.initializer == null) defaultValue(Analyzer.resolve(v.type));
        else converted(v.initializer, v.type);
    }

    private void defaultValue(Type t) {
        enterExpression();
        if (t instanceof PrimitiveType p) {
            switch (p.kind) {
                case INTEGER -> integer(0);
                case REAL -> real(0);
                case BOOLEAN -> bool(false);
            }
        } else if (t instanceof ArrayType a) {
            emit("ldc2_w " + Constants.evaluate(a.size));
            site(a.size);
            support("array", "J" + STR, ARGS);
            int array = save(), i = slots++;
            emit("iconst_0");
            emit("istore " + i);
            String test = label(), end = label();
            mark(test);
            emit("iload " + i);
            load(array);
            emit("arraylength");
            emit("if_icmpge " + end);
            load(array);
            emit("iload " + i);
            defaultValue(Analyzer.resolve(a.elementType));
            emit("aastore");
            emit("iinc " + i + " 1");
            emit("goto " + test);
            mark(end);
            load(array);
        } else {
            support("record", "", OBJ);
            int record = save();
            for (VariableDeclaration f : ((RecordType)t).fields) {
                initializer(f);
                int value = save();
                locals.put(f,value);
                load(record);
                string(f.name);
                load(value);
                support("field", OBJ + STR + OBJ, "V");
            }
            load(record);
        }
        depth--;
    }

    private void integer(long n) {
        emit("ldc2_w " + n);
        emit("invokestatic java/lang/Long/valueOf(J)Ljava/lang/Long;");
    }
    private void real(double n) {
        // Raw bits also represent infinity, NaN and negative zero in Jasmin.
        emit("ldc2_w " + Double.doubleToRawLongBits(n));
        emit("invokestatic java/lang/Double/longBitsToDouble(J)D");
        emit("invokestatic java/lang/Double/valueOf(D)Ljava/lang/Double;");
    }
    private void bool(boolean b) {
        emit("getstatic java/lang/Boolean/" + (b ? "TRUE" : "FALSE") + " Ljava/lang/Boolean;");
    }
    private void objectArray(int size) { number(size); emit("anewarray java/lang/Object"); }
    private void converted(Expression e, Type target) {
        expression(e);
        if (Analyzer.resolve(target) instanceof PrimitiveType p
                && !(Analyzer.resolve(e.type) instanceof PrimitiveType source && source.kind == p.kind)) {
            string(p.kind.name());
            site(e);
            support("convert", OBJ + STR + STR, OBJ);
        }
    }

    private void global(Name n) {
        emit("getstatic Program/g_" + n.name + " " + OBJ);
        string(n.name);
        site(n);
        support("checked", OBJ + STR + STR, OBJ);
    }
    private void expression(Expression e) {
        enterExpression();
        if (e instanceof IntegerLiteral l) integer(l.value);
        else if (e instanceof RealLiteral l) real(l.value);
        else if (e instanceof BooleanLiteral l) bool(l.value);
        else if (e instanceof Name n) {
            if (n.declaration instanceof RoutineDeclaration) {
                objectArray(0);
                invoke(n.name);
            } else if (globals.contains(n.declaration)) global(n);
            else load(locals.get(n.declaration));
        } else if (e instanceof RoutineCall c) {
            arguments(c.arguments,c.declaration.parameters);
            invoke(c.name);
        } else if (e instanceof UnaryExpression u) {
            expression(u.operand);
            string(u.operator.name());
            support("unary", OBJ + STR, OBJ);
        } else if (e instanceof BinaryExpression b) {
            expression(b.left);
            String end = label();
            if (b.operator == BinaryOperator.AND || b.operator == BinaryOperator.OR) {
                emit("dup");
                support("truth", OBJ, "Z");
                emit((b.operator == BinaryOperator.AND ? "ifeq " : "ifne ") + end);
            }
            expression(b.right);
            string(b.operator.name());
            site(b);
            support("binary", OBJ + OBJ + STR + STR, OBJ);
            mark(end);
        } else if (e instanceof IndexAccess a) {
            expression(a.target);
            expression(a.index);
            site(a.index);
            support("get", OBJ + OBJ + STR, OBJ);
        } else if (e instanceof MemberAccess a) {
            expression(a.target);
            string(a.member);
            support("member", OBJ + STR, OBJ);
        } else throw new IllegalStateException("Unknown expression " + e.getClass());
        depth--;
    }
    private void arguments(List<Expression> values, List<Parameter> params) {
        objectArray(values.size());
        for (int i = 0; i < values.size(); i++) {
            emit("dup");
            number(i);
            if (params == null) expression(values.get(i));
            else converted(values.get(i),params.get(i).type);
            emit("aastore");
        }
    }

    private void body(Body body) {
        for (Node item : body.items) {
            if (item instanceof VariableDeclaration v) {
                initializer(v);
                locals.put(v,save());
            } else if (item instanceof Statement s) statement(s);
        }
    }
    private void statement(Statement s) {
        if (s instanceof Assignment a) {
            converted(a.value,a.target.type);
            assign(a.target);
        } else if (s instanceof ReturnStatement r) {
            if (r.value == null) emit("aconst_null");
            else converted(r.value,returnType);
            emit("areturn");
        } else if (s instanceof CallStatement c) {
            expression(c.call);
            emit("pop");
        } else if (s instanceof PrintStatement p) {
            arguments(p.values,null);
            support("print",ARGS,"V");
        } else if (s instanceof IfStatement b) {
            String otherwise = label(), end = label();
            condition(b.condition,otherwise);
            body(b.thenBody);
            emit("goto " + end);
            mark(otherwise);
            if (b.elseBody != null) body(b.elseBody);
            mark(end);
        } else if (s instanceof WhileLoop w) {
            String test = label(), end = label();
            mark(test);
            condition(w.condition,end);
            body(w.body);
            emit("goto " + test);
            mark(end);
        } else if (s instanceof ForLoop f) {
            expression(f.from);
            if (f.to == null) emit("aconst_null");
            else expression(f.to);
            number(f.reverse ? 1 : 0);
            support("range", OBJ + OBJ + "Z", "Ljava/util/Iterator;");
            int iterator = save();
            String test = label(), end = label();
            mark(test);
            load(iterator);
            emit("invokeinterface java/util/Iterator/hasNext()Z 1");
            emit("ifeq " + end);
            load(iterator);
            emit("invokeinterface java/util/Iterator/next()" + OBJ + " 1");
            locals.put(f.declaration,save());
            body(f.body);
            emit("goto " + test);
            mark(end);
        } else throw new IllegalStateException("Unknown statement " + s.getClass());
    }
    private void condition(Expression e, String whenFalse) {
        expression(e);
        support("truth",OBJ,"Z");
        emit("ifeq " + whenFalse);
    }
    private void assign(Expression target) {
        if (target instanceof Name n) {
            if (globals.contains(n.declaration)) {
                global(n);
                emit("pop");
                emit("putstatic Program/g_" + n.name + " " + OBJ);
            } else emit("astore " + locals.get(n.declaration));
        } else {
            int value = save();
            if (target instanceof MemberAccess a) {
                expression(a.target);
                string(a.member);
                load(value);
                support("field",OBJ + STR + OBJ,"V");
            } else {
                IndexAccess a = (IndexAccess)target;
                expression(a.target);
                expression(a.index);
                site(a.index);
                load(value);
                support("set",OBJ + OBJ + STR + OBJ,"V");
            }
        }
    }
}
