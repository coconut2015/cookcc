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
package org.yuanheng.cookcc.parser;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.text.MessageFormat;
import java.util.Map;
import java.util.TreeSet;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.input.xml.XmlParser;
import org.yuanheng.cookcc.input.yacc.YaccParser;

/**
 * Tests the checks on type declarations: each name must be a token or a rule,
 * and a symbol cannot have two different types.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class TypeDeclarationTest
{
    @TempDir
    File m_dir;

    private File write (String name, String text) throws Exception
    {
        File file = new File (m_dir, name);
        Writer writer = new OutputStreamWriter (new FileOutputStream (file), "UTF-8");
        try
        {
            writer.write (text);
        }
        finally
        {
            writer.close ();
        }
        return file;
    }

    private static TreeSet<String> patterns (Document doc) throws Exception
    {
        Map<Integer, MessageFormat> formats = Parser.getParser (doc, new OptionMap ()).getFormats ();
        TreeSet<String> set = new TreeSet<String> ();
        for (Map.Entry<Integer, MessageFormat> entry : formats.entrySet ())
        {
            set.add (entry.getKey () + "=" + entry.getValue ().toPattern ());
        }
        return set;
    }

    private Document yacc (String text) throws Exception
    {
        return YaccParser.parse (write ("t.y", text));
    }

    private Document xcc (String parser) throws Exception
    {
        return XmlParser.parse (write ("t.xcc", "<?xml version=\"1.0\"?>\n<cookcc>\n<tokens>NUM</tokens>\n" + parser + "\n</cookcc>\n"));
    }

    private void assertError (Document doc, String message)
    {
        ParserException ex = Assertions.assertThrows (ParserException.class, () -> Parser.getParser (doc, new OptionMap ()));
        Assertions.assertTrue (ex.toString ().contains (message), ex.toString ());
    }

    @Test
    public void testSameTypeTwice () throws Exception
    {
        // the same type again does no harm, whichever directive gives it
        Document doc = yacc ("%token <Integer> NUM\n"
                             + "%type <Integer> NUM expr\n"
                             + "%type <Integer> expr expr\n"
                             + "%%\n"
                             + "expr : NUM ;\n");
        Assertions.assertEquals (2, patterns (doc).size ());

        doc = xcc ("<parser>\n"
                   + "<type format=\"((Integer){0})\">NUM expr</type>\n"
                   + "<type format=\"((Integer){0})\">NUM</type>\n"
                   + "<grammar rule=\"expr\"><rhs>NUM</rhs></grammar>\n"
                   + "</parser>");
        Assertions.assertEquals (2, patterns (doc).size ());
    }

    @Test
    public void testValidNames () throws Exception
    {
        // a character, even one not used in a rule, and the error token
        Document doc = yacc ("%token NUM\n"
                             + "%type <Character> '+' '-'\n"
                             + "%type <Object> error\n"
                             + "%%\n"
                             + "expr : NUM '+' NUM | error ;\n");
        TreeSet<String> set = patterns (doc);
        Assertions.assertTrue (set.contains ((int)'+' + "=((Character){0})"), set.toString ());
        Assertions.assertTrue (set.contains ((int)'-' + "=((Character){0})"), set.toString ());
        Assertions.assertTrue (set.toString ().contains ("=((Object){0})"), set.toString ());
    }

    @Test
    public void testNoTypes () throws Exception
    {
        Document doc = yacc ("%token NUM\n%%\nexpr : NUM ;\n");
        Assertions.assertTrue (patterns (doc).isEmpty ());
    }

    @Test
    public void testYaccUnknownName () throws Exception
    {
        // a typo in the rule name; the line is that of the %type
        assertError (yacc ("%token <Integer> NUM\n"
                           + "%token PLUS\n"
                           + "\n"
                           + "%type <Integer> exprr\n"
                           + "%%\n"
                           + "expr : NUM | expr PLUS NUM ;\n"),
                     "line 4: exprr has a type, but it is not a token or a rule");

        // %token <T> declares the token, so only %type can name an unknown one;
        // a %left with a type and a later %type
        assertError (yacc ("%token NUM\n"
                           + "%left <Integer> PLUS\n"
                           + "%type <Integer> expr\n"
                           + "%type <String>\n"
                           + "    value\n"
                           + "%%\n"
                           + "expr : NUM | expr PLUS NUM ;\n"),
                     "line 4: value has a type, but it is not a token or a rule");
    }

    @Test
    public void testYaccConflict () throws Exception
    {
        // %token <T> and then %type with another type
        assertError (yacc ("%token <Integer> NUM\n"
                           + "%token PLUS\n"
                           + "%type <String> NUM\n"
                           + "%%\n"
                           + "expr : NUM | expr PLUS NUM ;\n"),
                     "line 3: conflicting types for NUM: ((Integer){0}) and ((String){0})");

        // two precedence directives with their own types, on the same line as
        // the next directive's lookahead
        assertError (yacc ("%token NUM\n"
                           + "%left <Integer> PLUS\n"
                           + "%right <Long> MINUS %type <Long> expr\n"
                           + "%type <Integer> expr\n"
                           + "%%\n"
                           + "expr : NUM | expr PLUS expr | expr MINUS expr ;\n"),
                     "line 4: conflicting types for expr: ((Long){0}) and ((Integer){0})");
    }

    @Test
    public void testXccErrors () throws Exception
    {
        assertError (xcc ("<parser>\n"
                          + "<type format=\"((Integer){0})\">NUM exprr</type>\n"
                          + "<grammar rule=\"expr\"><rhs>NUM</rhs></grammar>\n"
                          + "</parser>"),
                     "line 5: exprr has a type, but it is not a token or a rule");

        // a token in the grammar's <tokens> and a <type> for it, then another
        assertError (xcc ("<parser>\n"
                          + "<type format=\"((Integer){0})\">NUM</type>\n"
                          + "<type format=\"((Integer){0}).intValue ()\">NUM</type>\n"
                          + "<grammar rule=\"expr\"><rhs>NUM</rhs></grammar>\n"
                          + "</parser>"),
                     "line 6: conflicting types for NUM: ((Integer){0}) and ((Integer){0}).intValue ()");
    }
}
