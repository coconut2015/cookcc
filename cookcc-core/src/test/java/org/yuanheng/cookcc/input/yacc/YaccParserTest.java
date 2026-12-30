/*
 * Copyright (c) 2026, Heng Yuan
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.yuanheng.cookcc.input.yacc;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.java.JavaCodeGen;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.GrammarDoc;
import org.yuanheng.cookcc.doc.TokensDoc;
import org.yuanheng.cookcc.doc.TypeDoc;
import org.yuanheng.cookcc.exception.FatalErrorException;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.interfaces.CodeGen;
import org.yuanheng.cookcc.parser.Parser;

/**
 * Checks how {@link YaccParser} reads actions and type tags.
 *
 * @author  Heng Yuan
 */
public class YaccParserTest
{
    @TempDir
    public File m_folder;

    private File write (String name, String text) throws IOException
    {
        File file = new File (m_folder, name);
        OutputStream os = new FileOutputStream (file);
        try
        {
            os.write (text.getBytes ("UTF-8"));
        }
        finally
        {
            os.close ();
        }
        return file;
    }

    private static String getAction (Document doc, String lhs)
    {
        for (GrammarDoc grammar : doc.getParser ().getGrammars ())
        {
            if (lhs.equals (grammar.getRule ()))
            {
                return grammar.getRhs ()[0].getAction ();
            }
        }
        Assertions.fail ("no rule for " + lhs);
        return null;
    }

    private static String getTypeFormat (Document doc, String symbol)
    {
        for (TypeDoc type : doc.getParser ().getTypes ())
        {
            for (String s : type.getSymbols ())
            {
                if (symbol.equals (s))
                {
                    return type.getFormat ().toPattern ();
                }
            }
        }
        Assertions.fail ("no type for " + symbol);
        return null;
    }

    /**
     * Braces and comment markers inside string and character literals do
     * not end the action or start a comment.
     */
    @Test
    public void testBracesInLiterals () throws Exception
    {
        String text = "%token NUM\n"
            + "%%\n"
            + "a : NUM { String s = \"}\"; x (s); } ;\n"
            + "b : NUM { char c = '}'; x (c); } ;\n"
            + "c : NUM { String s = \"{\"; } ;\n"
            + "d : NUM { char c = '{'; } ;\n"
            + "e : NUM { String s = \"\\\"}\\\\\"; char c = '\\''; } ;\n"
            + "f : NUM { String s = \"/* } */ // }\"; } ;\n"
            + "g : NUM { if (a) { y (\"}}\"); } /* } */ // }\n"
            + "    } ;\n"
            + "%%\n";
        Document doc = YaccParser.parse (write ("literals.y", text));
        Assertions.assertEquals (" String s = \"}\"; x (s); ", getAction (doc, "a"));
        Assertions.assertEquals (" char c = '}'; x (c); ", getAction (doc, "b"));
        Assertions.assertEquals (" String s = \"{\"; ", getAction (doc, "c"));
        Assertions.assertEquals (" char c = '{'; ", getAction (doc, "d"));
        Assertions.assertEquals (" String s = \"\\\"}\\\\\"; char c = '\\''; ", getAction (doc, "e"));
        Assertions.assertEquals (" String s = \"/* } */ // }\"; ", getAction (doc, "f"));
        Assertions.assertEquals (" if (a) { y (\"}}\"); } /* } */ // }\n    ", getAction (doc, "g"));
    }

    /**
     * Braces, quotes and comment markers in a text block do not count either, and
     * its lines count for the messages after it.
     */
    @Test
    public void testTextBlocks () throws Exception
    {
        String[] blocks = { "\"\"\"\n { \" /* '\n // \"\"} \"\"\"", "\"\"\" \t\r\n\\\"\"\"{\\\\\"\"\"", "\"\"\"\n}\"\\\"\"\\\n\"\"\"", "\"\"\"\n\"\"\"" };
        for (String block : blocks)
        {
            String action = " s = " + block + " + \"}\"; if (a) { x (" + block + "); } ";
            Document doc = YaccParser.parse (write ("block.y", "%token NUM\n%%\na : NUM {" + action + "} ;\nb : NUM ;\n%%\n"));
            Assertions.assertEquals (action, getAction (doc, "a"));
            int lines = 4 + action.length () - action.replace ("\n", "").length ();
            Assertions.assertEquals (lines, doc.getParser ().getGrammar ("b").getRhs ()[0].getLineNumber (), block);
        }
    }

    /**
     * Three quotes with text after them are not a text block, and one that is not
     * closed is copied one character at a time.
     */
    @Test
    public void testNoTextBlocks () throws Exception
    {
        for (String action : new String[] { "\"\"\"a\n{ } ", "\"\"\"\n{ } ", "\"\"\"\n{ } \\\"\"\"", "\"\"\n\"{ }\"" })
        {
            Document doc = YaccParser.parse (write ("noblock.y", "%token NUM\n%%\na : NUM {" + action + "} ;\n%%\n"));
            Assertions.assertEquals (action, getAction (doc, "a"));
        }
        for (String action : new String[] { "\"\"\"a\n { ", "\"\"\"\n { ", "'\n { '" })
        {
            File file = write ("noblock.y", "%token NUM\n%%\na : NUM {" + action + "} ;\n%%\n");
            Assertions.assertThrows (FatalErrorException.class, () -> YaccParser.parse (file), action);
        }
    }

    /**
     * A quote that is not closed on its line is copied one character at a
     * time, as before, so the braces after it still count.
     */
    @Test
    public void testUnclosedQuote () throws Exception
    {
        String text = "%token NUM\n"
            + "%%\n"
            + "a : NUM { x (\"); y ('); } ;\n"
            + "%%\n";
        Document doc = YaccParser.parse (write ("unclosed.y", text));
        Assertions.assertEquals (" x (\"); y ('); ", getAction (doc, "a"));
    }

    /**
     * A type tag may hold nested angle brackets.
     */
    @Test
    public void testGenericTypes () throws Exception
    {
        String text = "%token <Integer> NUM\n"
            + "%type <java.util.List<String>> list\n"
            + "%type <java.util.Map<String, java.util.List<Integer>>> map\n"
            + "%%\n"
            + "map : list { $$ = null; } ;\n"
            + "list : NUM { $$ = new java.util.ArrayList<String> (); } ;\n"
            + "%%\n";
        Document doc = YaccParser.parse (write ("generic.y", text));
        Assertions.assertEquals ("((Integer){0})", getTypeFormat (doc, "NUM"));
        Assertions.assertEquals ("((java.util.List<String>){0})", getTypeFormat (doc, "list"));
        Assertions.assertEquals ("((java.util.Map<String, java.util.List<Integer>>){0})", getTypeFormat (doc, "map"));
    }

    /**
     * A type tag that is not closed is an error.
     */
    @Test
    public void testUnclosedType () throws Exception
    {
        String text = "%token NUM\n"
            + "%type <java.util.List<String> list\n"
            + "%%\n"
            + "list : NUM ;\n";
        File file = write ("unclosedtype.y", text);
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> YaccParser.parse (file));
        Assertions.assertEquals ("[5]: unclosed type.", ex.getMessage ());
    }

    /**
     * A character that the yacc reader does not know is an error, since the
     * grammar would otherwise be read wrong.
     */
    @Test
    public void testInvalidCharacter () throws Exception
    {
        String text = "%token NUM\n"
            + "%%\n"
            + "a : NUM # ;\n";
        File file = write ("invalid.y", text);
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> YaccParser.parse (file));
        Assertions.assertEquals ("[3]: invalid character: #", ex.getMessage ());

        // the whole character, also when it is two chars
        checkError ("[2]: invalid character: \ud83d\ude00", "%token A\n\ud83d\ude00\n%%\na : A ;\n");
        checkError ("[3]: invalid character: \ud83d\ude00", "%token A\n%%\na : A \ud83d\ude00 ;\n");
        checkError ("[3]: invalid character: \u03b1", "%token A\n%%\na : A \u03b1 ;\n");
    }

    /**
     * A string after a token in its declaration is its readable name, as in bison.
     */
    @Test
    public void testTokenNames () throws Exception
    {
        String text = "%token INTEGER \"number\" VARIABLE\n"
            + "%left <String> LE /* comment */ \"'<='\" '\"' \"a \\\"quote\\\" \u00e9\"\n"
            + "%%\n"
            + "a : INTEGER ;\n";
        Document doc = YaccParser.parse (write ("names.y", text));
        TokensDoc tokens = doc.getTokens ()[0];
        Assertions.assertArrayEquals (new String[]{ "INTEGER", "VARIABLE" }, tokens.getTokens ());
        Assertions.assertEquals ("number", tokens.getName ("INTEGER"));
        Assertions.assertNull (tokens.getName ("VARIABLE"));
        tokens = doc.getTokens ()[1];
        Assertions.assertArrayEquals (new String[]{ "LE", "'\"'" }, tokens.getTokens ());
        Assertions.assertEquals ("'<='", tokens.getName ("LE"));
        Assertions.assertEquals ("a \"quote\" \u00e9", tokens.getName ("'\"'"));
        Assertions.assertEquals ("((String){0})", getTypeFormat (doc, "LE"));
    }

    private void checkError (String message, String text) throws Exception
    {
        File file = write ("error.y", text);
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> YaccParser.parse (file), text);
        Assertions.assertEquals (message, ex.getMessage ());
    }

    @Test
    public void testTokenNameErrors () throws Exception
    {
        checkError ("[2]: no token before token name \"a\".", "%token A\n%left \"a\" B\n%%\na : A ;\n");
        checkError ("[2]: token A has two names.", "%token A \"a\"\n\"b\"\n%%\na : A ;\n");
        checkError ("[1]: the name of a token is empty.", "%token A \"\"\n%%\na : A ;\n");
        checkError ("[1]: unknown escape sequence \\n in token name \"\\n\", use \\\\ for a backslash.",
                    "%token A \"\\n\"\n%%\na : A ;\n");
        checkError ("[1]: missing \" at the end of token name \"a", "%token A \"a\n%%\na : A ;\n");
        checkError ("[2]: token name \"a\" is only allowed in %token, %left, %right and %nonassoc.",
                    "%token A\n%ignore A \"a\"\n%%\na : A ;\n");
    }

    /**
     * Each directive can be indented, or follow something else on its line.
     */
    @Test
    public void testDirectivePlaces () throws Exception
    {
        String[] spaces = { "", "  ", "\t", "/* comment */ ", "%{ code %} " };
        for (String space : spaces)
        {
            String text = space + "%token A\n" + space + "%left B\n" + space + "%right C\n" + space + "%nonassoc D WS\n"
                + space + "%type <String> b\n" + space + "%start b\n" + space + "%ignore WS\n" + space + "%capture WS\n"
                + "%%\na : A ;\nb : a B C D ;\n";
            Document doc = YaccParser.parse (write ("places.y", text));
            Assertions.assertEquals ("b", doc.getParser ().getStart (), text);
            Assertions.assertEquals ("((String){0})", getTypeFormat (doc, "b"), text);
            Assertions.assertEquals (4, doc.getTokens ().length, text);
            Assertions.assertEquals (10, doc.getParser ().getGrammar ("a").getRhs ()[0].getLineNumber (), text);
        }
        Document doc = YaccParser.parse (write ("line.y", "%token A %left B %start b %type <String> b\n%%\na : A ;\nb : a B ;\n"));
        Assertions.assertEquals ("b", doc.getParser ().getStart ());
        Assertions.assertEquals (2, doc.getTokens ().length);
    }

    /**
     * An unknown directive does not change the line numbers after it.
     */
    @Test
    public void testDirectiveErrors () throws Exception
    {
        checkError ("[4]: invalid character: #", "%nosuch\n  %startx\n%token A\n#\n%%\na : A ;\n");
        checkError ("[2]: unknown directive: %nosuch", "%token A\n%left B %nosuch\n%%\na : A ;\n");
        checkError ("[1]: unknown directive: %startx", "%token A %startx\n%%\na : A ;\n");
        checkError ("[1]: invalid character: %", "%token A % B\n%%\na : A ;\n");
        checkError ("[3]: unknown directive: %start", "%token A\n%%\na : %start A ;\n");
        checkError ("[3]: invalid character: %", "%token A\n%%\na : % A ;\n");
        checkError ("[4]: unknown directive: %precB", "%left A B\n%%\na : A\n %precB ;\n");
        checkError ("[3]: unknown directive: %prec_", "%left A\n%%\na : A %prec_ A ;\n");
        checkError ("[2]: grammar section not found.", "%token A\n%nosuch B");
        checkError ("[1]: unknown directive: %token-table", "%token A %token-table\n%%\na : A ;\n");
        checkError ("[1]: invalid character: -", "%token - A\n%%\na : A ;\n");
        checkError ("[4]: unclosed { in the arguments of an unknown directive.", "%token A\n%code { {}\n%%\n");
        checkError ("[3]: unclosed block comment", "%token A\n%nosuch /* %%\n");

        String[][] errors = {
            { "%token A\n%ignore A\n%ignore A\n\n\n%%\na : A ;\n", "Error on line 3: multiple %ignore lines." },
            { "%token A\n%capture A\n%capture A\n\n\n%%\na : A ;\n", "Error on line 3: multiple %capture lines." },
            { "%token A\n%capture A\n\n\n%%\na : A ;\n", "Error on line 2: %capture needs an %ignore list." } };
        for (String[] c : errors)
        {
            File file = write ("lines.y", c[0]);
            ParserException ex = Assertions.assertThrows (ParserException.class, () -> YaccParser.parse (file), c[0]);
            Assertions.assertEquals (c[1], ex.toString ());
        }
    }

    /**
     * The arguments of an unknown directive are not tokens of the directive
     * before it.
     */
    @Test
    public void testUnknownDirectiveArguments () throws Exception
    {
        String[] unknown =
        {
            "%bogus B", "%expect 3", "%expect-rr 3", "%token-table", "%bogus", "%define api.prefix {yy}",
            "  %bogus B 'c' <x> \"%left B\" 5% $", "%code {\n  int a = b;\n}", "%bogus B // %left C",
            "%bogus B /* %left C\n%% */ D", "%bogus\n B", "%bogus B \"open", "%bogus B\n%other C", "%bogus B\r",
            "%code { a%b; {\n%left C\n}%% '}' \"}\" /* } */ // }\n %left }", "%bogus } B", "%bogus 'open",
            "%bogus '\\'%left'"
        };
        for (String text : unknown)
        {
            Document doc = YaccParser.parse (write ("unknown.y", "%token A\n" + text + "\n%%\na : A ;\n"));
            Assertions.assertEquals (1, doc.getTokens ().length, text);
            Assertions.assertArrayEquals (new String[]{ "A" }, doc.getTokens ()[0].getTokens (), text);
            int lines = text.split ("\n").length;
            Assertions.assertEquals (3 + lines, doc.getParser ().getGrammar ("a").getRhs ()[0].getLineNumber (), text);
        }
        for (String end : new String[] { " ", "\n", "\n  ", " '\"' ", " \"'\" ", " {'\"'}", " {}" })
        {
            Document doc = YaccParser.parse (write ("next.y", "%token A\n%bogus B" + end + "%left C\n%%\na : A C ;\n"));
            Assertions.assertEquals (2, doc.getTokens ().length);
            Assertions.assertArrayEquals (new String[]{ "A" }, doc.getTokens ()[0].getTokens ());
            Assertions.assertArrayEquals (new String[]{ "C" }, doc.getTokens ()[1].getTokens ());
            doc = YaccParser.parse (write ("code.y", "%token A\n%bogus B" + end + "%{ x %}\n%%\na : A ;\n"));
            Assertions.assertEquals (" x ", doc.getCode ().get ("fileheader"));
        }
    }

    /**
     * The precedence of a rule can be written without a space before it.
     */
    @Test
    public void testPrec () throws Exception
    {
        for (String prec : new String[] { "%prec B", " %prec B", "\t%prec\nB", "%prec'b'" })
        {
            Document doc = YaccParser.parse (write ("prec.y", "%left A B 'b'\n%%\na : A" + prec + " ;\n"));
            String expected = prec.endsWith ("'") ? "'b'" : "B";
            Assertions.assertEquals (expected, doc.getParser ().getGrammar ("a").getRhs ()[0].getPrecedence (), prec);
        }
    }

    /**
     * The Java parser generated from a grammar with generic types and braces
     * in string literals compiles.
     */
    @Test
    public void testGeneratedCodeCompiles () throws Exception
    {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler ();
        Assumptions.assumeTrue (compiler != null, "No system JavaCompiler available");

        String text = "%token <String> WORD\n"
            + "%type <java.util.List<String>> list\n"
            + "%%\n"
            + "list : list WORD { $1.add (\"}\" + $2 + '{'); $$ = $1; }\n"
            + "     | WORD { java.util.List<String> l = new java.util.ArrayList<String> (); l.add ($1); $$ = l; }\n"
            + "     ;\n"
            + "%%\n";
        Document doc = YaccParser.parse (write ("words.y", text));

        CodeGen codeGen = new JavaCodeGen ();
        OptionMap optionMap = codeGen.getOptions ();
        optionMap.addOption ("-d", m_folder.getPath ());
        optionMap.addOption ("-class", "WordParser");
        codeGen.generateOutput (doc);

        File source = new File (m_folder, "WordParser.java");
        Assertions.assertTrue (source.isFile (), "Not generated: " + source);
        ByteArrayOutputStream messages = new ByteArrayOutputStream ();
        int status = compiler.run (null, messages, messages,
                                   "-nowarn", "-encoding", "UTF-8", "-d", m_folder.getPath (), source.getPath ());
        Assertions.assertEquals (0, status, "Generated code did not compile:\n" + messages.toString ("UTF-8"));
    }

    private File writeBytes (String name, byte[] bytes) throws IOException
    {
        File file = new File (m_folder, name);
        OutputStream os = new FileOutputStream (file);
        try
        {
            os.write (bytes);
        }
        finally
        {
            os.close ();
        }
        return file;
    }

    /**
     * A UTF-8 byte order mark at the start of the file, which some Windows
     * editors add, is skipped.
     */
    @Test
    public void testByteOrderMark () throws Exception
    {
        String text = "\uFEFF%token NUM\n"
            + "%%\n"
            + "a : NUM { x (\"caf\u00e9\"); } ;\n"
            + "%%\n";
        Document doc = YaccParser.parse (write ("bom.y", text));
        Assertions.assertEquals (" x (\"caf\u00e9\"); ", getAction (doc, "a"));
    }

    /**
     * A file that is not valid UTF-8, such as one saved in Windows-1252, is
     * reported with the line of the first bad byte, instead of being read
     * with replacement characters.
     */
    @Test
    public void testNotUTF8 () throws Exception
    {
        String text = "%token NUM\n"
            + "%%\n"
            + "a : NUM { x (\"caf\u00e9\"); } ;\n"
            + "%%\n";
        File file = writeBytes ("cp1252.y", text.getBytes ("windows-1252"));
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> YaccParser.parse (file));
        Assertions.assertEquals (file.getPath () + ":3: the file is not valid UTF-8.  Save it as UTF-8.", ex.getMessage ());
    }

    @Test
    public void testMissingFile ()
    {
        File file = new File (m_folder, "missing.y");
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> YaccParser.parse (file));
        Assertions.assertEquals (file.getPath () + " (No such file or directory)", ex.getMessage ());
    }

    /**
     * Character tokens can be written as escapes in every directive that
     * lists tokens.
     */
    /**
     * Form feeds and vertical tabs between the words are spaces, as in yacc.
     */
    @Test
    public void testFormFeed () throws Exception
    {
        String text = "\f%token\fA\u000bB\f\n\f\n\f%left C\n"
            + "\f%bogus\fx\fy\n\f%start s\n%%\f\n"
            + "s\f:\fA\u000bB\f|\fA\f%prec\fC\f;\f\n\f\n"
            + "t : A { a ();\fb (); } ;\n%%\n";
        Document doc = YaccParser.parse (write ("feed.y", text));
        Assertions.assertArrayEquals (new String[]{ "A", "B" }, doc.getTokens ()[0].getTokens ());
        Assertions.assertArrayEquals (new String[]{ "C" }, doc.getTokens ()[1].getTokens ());
        Assertions.assertEquals ("s", doc.getParser ().getStart ());
        GrammarDoc grammar = doc.getParser ().getGrammars ()[0];
        Assertions.assertEquals (2, grammar.getRhs ().length);
        Assertions.assertEquals ("C", grammar.getRhs ()[1].getPrecedence ());
        // an action keeps them, and they do not count as lines
        Assertions.assertEquals (" a ();\fb (); ", getAction (doc, "t"));
        Assertions.assertEquals (9, doc.getParser ().getGrammars ()[1].getRhs ()[0].getLineNumber ());
    }

    /**
     * Other characters that are not visible are still errors.
     */
    @Test
    public void testInvalidCharacters () throws Exception
    {
        for (String ch : new String[]{ "\u0001", "\b", "\u001b", "\u00a0" })
        {
            for (String text : new String[]{ "%token A" + ch + "\n%%\ns : A ;\n", "%token A\n%%\ns : A" + ch + " ;\n" })
            {
                File file = write ("invalid.y", text);
                FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> YaccParser.parse (file));
                Assertions.assertTrue (ex.getMessage ().contains ("invalid character"), ex.getMessage ());
            }
        }
        // a form feed is not a part of a name or of a directive
        File file = write ("name.y", "%token AB\n%%\ns : A\fB ;\n");
        Assertions.assertEquals ("A B", YaccParser.parse (file).getParser ().getGrammars ()[0].getRhs ()[0].getTerms ().trim ());
        File directive = write ("directive.y", "%token A\n%%\ns : A %pr\fec A ;\n");
        Assertions.assertThrows (FatalErrorException.class, () -> YaccParser.parse (directive));
    }

    @Test
    public void testEscapedCharacters () throws Exception
    {
        String text = "%token A '\\n' B\n"
            + "%left '\\\\' '\\''\n"
            + "%left <Integer> '\\x41'\n"
            + "%type <String> '\\n' s\n"
            + "%ignore '\\t' '\\40'\n"
            + "%capture '\\t'\n"
            + "%%\n"
            + "s : A '\\n' B | s '\\\\' s | s '\\'' s | s 'A' s ;\n"
            + "%%\n";
        Document doc = YaccParser.parse (write ("escapes.y", text));
        TokensDoc[] tokens = doc.getTokens ();
        Assertions.assertEquals (3, tokens.length);
        Assertions.assertArrayEquals (new String[]{ "A", "'\\n'", "B" }, tokens[0].getTokens ());
        Assertions.assertArrayEquals (new String[]{ "'\\\\'", "'\\''" }, tokens[1].getTokens ());
        Assertions.assertEquals ("left", tokens[1].getType ());
        Assertions.assertArrayEquals (new String[]{ "'\\x41'" }, tokens[2].getTokens ());
        Assertions.assertEquals ("((Integer){0})", getTypeFormat (doc, "'\\x41'"));
        Assertions.assertEquals ("((String){0})", getTypeFormat (doc, "'\\n'"));
        Assertions.assertEquals ("((String){0})", getTypeFormat (doc, "s"));

        Parser parser = Parser.getParser (doc, new OptionMap ());
        Assertions.assertArrayEquals (new int[]{ '\t', ' ' }, parser.getIgnoreList ());
        Assertions.assertArrayEquals (new int[]{ '\t' }, parser.getCaptureList ());
        // the precedence of the escaped characters leaves no conflict
        Assertions.assertEquals (0, parser.getShiftConflict ());
    }
}
