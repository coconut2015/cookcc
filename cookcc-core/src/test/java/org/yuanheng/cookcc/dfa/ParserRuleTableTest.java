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
package org.yuanheng.cookcc.dfa;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.GrammarDoc;
import org.yuanheng.cookcc.doc.RhsDoc;
import org.yuanheng.cookcc.input.xml.XmlParser;

/**
 * Tests that the tables with the size and the left-hand side of each rule use
 * the same rule numbers as the actions.
 *
 * @author  Heng Yuan
 */
public class ParserRuleTableTest
{
    @TempDir
    public File m_folder;

    private static String grammar (String name, String... rules)
    {
        StringBuilder buffer = new StringBuilder ();
        buffer.append ("<grammar rule=\"").append (name).append ("\">\n");
        for (String rule : rules)
        {
            buffer.append ("<rhs>").append (rule).append ("</rhs>\n<action></action>\n");
        }
        return buffer.append ("</grammar>\n").toString ();
    }

    /**
     * Builds the parser for a grammar and checks the numbers of its rules.
     *
     * @param   grammars
     *          the &lt;grammar&gt; elements.
     */
    private void check (String grammars) throws Exception
    {
        File file = new File (m_folder, "grammar.xcc");
        Writer writer = new OutputStreamWriter (new FileOutputStream (file), "UTF-8");
        writer.write ("<?xml version=\"1.0\"?>\n<cookcc>\n<tokens>A B C</tokens>\n<parser start=\"s\">\n" +
                      grammar ("s", "s x", "") + grammars + "</parser>\n</cookcc>\n");
        writer.close ();

        Document doc = XmlParser.parse (file);
        Assertions.assertNotNull (doc);
        ParserDFAInfo info = ParserDFAInfo.getParserDFAInfo (doc, new OptionMap ());

        int count = 1;  // the start rule
        Map<Integer, String> names = new HashMap<Integer, String> ();
        for (GrammarDoc grammar : info.getCases ())
        {
            for (RhsDoc rhs : grammar.getRhs ())
            {
                String terms = rhs.getTranslatedTerms () == null ? rhs.getTerms () : rhs.getTranslatedTerms ();
                terms = terms.trim ();
                String message = grammar.getRule () + " : " + terms;
                int size = terms.length () == 0 ? 0 : terms.split (" +").length;
                Assertions.assertEquals (size, info.getRules ()[rhs.getCaseValue ()], message);

                // each left-hand side has its own number
                Integer lhs = Integer.valueOf (info.getLhs ()[rhs.getCaseValue ()]);
                String name = names.put (lhs, grammar.getRule ());
                Assertions.assertTrue (name == null || name.equals (grammar.getRule ()), message);
                ++count;
            }
        }
        Assertions.assertEquals (count + 1, info.getRules ().length);
    }

    @Test
    public void testPlainRules () throws Exception
    {
        check (grammar ("x", "A B C", "B"));
    }

    @Test
    public void testRulesAfterOperators () throws Exception
    {
        for (String rule : new String[] { "A B* C", "A B+ C", "A B? C", "A (B C)", "A (B | C A)", "A (B (A | C)?)* ';'" })
        {
            check (grammar ("x", rule, "C C A", "y") + grammar ("y", "B B? A", "B C C C"));
        }
    }
}
