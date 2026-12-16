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
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.input.xml.XmlParser;
import org.yuanheng.cookcc.input.yacc.YaccParser;

/**
 * Tests the LALR (1) parser construction on small grammars written in yacc
 * format: conflict detection, conflict resolution with precedence, and
 * grammar errors.
 *
 * @author  Heng Yuan
 */
public class ParserConstructionTest
{
    @TempDir
    public File m_folder;

    private File newFile (String name) throws IOException
    {
        File file = new File (m_folder, name);
        if (!file.createNewFile ())
        {
            throw new IOException ("Unable to create file " + file);
        }
        return file;
    }

    /**
     * Builds the parser for a yacc grammar.
     *
     * @param   declarations    the yacc declarations before the first %%.
     * @param   rules           the grammar rules.
     * @return  the parser.
     */
    private Parser build (String declarations, String rules) throws Exception
    {
        File file = newFile ("grammar.y");
        Writer writer = new OutputStreamWriter (new FileOutputStream (file), "UTF-8");
        writer.write (declarations + "\n%%\n" + rules + "\n%%\n");
        writer.close ();

        Document doc = YaccParser.parse (file);
        Assertions.assertNotNull (doc);
        return Parser.getParser (doc, new OptionMap ());
    }

    private Parser build (String rules) throws Exception
    {
        return build ("", rules);
    }

    /**
     * Builds the parser for a grammar in XML format.
     *
     * @param   tokens      the &lt;tokens&gt; elements.
     * @param   grammars    the &lt;grammar&gt; elements.
     * @return  the parser.
     */
    private Parser buildXml (String tokens, String grammars) throws Exception
    {
        File file = File.createTempFile ("grammar", ".xcc", m_folder);
        Writer writer = new OutputStreamWriter (new FileOutputStream (file), "UTF-8");
        writer.write ("<?xml version=\"1.0\"?>\n<cookcc>\n" + tokens + "\n<parser start=\"E\">\n" + grammars + "\n</parser>\n</cookcc>\n");
        writer.close ();

        Document doc = XmlParser.parse (file);
        Assertions.assertNotNull (doc);
        return Parser.getParser (doc, new OptionMap ());
    }

    /**
     * Checks if any state of the parse table reduces the given rule on the
     * given terminal.
     *
     * @param   parser      the parser.
     * @param   rule        the right hand side of the rule, as terminal values.
     * @param   terminal    the terminal value.
     * @return  true if some state reduces the rule on the terminal.
     */
    private boolean reducesOn (Parser parser, int[] rule, int terminal)
    {
        int column = -1;
        int[] usedSymbols = parser.getUsedSymbols ();
        for (int j = 0; j < parser.getUsedTerminalCount (); ++j)
        {
            if (usedSymbols[j] == terminal)
            {
                column = j;
            }
        }
        Assertions.assertTrue (column >= 0);

        short id = 0;
        for (Production production : parser.getRules ())
        {
            int[] rhs = production.getProduction ();
            if (rhs.length == rule.length)
            {
                boolean same = true;
                for (int i = 0; i < rhs.length; ++i)
                {
                    // a value of 0 matches any non-terminal
                    if (rule[i] != 0 && rule[i] != rhs[i])
                    {
                        same = false;
                    }
                }
                if (same)
                {
                    id = production.getId ();
                }
            }
        }
        Assertions.assertTrue (id > 0);

        for (int i = 0; i < parser.getDFA ().size (); ++i)
        {
            if (parser.getDFA ().getRow (i).getStates ()[column] == -id)
            {
                return true;
            }
        }
        return false;
    }

    @Test
    public void testUnambiguousGrammarHasNoConflicts () throws Exception
    {
        Parser parser = build ("E : E '+' T | T ; T : T '*' 'a' | 'a' ;");
        Assertions.assertEquals (0, parser.getShiftConflict ());
        Assertions.assertEquals (0, parser.getReduceConflict ());
    }

    @Test
    public void testLalrButNotSlrGrammarHasNoConflicts () throws Exception
    {
        // The classic grammar that has a conflict in SLR (1) but not in LALR (1).
        Parser parser = build ("S : L '=' R | R ; L : '*' R | 'i' ; R : L ;");
        Assertions.assertEquals (0, parser.getShiftConflict ());
        Assertions.assertEquals (0, parser.getReduceConflict ());
    }

    @Test
    public void testAmbiguousGrammarHasShiftReduceConflict () throws Exception
    {
        Parser parser = build ("E : E '+' E | 'a' ;");
        Assertions.assertEquals (1, parser.getShiftConflict ());
        Assertions.assertEquals (0, parser.getReduceConflict ());
    }

    @Test
    public void testPrecedenceResolvesConflicts () throws Exception
    {
        Parser parser = build ("%left '+'\n%left '*'", "E : E '+' E | E '*' E | 'a' ;");
        Assertions.assertEquals (0, parser.getShiftConflict ());
        Assertions.assertEquals (0, parser.getReduceConflict ());
    }

    @Test
    public void testDanglingElseHasShiftReduceConflict () throws Exception
    {
        Parser parser = build ("S : 'i' S | 'i' S 'e' S | 'x' ;");
        Assertions.assertEquals (1, parser.getShiftConflict ());
    }

    @Test
    public void testUnresolvedConflictShifts () throws Exception
    {
        // As in yacc, an unresolved shift/reduce conflict is counted and
        // resolved as a shift, so 'e' binds to the nearest 'i'.
        Parser parser = build ("S : 'i' S | 'i' S 'e' S | 'x' ;");
        Assertions.assertEquals (1, parser.getShiftConflict ());
        Assertions.assertFalse (reducesOn (parser, new int[] { 'i', 0 }, 'e'));
    }

    @Test
    public void testNonAssocIsSyntaxError () throws Exception
    {
        // "a < a < a": the second '<' neither shifts nor reduces.
        Parser parser = build ("%nonassoc '<'", "E : E '<' E | 'a' ;");
        Assertions.assertEquals (0, parser.getShiftConflict ());
        Assertions.assertFalse (reducesOn (parser, new int[] { 0, '<', 0 }, '<'));
        Assertions.assertTrue (reducesOn (parser, new int[] { 0, '<', 0 }, Parser.FINISH));
    }

    @Test
    public void testPrecedenceComesFromLookahead () throws Exception
    {
        // '[' binds tighter than '+', so "a + a [a]" is "a + (a [a])".  The
        // rule E '[' E ']' has no precedence (']' has none), which must not
        // matter: the lookahead token '[' decides.
        Parser parser = build ("%left '+'\n%left '['", "E : E '+' E | E '[' E ']' | 'a' ;");
        Assertions.assertEquals (0, parser.getShiftConflict ());
        Assertions.assertFalse (reducesOn (parser, new int[] { 0, '+', 0 }, '['));
        Assertions.assertTrue (reducesOn (parser, new int[] { 0, '+', 0 }, '+'));
    }

    @Test
    public void testTokenWithoutPrecedenceIsUnresolved () throws Exception
    {
        // '*' has no precedence, so every conflict that involves it, either
        // as the lookahead or as the rule's last token, is unresolved and
        // shifts.  E '+' E on '+' is still resolved by left associativity.
        Parser parser = build ("%left '+'", "E : E '+' E | E '*' E | 'a' ;");
        Assertions.assertEquals (3, parser.getShiftConflict ());
        Assertions.assertFalse (reducesOn (parser, new int[] { 0, '+', 0 }, '*'));
        Assertions.assertFalse (reducesOn (parser, new int[] { 0, '*', 0 }, '+'));
        Assertions.assertTrue (reducesOn (parser, new int[] { 0, '+', 0 }, '+'));
    }

    @Test
    public void testTypedFirstTokenGroupHasPrecedence () throws Exception
    {
        // The first <tokens> group has a type, so it has a precedence even
        // though it is first: '+' is left associative and below '*'.
        Parser parser = buildXml ("<tokens type=\"left\">'+'</tokens>\n<tokens type=\"left\">'*'</tokens>",
                                  "<grammar rule=\"E\"><rhs>E '+' E</rhs><rhs>E '*' E</rhs><rhs>'a'</rhs></grammar>");
        Assertions.assertEquals (0, parser.getShiftConflict ());
        Assertions.assertTrue (reducesOn (parser, new int[] { 0, '+', 0 }, '+'));
        Assertions.assertFalse (reducesOn (parser, new int[] { 0, '+', 0 }, '*'));
        Assertions.assertTrue (reducesOn (parser, new int[] { 0, '*', 0 }, '+'));
    }

    @Test
    public void testUntypedFirstTokenGroupHasNoPrecedence () throws Exception
    {
        // Like yacc's %token, an untyped or nonassoc first <tokens> group
        // has no precedence, so the conflict on '+' is unresolved.
        for (String tokens : new String[] { "<tokens>'+'</tokens>", "<tokens type=\"nonassoc\">'+'</tokens>" })
        {
            Parser parser = buildXml (tokens, "<grammar rule=\"E\"><rhs>E '+' E</rhs><rhs>'a'</rhs></grammar>");
            Assertions.assertEquals (1, parser.getShiftConflict ());
            Assertions.assertFalse (reducesOn (parser, new int[] { 0, '+', 0 }, '+'));
        }
    }

    @Test
    public void testDanglingElseResolvedWithPrec () throws Exception
    {
        Parser parser = build ("%nonassoc IFX\n%nonassoc 'e'", "S : 'i' S %prec IFX | 'i' S 'e' S | 'x' ;");
        Assertions.assertEquals (0, parser.getShiftConflict ());
    }

    @Test
    public void testReduceReduceConflict () throws Exception
    {
        Parser parser = build ("S : A | B ; A : 'a' ; B : 'a' ;");
        Assertions.assertEquals (1, parser.getReduceConflict ());
    }

    @Test
    public void testEmptyRule () throws Exception
    {
        Parser parser = build ("E : E o T | T ; T : 'a' | '(' E ')' ; o : 'x' | ;");
        Assertions.assertEquals (0, parser.getShiftConflict ());
        Assertions.assertEquals (0, parser.getReduceConflict ());
    }

    @Test
    public void testRules () throws Exception
    {
        Parser parser = build ("E : E '+' 'a' | 'a' ;");
        // The two rules of E, plus the start rule CookCC adds.
        Assertions.assertEquals (3, parser.getRules ().size ());
        Assertions.assertEquals (1, parser.getNonTerminalCount () - 1);
    }

    @Test
    public void testUnusedTokenIsAllowed () throws Exception
    {
        Parser parser = build ("%token UNUSED", "E : 'a' ;");
        Assertions.assertEquals (0, parser.getShiftConflict ());
    }

    @Test
    public void testMissingProductionIsAnError () throws Exception
    {
        Assertions.assertThrows (ParserException.class, () -> build ("S : A 'b' ;"));
    }

    @Test
    public void testInvalidPrecTerminalIsAnError () throws Exception
    {
        Assertions.assertThrows (ParserException.class, () -> build ("E : 'a' %prec NOSUCHTOKEN ;"));
    }
}
