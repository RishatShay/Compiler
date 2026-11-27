package runtime;

import analyzer.Constants;
import ast.*;
import java.util.*;

public final class Support {
    public record RecordValue(Map<String,Object> fields) {}

    public static Object checked(Object value, String name, String site) {
        if (value == null) throw new ExecutionError(site, "variable '" + name + "' is not initialized yet");
        return value;
    }

    public static Object binary(Object a, Object b, String op, String site) {
        BinaryOperator operator = BinaryOperator.valueOf(op);
        if ((operator == BinaryOperator.DIVIDE || operator == BinaryOperator.MODULO)
                && ((Number)b).doubleValue() == 0)
            throw new ExecutionError(site, "division by zero");
        return Constants.applyBinary(operator, a, b);
    }

    public static Object unary(Object a, String op) {
        return Constants.applyUnary(UnaryOperator.valueOf(op), a);
    }

    public static Object convert(Object value, String kind, String site) {
        switch (kind) {
            case "INTEGER":
                if (value instanceof Double d) return Math.round(d);
                if (value instanceof Boolean b) return b ? 1L : 0L;
                break;
            case "REAL":
                if (value instanceof Long n) return n.doubleValue();
                if (value instanceof Boolean b) return b ? 1.0 : 0.0;
                break;
            case "BOOLEAN":
                if (value instanceof Long n) {
                    if (n != 0 && n != 1)
                        throw new ExecutionError(site, "integer " + n + " cannot be converted to boolean");
                    return n == 1;
                }
        }
        return value;
    }

    public static boolean truth(Object value) { return (Boolean)value; }

    public static Object[] array(long size, String site) {
        if (size > Integer.MAX_VALUE - 8L) throw new ExecutionError(site, "array is too large");
        return new Object[(int)size];
    }

    private static int index(Object[] a, Object value, String site) {
        long i = (Long)value;
        if (i < 1 || i > a.length)
            throw new ExecutionError(site, "array index " + i + " is out of bounds 1.." + a.length);
        return (int)i - 1;
    }

    public static Object get(Object a, Object i, String site) {
        Object[] array = (Object[])a;
        return array[index(array,i,site)];
    }

    public static void set(Object a, Object i, String site, Object v) {
        Object[] array = (Object[])a;
        array[index(array,i,site)] = v;
    }

    public static Object record() { return new RecordValue(new HashMap<>()); }
    public static Object member(Object target, String name) {
        if (target instanceof Object[] a) return (long)a.length;
        return ((RecordValue)target).fields.get(name);
    }
    public static void field(Object target, String name, Object value) {
        ((RecordValue)target).fields.put(name,value);
    }

    public static Iterator<?> range(Object from, Object to, boolean reverse) {
        if (to == null) {
            List<?> values = Arrays.asList((Object[])from);
            ListIterator<?> it = values.listIterator(reverse ? values.size() : 0);
            if (!reverse) return it;
            return new Iterator<Object>() {
                public boolean hasNext() { return it.hasPrevious(); }
                public Object next() { return it.previous(); }
            };
        }
        long low = (Long)from, high = (Long)to;
        return new Iterator<Long>() {
            long current = reverse ? high : low;
            boolean more = low <= high;
            public boolean hasNext() { return more; }
            public Long next() {
                long value = current;
                more = value != (reverse ? low : high);
                current += reverse ? -1 : 1;
                return value;
            }
        };
    }

    public static void count(String[] args, int expected, String site) {
        if (args.length != expected) throw new ExecutionError(site,
                "main expects " + expected + " argument(s), found " + args.length);
    }

    // Only the command-line parser needs the parameter type at run time.
    public static Object argument(String text, String schema, String name, int line, int col) {
        try (Scanner words = new Scanner(schema)) {
            return MainArgument.read(text, new Parameter(line,col,name,type(words)));
        }
    }

    private static Type type(Scanner words) {
        String kind = words.next();
        if (kind.equals("array")) {
            long size = Long.parseLong(words.next());
            return new ArrayType(0,0,size < 0 ? null : new IntegerLiteral(0,0,size),type(words));
        }
        if (kind.equals("record")) {
            int count = Integer.parseInt(words.next());
            List<VariableDeclaration> fields = new ArrayList<>();
            for (int i = 0; i < count; i++)
                fields.add(new VariableDeclaration(0,0,words.next(),type(words),null));
            return new RecordType(0,0,fields);
        }
        return new PrimitiveType(0,0,PrimitiveType.Kind.valueOf(kind));
    }

    public static void print(Object[] values) {
        StringJoiner line = new StringJoiner(" ");
        for (Object value : values) line.add(value.toString());
        System.out.println(line);
    }
}
