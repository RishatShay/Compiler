package runtime;

import analyzer.Analyzer;
import analyzer.Constants;
import ast.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Reads one command-line argument using the declared type of its parameter. */
final class MainArgument {
    private static final Pattern INTEGER = Pattern.compile("[+-]?[0-9]+");
    private static final Pattern REAL = Pattern.compile("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?");
    private final String text;
    private final Parameter parameter;
    private int pos;

    private MainArgument(String text, Parameter parameter) {
        this.text = text;
        this.parameter = parameter;
    }

    static Object read(String text, Parameter parameter) {
        MainArgument input = new MainArgument(text, parameter);
        Object value = input.value(parameter.type);
        input.skipSpaces();
        if (input.pos != text.length()) throw input.error("unexpected trailing input");
        return value;
    }

    private Object value(Type type) {
        Type resolved = Analyzer.resolve(type);
        if (resolved instanceof ArrayType array) return array(array);
        if (resolved instanceof RecordType record) return record(record);
        return scalar(((PrimitiveType) resolved).kind);
    }

    private Object scalar(PrimitiveType.Kind kind) {
        skipSpaces();
        int start = pos;
        while (pos < text.length()) {
            char c = text.charAt(pos);
            if (c == ',' || c == ']' || c == '}' || Character.isWhitespace(c)) break;
            pos++;
        }
        String token = text.substring(start, pos);
        try {
            switch (kind) {
                case INTEGER:
                    if (INTEGER.matcher(token).matches()) return Long.parseLong(token);
                    break;
                case REAL:
                    if (REAL.matcher(token).matches()) return Double.parseDouble(token);
                    break;
                case BOOLEAN:
                    if (token.equals("true")) return true;
                    if (token.equals("false")) return false;
                    break;
            }
        } catch (NumberFormatException e) {
            throw error("number out of range: " + token);
        }
        throw error("expected " + kind.name().toLowerCase(java.util.Locale.ROOT) + ", found '" + token + "'");
    }

    private Object[] array(ArrayType type) {
        expect('[');
        List<Object> values = new ArrayList<>();
        if (!take(']')) {
            do {
                values.add(value(type.elementType));
            } while (take(','));
            expect(']');
        }
        if (type.size != null) {
            long expected = (long) Constants.evaluate(type.size);
            if (values.size() != expected) {
                throw error("expected " + expected + " array elements, found " + values.size());
            }
        }
        return values.toArray();
    }

    private Support.RecordValue record(RecordType type) {
        expect('{');
        Map<String, VariableDeclaration> missing = new HashMap<>();
        Map<String, Object> fields = new HashMap<>();
        for (VariableDeclaration field : type.fields) missing.put(field.name, field);
        if (!take('}')) {
            do {
                expect('"');
                int end = text.indexOf('"', pos);
                if (end < 0) throw error("unterminated field name");
                String key = text.substring(pos, end);
                pos = end + 1;
                expect(':');
                VariableDeclaration field = missing.remove(key);
                if (field == null) throw error("unknown or repeated field '" + key + "'");
                Type fieldType = field.type == null ? field.initializer.type : field.type;
                fields.put(key, value(fieldType));
            } while (take(','));
            expect('}');
        }
        for (VariableDeclaration field : type.fields) {
            if (missing.containsKey(field.name)) throw error("missing field '" + field.name + "'");
        }
        return new Support.RecordValue(fields);
    }

    private void skipSpaces() {
        while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) pos++;
    }

    private boolean take(char c) {
        skipSpaces();
        if (pos == text.length() || text.charAt(pos) != c) return false;
        pos++;
        return true;
    }

    private void expect(char c) {
        if (!take(c)) throw error("expected '" + c + "'");
    }

    private ExecutionError error(String message) {
        return new ExecutionError(parameter, "argument '" + parameter.name + "': " + message);
    }
}
