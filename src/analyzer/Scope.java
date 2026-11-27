package analyzer;

import ast.Declaration;

import java.util.HashMap;
import java.util.Map;

/**
 * One level of the symbol table. Variables, types and routines share the same
 * table because the language applies the same scope rule to all of them.
 */
public class Scope {
    private final Scope enclosing;
    private final Map<String, Declaration> declarations = new HashMap<>();

    public Scope(Scope enclosing) {
        this.enclosing = enclosing;
    }

    public Scope getEnclosing() {
        return enclosing;
    }

    /** Looks only in this scope; used to find duplicates. */
    public Declaration findInScope(String name) {
        return declarations.get(name);
    }

    /** Looks in this scope and then in all enclosing ones. */
    public Declaration find(String name) {
        for (Scope scope = this; scope != null; scope = scope.enclosing) {
            Declaration declaration = scope.declarations.get(name);
            if (declaration != null) {
                return declaration;
            }
        }
        return null;
    }

    public void declare(Declaration declaration) {
        declarations.put(declaration.name, declaration);
    }
}
