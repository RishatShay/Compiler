package ast;

/**
 * Statement
 *   : Assignment | RoutineCall | WhileLoop | ForLoop
 *   | IfStatement | PrintStatement | ReturnStatement
 */
public abstract class Statement extends Node {

    protected Statement(int line, int column) {
        super(line, column);
    }
}
