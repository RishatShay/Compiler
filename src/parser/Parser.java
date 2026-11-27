package parser;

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
import lexer.Token;
import lexer.TokenType;

import java.util.ArrayList;
import java.util.List;

/**
 * Hand-written recursive descent parser for the "Project I" language.
 *
 * Takes the complete token list produced by the lexer and builds the program
 * tree. There is one parse method per grammar rule; each method starts at the
 * first token of its construct and stops right after its last token.
 *
 * Design notes:
 *   - operator priorities (from lowest to highest):
 *       and or xor  <  relations  <  + -  <  * / %  <  unary + - not;
 *     binary operators are left-associative, relations cannot be chained;
 *   - ';' terminates every declaration and statement that does not end with
 *     the keyword 'end'; extra ';' are allowed and ignored;
 *   - the parser stops at the first error by throwing {@link SyntaxError}.
 */
public class Parser {
    private final List<Token> tokens;
    private int pos = 0;

    /** @param tokens token list that ends with an EOF token (as returned by Lexer.tokenize()) */
    public Parser(List<Token> tokens) {
        if (tokens.isEmpty() || tokens.get(tokens.size() - 1).getType() != TokenType.EOF) {
            throw new IllegalArgumentException("Token list must end with an EOF token");
        }
        this.tokens = tokens;
    }

    // Program : { SimpleDeclaration | RoutineDeclaration }
    public Program parseProgram() {
        Token start = peek();
        List<Declaration> declarations = new ArrayList<>();
        while (!check(TokenType.EOF)) {
            if (match(TokenType.SEMICOLON)) {
                continue;
            }
            if (check(TokenType.ROUTINE)) {
                declarations.add(parseRoutineDeclaration());
            } else if (check(TokenType.VAR) || check(TokenType.TYPE)) {
                declarations.add(parseSimpleDeclaration());
            } else {
                throw error("declaration");
            }
            expectTerminator();
        }
        return new Program(start.getLine(), start.getColumn(), declarations);
    }

    // Declarations

    // SimpleDeclaration : VariableDeclaration | TypeDeclaration
    private Declaration parseSimpleDeclaration() {
        if (check(TokenType.VAR)) {
            return parseVariableDeclaration();
        }
        return parseTypeDeclaration();
    }

    // VariableDeclaration : var Identifier : Type [ is Expression ] | var Identifier is Expression
    private VariableDeclaration parseVariableDeclaration() {
        Token start = expect(TokenType.VAR);
        Token name = expect(TokenType.IDENTIFIER);
        Type type = null;
        Expression initializer = null;
        if (match(TokenType.COLON)) {
            type = parseType();
            if (match(TokenType.IS)) {
                initializer = parseExpression();
            }
        } else if (match(TokenType.IS)) {
            initializer = parseExpression();
        } else {
            throw error("':' or 'is'");
        }
        return new VariableDeclaration(start.getLine(), start.getColumn(), name.getLexeme(), type, initializer);
    }

    // TypeDeclaration : type Identifier is Type
    private TypeDeclaration parseTypeDeclaration() {
        Token start = expect(TokenType.TYPE);
        Token name = expect(TokenType.IDENTIFIER);
        expect(TokenType.IS);
        Type type = parseType();
        return new TypeDeclaration(start.getLine(), start.getColumn(), name.getLexeme(), type);
    }

    // RoutineDeclaration : routine Identifier ( Parameters ) [ : Type ] [ is Body end | => Expression ]
    private RoutineDeclaration parseRoutineDeclaration() {
        Token start = expect(TokenType.ROUTINE);
        Token name = expect(TokenType.IDENTIFIER);

        expect(TokenType.LPAREN);
        List<Parameter> parameters = new ArrayList<>();
        if (!check(TokenType.RPAREN)) {
            parameters.add(parseParameter());
            while (match(TokenType.COMMA)) {
                parameters.add(parseParameter());
            }
        }
        expect(TokenType.RPAREN);

        Type returnType = null;
        if (match(TokenType.COLON)) {
            returnType = parseType();
        }

        Body body = null;
        Expression expressionBody = null;
        if (match(TokenType.IS)) {
            body = parseBody();
            expect(TokenType.END);
        } else if (match(TokenType.ARROW)) {
            expressionBody = parseExpression();
        }
        return new RoutineDeclaration(start.getLine(), start.getColumn(), name.getLexeme(),
                parameters, returnType, body, expressionBody);
    }

    // ParameterDeclaration : Identifier : Type
    private Parameter parseParameter() {
        Token name = expect(TokenType.IDENTIFIER);
        expect(TokenType.COLON);
        Type type = parseType();
        return new Parameter(name.getLine(), name.getColumn(), name.getLexeme(), type);
    }

    // Body : { SimpleDeclaration | Statement }, finished by 'end' or 'else'
    private Body parseBody() {
        Token start = peek();
        List<Node> items = new ArrayList<>();
        while (!check(TokenType.END) && !check(TokenType.ELSE) && !check(TokenType.EOF)) {
            if (match(TokenType.SEMICOLON)) {
                continue;
            }
            if (check(TokenType.VAR) || check(TokenType.TYPE)) {
                items.add(parseSimpleDeclaration());
            } else if (check(TokenType.ROUTINE)) {
                throw new SyntaxError(peek().getLine(), peek().getColumn(),
                        "nested routine declarations are not allowed");
            } else {
                items.add(parseStatement());
            }
            expectTerminator();
        }
        return new Body(start.getLine(), start.getColumn(), items);
    }

    // Types

    // Type : integer | real | boolean | ArrayType | RecordType | Identifier
    private Type parseType() {
        Token start = peek();
        switch (start.getType()) {
            case INTEGER:
                advance();
                return new PrimitiveType(start.getLine(), start.getColumn(), PrimitiveType.Kind.INTEGER);
            case REAL:
                advance();
                return new PrimitiveType(start.getLine(), start.getColumn(), PrimitiveType.Kind.REAL);
            case BOOLEAN:
                advance();
                return new PrimitiveType(start.getLine(), start.getColumn(), PrimitiveType.Kind.BOOLEAN);
            case ARRAY:
                return parseArrayType();
            case RECORD:
                return parseRecordType();
            case IDENTIFIER:
                advance();
                return new NamedType(start.getLine(), start.getColumn(), start.getLexeme());
            default:
                throw error("type");
        }
    }

    // ArrayType : array [ [ Expression ] ] Type
    private ArrayType parseArrayType() {
        Token start = expect(TokenType.ARRAY);
        expect(TokenType.LBRACKET);
        Expression size = null;
        if (!check(TokenType.RBRACKET)) {
            size = parseExpression();
        }
        expect(TokenType.RBRACKET);
        Type elementType = parseType();
        return new ArrayType(start.getLine(), start.getColumn(), size, elementType);
    }

    // RecordType : record { VariableDeclaration } end
    private RecordType parseRecordType() {
        Token start = expect(TokenType.RECORD);
        List<VariableDeclaration> fields = new ArrayList<>();
        while (!check(TokenType.END)) {
            if (match(TokenType.SEMICOLON)) {
                continue;
            }
            if (!check(TokenType.VAR)) {
                throw error("'var' or 'end'");
            }
            fields.add(parseVariableDeclaration());
            expectTerminator();
        }
        expect(TokenType.END);
        return new RecordType(start.getLine(), start.getColumn(), fields);
    }

    // Statements

    private Statement parseStatement() {
        switch (peek().getType()) {
            case IDENTIFIER: return parseAssignmentOrCall();
            case WHILE:      return parseWhileLoop();
            case FOR:        return parseForLoop();
            case IF:         return parseIfStatement();
            case PRINT:      return parsePrintStatement();
            case RETURN:     return parseReturnStatement();
            default:         throw error("declaration or statement");
        }
    }

    // Assignment : ModifiablePrimary := Expression
    // RoutineCall : Identifier [ ( Expression { , Expression } ) ]
    private Statement parseAssignmentOrCall() {
        Token name = expect(TokenType.IDENTIFIER);
        if (check(TokenType.LPAREN)) {
            RoutineCall call = parseCallArguments(name);
            return new CallStatement(name.getLine(), name.getColumn(), call);
        }

        Expression target = parseModifiablePrimaryRest(name);
        if (match(TokenType.ASSIGN)) {
            Expression value = parseExpression();
            return new Assignment(name.getLine(), name.getColumn(), target, value);
        }
        if (target instanceof Name && check(TokenType.SEMICOLON)) {
            RoutineCall call = new RoutineCall(name.getLine(), name.getColumn(), name.getLexeme(), new ArrayList<>());
            return new CallStatement(name.getLine(), name.getColumn(), call);
        }
        if (target instanceof Name) {
            throw error("':=', '(' or ';'");
        }
        throw error("':='");
    }

    // WhileLoop : while Expression loop Body end
    private WhileLoop parseWhileLoop() {
        Token start = expect(TokenType.WHILE);
        Expression condition = parseExpression();
        expect(TokenType.LOOP);
        Body body = parseBody();
        expect(TokenType.END);
        return new WhileLoop(start.getLine(), start.getColumn(), condition, body);
    }

    // ForLoop : for Identifier in Expression [ .. Expression ] [ reverse ] loop Body end
    private ForLoop parseForLoop() {
        Token start = expect(TokenType.FOR);
        Token variable = expect(TokenType.IDENTIFIER);
        expect(TokenType.IN);
        Expression from = parseExpression();
        Expression to = null;
        if (match(TokenType.RANGE)) {
            to = parseExpression();
        }
        boolean reverse = match(TokenType.REVERSE);
        expect(TokenType.LOOP);
        Body body = parseBody();
        expect(TokenType.END);
        return new ForLoop(start.getLine(), start.getColumn(), variable.getLexeme(), from, to, reverse, body);
    }

    // IfStatement : if Expression then Body [ else Body ] end
    private IfStatement parseIfStatement() {
        Token start = expect(TokenType.IF);
        Expression condition = parseExpression();
        expect(TokenType.THEN);
        Body thenBody = parseBody();
        Body elseBody = null;
        if (match(TokenType.ELSE)) {
            elseBody = parseBody();
        }
        expect(TokenType.END);
        return new IfStatement(start.getLine(), start.getColumn(), condition, thenBody, elseBody);
    }

    // PrintStatement : print Expression { , Expression }
    private PrintStatement parsePrintStatement() {
        Token start = expect(TokenType.PRINT);
        List<Expression> values = new ArrayList<>();
        values.add(parseExpression());
        while (match(TokenType.COMMA)) {
            values.add(parseExpression());
        }
        return new PrintStatement(start.getLine(), start.getColumn(), values);
    }

    // ReturnStatement : return [ Expression ]
    private ReturnStatement parseReturnStatement() {
        Token start = expect(TokenType.RETURN);
        Expression value = null;
        if (!check(TokenType.SEMICOLON) && !check(TokenType.END) && !check(TokenType.ELSE)) {
            value = parseExpression();
        }
        return new ReturnStatement(start.getLine(), start.getColumn(), value);
    }

    // Expressions

    // Expression : Relation { ( and | or | xor ) Relation }
    private Expression parseExpression() {
        Expression left = parseRelation();
        while (check(TokenType.AND) || check(TokenType.OR) || check(TokenType.XOR)) {
            Token operator = advance();
            Expression right = parseRelation();
            left = new BinaryExpression(operator.getLine(), operator.getColumn(),
                    binaryOperator(operator), left, right);
        }
        return left;
    }

    // Relation : Simple [ ( < | <= | > | >= | = | /= ) Simple ]
    private Expression parseRelation() {
        Expression left = parseSimple();
        if (!isRelational(peek())) {
            return left;
        }
        Token operator = advance();
        Expression right = parseSimple();
        if (isRelational(peek())) {
            throw new SyntaxError(peek().getLine(), peek().getColumn(),
                    "chained comparisons are not allowed, use 'and' to combine them");
        }
        return new BinaryExpression(operator.getLine(), operator.getColumn(),
                binaryOperator(operator), left, right);
    }

    // Simple : Factor { ( + | - ) Factor }
    private Expression parseSimple() {
        Expression left = parseFactor();
        while (check(TokenType.PLUS) || check(TokenType.MINUS)) {
            Token operator = advance();
            Expression right = parseFactor();
            left = new BinaryExpression(operator.getLine(), operator.getColumn(),
                    binaryOperator(operator), left, right);
        }
        return left;
    }

    // Factor : Summand { ( * | / | % ) Summand }
    private Expression parseFactor() {
        Expression left = parseSummand();
        while (check(TokenType.STAR) || check(TokenType.SLASH) || check(TokenType.PERCENT)) {
            Token operator = advance();
            Expression right = parseSummand();
            left = new BinaryExpression(operator.getLine(), operator.getColumn(),
                    binaryOperator(operator), left, right);
        }
        return left;
    }

    // Summand : [ Sign | not ] Primary | ( Expression )
    private Expression parseSummand() {
        if (match(TokenType.LPAREN)) {
            Expression inner = parseExpression();
            expect(TokenType.RPAREN);
            return inner;
        }
        if (isUnary(peek())) {
            Token operator = advance();
            if (check(TokenType.LPAREN)) {
                throw new SyntaxError(peek().getLine(), peek().getColumn(),
                        "'" + operator.getLexeme() + "' cannot be applied to a parenthesized expression");
            }
            Expression operand = parsePrimary();
            return new UnaryExpression(operator.getLine(), operator.getColumn(),
                    unaryOperator(operator), operand);
        }
        return parsePrimary();
    }

    // Primary
    //   : [ Sign | not ] IntegerLiteral | [ Sign ] RealLiteral | true | false
    //   | ModifiablePrimary | RoutineCall
    private Expression parsePrimary() {
        Token start = peek();
        switch (start.getType()) {
            case INTEGER_LITERAL:
                advance();
                return new IntegerLiteral(start.getLine(), start.getColumn(), start.getIntValue());
            case REAL_LITERAL:
                advance();
                return new RealLiteral(start.getLine(), start.getColumn(), start.getRealValue());
            case TRUE:
                advance();
                return new BooleanLiteral(start.getLine(), start.getColumn(), true);
            case FALSE:
                advance();
                return new BooleanLiteral(start.getLine(), start.getColumn(), false);
            case PLUS:
            case MINUS:
                advance();
                if (!check(TokenType.INTEGER_LITERAL) && !check(TokenType.REAL_LITERAL)) {
                    throw error("integer or real literal after '" + start.getLexeme() + "'");
                }
                return new UnaryExpression(start.getLine(), start.getColumn(),
                        unaryOperator(start), parsePrimary());
            case NOT:
                advance();
                if (!check(TokenType.INTEGER_LITERAL)) {
                    throw error("integer literal after 'not'");
                }
                return new UnaryExpression(start.getLine(), start.getColumn(),
                        UnaryOperator.NOT, parsePrimary());
            case IDENTIFIER:
                advance();
                if (check(TokenType.LPAREN)) {
                    return parseCallArguments(start);
                }
                return parseModifiablePrimaryRest(start);
            default:
                throw error("expression");
        }
    }

    // ModifiablePrimary : Identifier { . Identifier | [ Expression ] }
    // The identifier itself has already been consumed.
    private Expression parseModifiablePrimaryRest(Token name) {
        Expression result = new Name(name.getLine(), name.getColumn(), name.getLexeme());
        while (true) {
            if (match(TokenType.DOT)) {
                Token member = expect(TokenType.IDENTIFIER);
                result = new MemberAccess(member.getLine(), member.getColumn(), result, member.getLexeme());
            } else if (check(TokenType.LBRACKET)) {
                Token bracket = advance();
                Expression index = parseExpression();
                expect(TokenType.RBRACKET);
                result = new IndexAccess(bracket.getLine(), bracket.getColumn(), result, index);
            } else {
                return result;
            }
        }
    }

    // ( [ Expression { , Expression } ] ) after the routine name, which has already been consumed.
    private RoutineCall parseCallArguments(Token name) {
        expect(TokenType.LPAREN);
        List<Expression> arguments = new ArrayList<>();
        if (!check(TokenType.RPAREN)) {
            arguments.add(parseExpression());
            while (match(TokenType.COMMA)) {
                arguments.add(parseExpression());
            }
        }
        expect(TokenType.RPAREN);
        return new RoutineCall(name.getLine(), name.getColumn(), name.getLexeme(), arguments);
    }

    // Operators

    private static boolean isRelational(Token token) {
        switch (token.getType()) {
            case LESS: case LESS_EQUAL: case GREATER: case GREATER_EQUAL: case EQUAL: case NOT_EQUAL:
                return true;
            default:
                return false;
        }
    }

    private static boolean isUnary(Token token) {
        TokenType type = token.getType();
        return type == TokenType.PLUS || type == TokenType.MINUS || type == TokenType.NOT;
    }

    private static BinaryOperator binaryOperator(Token token) {
        switch (token.getType()) {
            case AND:           return BinaryOperator.AND;
            case OR:            return BinaryOperator.OR;
            case XOR:           return BinaryOperator.XOR;
            case LESS:          return BinaryOperator.LESS;
            case LESS_EQUAL:    return BinaryOperator.LESS_EQUAL;
            case GREATER:       return BinaryOperator.GREATER;
            case GREATER_EQUAL: return BinaryOperator.GREATER_EQUAL;
            case EQUAL:         return BinaryOperator.EQUAL;
            case NOT_EQUAL:     return BinaryOperator.NOT_EQUAL;
            case PLUS:          return BinaryOperator.PLUS;
            case MINUS:         return BinaryOperator.MINUS;
            case STAR:          return BinaryOperator.MULTIPLY;
            case SLASH:         return BinaryOperator.DIVIDE;
            case PERCENT:       return BinaryOperator.MODULO;
            default:
                throw new IllegalStateException("Not a binary operator: " + token.getType());
        }
    }

    private static UnaryOperator unaryOperator(Token token) {
        switch (token.getType()) {
            case PLUS:  return UnaryOperator.PLUS;
            case MINUS: return UnaryOperator.MINUS;
            case NOT:   return UnaryOperator.NOT;
            default:
                throw new IllegalStateException("Not a unary operator: " + token.getType());
        }
    }

    // Token stream helpers

    private Token peek() {
        return tokens.get(pos);
    }

    private Token previous() {
        return tokens.get(pos - 1);
    }

    /** Returns the current token and moves forward (never past EOF). */
    private Token advance() {
        Token token = tokens.get(pos);
        if (token.getType() != TokenType.EOF) {
            pos++;
        }
        return token;
    }

    private boolean check(TokenType type) {
        return peek().getType() == type;
    }

    /** Consumes the current token only if it has the given type. */
    private boolean match(TokenType type) {
        if (!check(type)) {
            return false;
        }
        advance();
        return true;
    }

    /** Consumes the current token if it has the given type, otherwise reports an error. */
    private Token expect(TokenType type) {
        if (!check(type)) {
            throw error(describe(type));
        }
        return advance();
    }

    /** A declaration or statement that does not end with 'end' must be followed by ';'. */
    private void expectTerminator() {
        if (previous().getType() != TokenType.END) {
            expect(TokenType.SEMICOLON);
        }
    }

    private SyntaxError error(String expected) {
        Token token = peek();
        return new SyntaxError(token.getLine(), token.getColumn(),
                "expected " + expected + ", found " + describe(token));
    }

    private static String describe(Token token) {
        if (token.getType() == TokenType.EOF) {
            return "end of input";
        }
        return "'" + token.getLexeme() + "'";
    }

    private static String describe(TokenType type) {
        switch (type) {
            case IDENTIFIER:      return "identifier";
            case INTEGER_LITERAL: return "integer literal";
            case REAL_LITERAL:    return "real literal";
            case ASSIGN:          return "':='";
            case COLON:           return "':'";
            case SEMICOLON:       return "';'";
            case COMMA:           return "','";
            case DOT:             return "'.'";
            case RANGE:           return "'..'";
            case ARROW:           return "'=>'";
            case LPAREN:          return "'('";
            case RPAREN:          return "')'";
            case LBRACKET:        return "'['";
            case RBRACKET:        return "']'";
            case EOF:             return "end of input";
            default:              return "'" + type.name().toLowerCase() + "'";
        }
    }
}
