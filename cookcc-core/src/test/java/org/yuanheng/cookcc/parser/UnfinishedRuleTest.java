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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.input.xml.XmlParser;
import org.yuanheng.cookcc.input.yacc.YaccParser;
import org.yuanheng.cookcc.interfaces.WarningHandler;

/**
 * Tests the check for non-terminals that can never be finished: an error for
 * the start symbol, a warning for the others.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class UnfinishedRuleTest
{
    @TempDir
    File m_dir;

    private final List<String> m_warnings = new ArrayList<String> ();

    @BeforeEach
    public void setUp ()
    {
        Main.setWarningHandler (new WarningHandler ()
        {
            @Override
            public void warn (String message, long lineNumber)
            {
                m_warnings.add (lineNumber + ": " + message);
            }
        });
    }

    @AfterEach
    public void tearDown ()
    {
        Main.setWarningHandler (null);
    }

    private Document write (String name, String text) throws Exception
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
        return name.endsWith (".y") ? YaccParser.parse (file) : XmlParser.parse (file);
    }

    /**
     * Builds a yacc grammar, with the rules starting on line 3.
     */
    private Document yacc (String rules) throws Exception
    {
        return write ("t.y", "%token A B\n%%\n" + rules + "\n");
    }

    /**
     * Builds an XML grammar, with the first &lt;grammar&gt; on line 5.
     */
    private Document xcc (String grammars) throws Exception
    {
        return write ("t.xcc", "<?xml version=\"1.0\"?>\n<cookcc>\n<tokens>A B</tokens>\n<parser start=\"start\">\n" + grammars + "\n</parser>\n</cookcc>\n");
    }

    /**
     * The warnings about rules that can never be finished.
     */
    private List<String> build (Document doc) throws Exception
    {
        m_warnings.clear ();
        Parser.getParser (doc, new OptionMap ());
        List<String> list = new ArrayList<String> ();
        for (String warning : m_warnings)
        {
            if (warning.contains ("can never be finished"))
            {
                list.add (warning);
            }
        }
        return list;
    }

    private static void assertError (Document doc, String message)
    {
        ParserException ex = Assertions.assertThrows (ParserException.class, () -> Parser.getParser (doc, new OptionMap ()));
        Assertions.assertEquals (message, ex.toString ());
    }

    @Test
    public void testStartSymbol () throws Exception
    {
        // the base case is missing
        assertError (yacc ("list : list A ;"),
                     "Error on line 3: the start symbol list can never be finished: each of its rules needs list, so the parser cannot accept any input.");

        // through other rules, and the line is that of the start symbol's first rule
        assertError (yacc ("s : t\n  | t B ;\nt : u A ;\nu : t B ;"),
                     "Error on line 3: the start symbol s can never be finished: each of its rules needs t, so the parser cannot accept any input.");

        // through a list of the extended grammar, which needs at least one x
        assertError (xcc ("<grammar rule=\"start\"><rhs>(x B)+</rhs></grammar>\n<grammar rule=\"x\"><rhs>B x</rhs></grammar>"),
                     "Error on line 5: the start symbol start can never be finished: each of its rules needs (x B)+, so the parser cannot accept any input.");
    }

    @Test
    public void testOtherRules () throws Exception
    {
        // the parser accepts A, but nothing longer
        List<String> warnings = build (yacc ("start : A\n      | A x ;\nx : B x\n  | y ;\ny : x B ;"));
        Assertions.assertEquals (Arrays.asList ("5: x can never be finished: each of its rules needs x or y  (line 5)",
                                                "7: y can never be finished: each of its rules needs x  (line 7)"),
                                 warnings);

        // three names
        warnings = build (yacc ("start : A | x ;\nx : y | z | x A ;\ny : x ;\nz : y B ;"));
        Assertions.assertEquals ("4: x can never be finished: each of its rules needs y, z or x  (line 4)", warnings.get (0));
        Assertions.assertEquals (3, warnings.size (), warnings.toString ());
    }

    @Test
    public void testExtendedGrammar () throws Exception
    {
        // the start symbol can be finished without x, and the helper rules of
        // the extended grammar get no warnings of their own
        String x = "\n<grammar rule=\"x\"><rhs>B x</rhs></grammar>";
        String[] starts = { "<rhs>A</rhs><rhs>A x+</rhs>", "<rhs>A x*</rhs>", "<rhs>x?</rhs>",
                            "<rhs>(x | A)+</rhs>", "<rhs>A (B x)?</rhs><rhs>A</rhs>" };
        for (String start : starts)
        {
            List<String> warnings = build (xcc ("<grammar rule=\"start\">" + start + "</grammar>" + x));
            Assertions.assertEquals (Collections.singletonList ("6: x can never be finished: each of its rules needs x  (line 6)"),
                                     warnings, start);
        }
    }

    @Test
    public void testFinished () throws Exception
    {
        String[] grammars = {
            // left and right recursion with a base case
            "list : list A | A ;",
            "list : A list | ;",
            // mutual recursion, finished through the other rule
            "a : b A | A ;\nb : a B ;",
            // the base case is the error token, or an empty rule
            "s : s A | error ;",
            "s : s A | e ;\ne : ;",
            // the base case is the last rule
            "s : t ;\nt : u ;\nu : s A | B ;"
        };
        for (String grammar : grammars)
        {
            Assertions.assertTrue (build (yacc (grammar)).isEmpty (), grammar);
        }
        Assertions.assertTrue (build (xcc ("<grammar rule=\"start\"><rhs>x*</rhs></grammar>\n"
                                           + "<grammar rule=\"x\"><rhs>(A | x B)</rhs></grammar>")).isEmpty ());
    }
}
