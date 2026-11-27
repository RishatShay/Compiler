package ast;

import java.util.List;

/** RecordType : record { VariableDeclaration } end */
public class RecordType extends Type {
    public final List<VariableDeclaration> fields;

    public RecordType(int line, int column, List<VariableDeclaration> fields) {
        super(line, column);
        this.fields = fields;
    }
}
