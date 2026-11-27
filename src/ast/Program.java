package ast;

import java.util.List;

/** Program : { SimpleDeclaration | RoutineDeclaration } */
public class Program extends Node {
    public final List<Declaration> declarations;

    public Program(int line, int column, List<Declaration> declarations) {
        super(line, column);
        this.declarations = declarations;
    }
}
