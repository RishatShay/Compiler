package compiler;

import analyzer.Analyzer;
import analyzer.Optimizer;
import analyzer.SemanticError;
import jasmin.Generator;
import ast.Program;
import lexer.Lexer;
import lexer.Token;
import parser.Parser;
import parser.SyntaxError;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Usage: java compiler.Main <source-file> [output.j]");
            System.exit(1);
        }

        String source;
        try {
            source = Files.readString(Path.of(args[0]));
        } catch (IOException e) {
            System.err.println("Cannot read file '" + args[0] + "': " + e.getMessage());
            System.exit(1);
            return;
        }

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();
        if (lexer.hasErrors()) {
            System.out.println(lexer.getErrors().size() + " lexical error(s) in '" + args[0] + "':");
            for (String error : lexer.getErrors()) {
                System.out.println("  " + error);
            }
            System.exit(1);
        }

        Program program;
        try {
            program = new Parser(tokens).parseProgram();
        } catch (SyntaxError e) {
            System.out.println(e.getMessage());
            System.exit(1);
            return;
        }

        try {
            new Analyzer().analyze(program);
        } catch (SemanticError e) {
            System.out.println(e.getMessage());
            System.exit(1);
            return;
        }

        new Optimizer().optimize(program);
        try {
            Files.writeString(Path.of(args.length == 2 ? args[1] : "Program.j"), new Generator().generate(program));
        } catch (IOException e) {
            System.err.println("Cannot write Jasmin file: " + e.getMessage());
            System.exit(1);
        }
    }
}
