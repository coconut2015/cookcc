/*
 * Copyright (c) 2026-2027, Heng Yuan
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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.input.xml.XmlParser;
import org.yuanheng.cookcc.input.yacc.YaccParser;
import org.yuanheng.cookcc.interfaces.WarningHandler;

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

    /**
     * Builds the parser for a yacc grammar.
     *
     * @param   declarations
     *          the yacc declarations before the first %%.
     * @param   rules
     *          the grammar rules.
     * @return  the parser.
     */
    private Parser build (String declarations, String rules) throws Exception
    {
        File file = File.createTempFile ("grammar", ".y", m_folder);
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
     * @param   tokens
     *          the &lt;tokens&gt; elements.
     * @param   grammars
     *          the &lt;grammar&gt; elements.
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
     * The symbol of each group of symbols, also when some tokens are not used.
     */
    @Test
    public void testReverseECS () throws Exception
    {
        Parser parser = buildXml ("<tokens>UNUSED A B</tokens>", "<grammar rule=\"E\"><rhs>A '+' E</rhs><rhs>A</rhs></grammar>");
        int[] reverse = parser.getReverseECS ();
        int[] groups = parser.getSymbolGroups ();
        Assertions.assertEquals (0, reverse[0]);
        for (int i = 0; i < parser.getUsedSymbolCount (); ++i)
        {
            Assertions.assertEquals (i, groups[reverse[i]], "group " + i);
        }
    }

    /**
     * Checks if any state of the parse table reduces the given rule on the
     * given terminal.
     *
     * @param   parser
     *          the parser.
     * @param   rule
     *          the right hand side of the rule, as terminal values.
     * @param   terminal
     *          the terminal value.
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
    public void testSymbolWithOnlyEmptySymbolsCanBeEmpty () throws Exception
    {
        // A has no empty rule, but B can be empty, so ';' can follow 'x'.
        Parser parser = build ("S : 'x' | S A ';' ; A : B B ; B : | 'b' ;");
        Assertions.assertTrue (reducesOn (parser, new int[] { 'x' }, ';'));
        Assertions.assertTrue (reducesOn (parser, new int[] { 'x' }, 'b'));
        Assertions.assertTrue (reducesOn (parser, new int[] { 'x' }, Parser.FINISH));
    }

    @Test
    public void testNestedOperatorsHaveNoConflicts () throws Exception
    {
        // X+ uses X in two rules, but the rules for X itself are needed once
        for (String rule : new String[] { "A (B | C B)+", "A ((B C)+ A)+", "A (B C*)+", "A (B C?)+", "A ((B | C) A)+", "A (B | C B)*" })
        {
            Parser parser = buildXml ("<tokens>A B C</tokens>", "<grammar rule=\"E\"><rhs>" + rule + "</rhs></grammar>");
            Assertions.assertEquals (0, parser.getShiftConflict (), rule);
            Assertions.assertEquals (0, parser.getReduceConflict (), rule);
        }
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

    private static void checkReport (Parser parser, String... lines)
    {
        Assertions.assertEquals (Arrays.asList (lines), parser.getConflictReport ().describe (false));
    }

    @Test
    public void testShiftReduceReport () throws Exception
    {
        checkReport (build ("S : 'i' S\n | 'i' S 'e' S\n | 'x' ;"),
                     "shift/reduce conflict on 'e', resolved as a shift",
                     "\tshift:  S : 'i' S . 'e' S  (line 4)",
                     "\treduce: S : 'i' S .  (line 3)",
                     "\texample with two meanings: 'i' 'i' S . 'e' S",
                     "\t\tshift:  'i' [S: 'i' S . 'e' S]",
                     "\t\treduce: 'i' [S: 'i' S .] 'e' S",
                     "\thint: to shift without this warning, give 'e' a higher precedence than the rule to reduce");
        // no conflict, or one that precedence resolves, is not reported
        checkReport (build ("%left '+'", "E : E '+' E | 'a' ;"));
    }

    @Test
    public void testReportMergesConflicts () throws Exception
    {
        // 4 conflicts: 2 rules on 2 tokens
        Parser parser = build ("E : E '+' E\n | E '*' E\n | 'a' ;");
        Assertions.assertEquals (4, parser.getShiftConflict ());
        checkReport (parser,
                     "shift/reduce conflict on '*', '+', resolved as a shift",
                     "\tshift:  E : E . '+' E  (line 3)",
                     "\tshift:  E : E . '*' E  (line 4)",
                     "\treduce: E : E '+' E .  (line 3)",
                     "\treduce: E : E '*' E .  (line 4)",
                     "\texample with two meanings: E '*' E . '*' E",
                     "\t\tshift:  E '*' [E: E . '*' E]",
                     "\t\treduce: [E: E '*' E .] '*' E",
                     "\thint: declare the precedence and associativity of '*', '+'");
    }

    /**
     * The earlier rule is used, also if the rules for one symbol are in several
     * places.  The results are the same as with bison.
     */
    @ParameterizedTest
    @CsvSource (delimiter = '#', value = {
        "s : x ;     # x : 'a' ;             # s : 'a' ; # x : 'a' .",
        "s : x | 'a' ; # x : 'a' ;           # t : s ;   # s : 'a' .",
        "s : x ;     # s : 'a' ;             # x : 'a' ; # s : 'a' .",
        "s : x | y ; # x : 'b' ; y : 'a' ;   # x : 'a' ; # y : 'a' .",
    })
    public void testRuleOrder (String first, String second, String third, String used) throws Exception
    {
        String[] rules = { first, second, third };
        Parser parser = build (String.join ("\n", rules));
        checkRuleOrder (parser, used);

        // the same grammar in XML
        StringBuilder xml = new StringBuilder ();
        for (String rule : String.join (" ", rules).split (";"))
        {
            if (rule.trim ().length () == 0)
            {
                continue;
            }
            String[] parts = rule.split (":", 2);
            xml.append ("<grammar rule=\"").append (parts[0].trim ()).append ("\"><rhs>")
               .append (parts[1].trim ().replace ("|", "</rhs><rhs>")).append ("</rhs></grammar>\n");
        }
        checkRuleOrder (buildXml ("", xml.toString ().replace ("\"s\"", "\"E\"").replace (">s<", ">E<")), used.replace ("s :", "E :"));
    }

    private static void checkRuleOrder (Parser parser, String used)
    {
        Assertions.assertEquals (1, parser.getReduceConflict ());
        String report = String.join ("\n", parser.getConflictReport ().describe (false));
        Assertions.assertTrue (report.replaceAll (" +", " ").contains ("used: " + used), report);
    }

    @Test
    public void testReduceReduceReport () throws Exception
    {
        checkReport (build ("S : A | B ;\nA : 'a' ;\nB : 'a' ;"),
                     "reduce/reduce conflict on the end of input, resolved with the earlier rule",
                     "\tused:   A : 'a' .  (line 4)",
                     "\tunused: B : 'a' .  (line 5)",
                     "\texample with two meanings: 'a' .",
                     "\t\tused:   [A: 'a' .]",
                     "\t\tunused: [B: 'a' .]");
    }

    /**
     * On 'b', the parser can shift, or reduce A (rule 1) or B (rule 2).
     *
     * @param   type
     *          the associativity of the tokens.
     * @param   first
     *          the token with the precedence of the first rule, or "" for none.
     * @param   second
     *          the same for the second rule.
     * @param   action
     *          the expected action on 'b': the number of the rule to reduce, "shift" or "error".
     * @param   shiftConflicts
     *          the expected number of shift/reduce conflicts.
     * @param   reduceConflicts
     *          the expected number of reduce/reduce conflicts.
     */
    @ParameterizedTest
    @CsvSource (
    {
        // the results of bison 3.8.2
        "left,LOW,HIGH,2,0,0", "left,HIGH,LOW,1,0,1", "left,LOW,LOW,shift,0,0", "left,HIGH,HIGH,1,0,1",
        "left,LOW,'b',2,0,0", "left,'b',LOW,1,0,1",
        "right,LOW,'b',shift,0,0", "right,'b',HIGH,2,0,0", "right,'b','b',shift,0,0",
        "nonassoc,'b',HIGH,error,0,0", "nonassoc,'b',LOW,error,0,0", "nonassoc,HIGH,'b',1,0,1", "nonassoc,LOW,'b',error,0,0",
        "left,,HIGH,1,0,1", "left,HIGH,,1,0,1", "left,LOW,,shift,1,0", "left,,LOW,shift,1,0", "left,,,shift,1,1", "nonassoc,'b',,error,0,0", "nonassoc,,'b',error,0,0"
    })
    public void testShiftOrSeveralReduces (String type, String first, String second, String action, int shiftConflicts, int reduceConflicts) throws Exception
    {
        // JUnit drops the quotes of 'b'
        String prec1 = first == null ? "" : " %prec " + ("b".equals (first) ? "'b'" : first);
        String prec2 = second == null ? "" : " %prec " + ("b".equals (second) ? "'b'" : second);
        Parser parser = build ("%" + type + " LOW\n%" + type + " 'b'\n%" + type + " HIGH",
                               "S : A 'b' 'c' | B 'b' 'd' | 'a' 'b' ;\nA : 'a'" + prec1 + " ;\nB : 'a'" + prec2 + " ;");
        Assertions.assertEquals (shiftConflicts, parser.getShiftConflict (), "shift/reduce");
        Assertions.assertEquals (reduceConflicts, parser.getReduceConflict (), "reduce/reduce");
        Assertions.assertEquals (action, getAction (parser, 'a', 'b'));
    }

    /**
     * @return  what the parser does on a token after it has shifted another one at the
     *          beginning: "shift", "error", or the number of the rule to reduce, where the first
     *          rule of A is 1.
     */
    private static String getAction (Parser parser, int shifted, int token)
    {
        int[] usedSymbols = parser.getUsedSymbols ();
        int first = -1;
        int second = -1;
        for (int j = 0; j < parser.getUsedTerminalCount (); ++j)
        {
            if (usedSymbols[j] == shifted)
            {
                first = j;
            }
            if (usedSymbols[j] == token)
            {
                second = j;
            }
        }
        int state = parser.getDFA ().getRow (0).getStates ()[first];
        Assertions.assertTrue (state > 0);
        int action = parser.getDFA ().getRow (state).getStates ()[second];
        // rule 1 is the start, and 2 to 4 are those of S
        return action > 0 ? "shift" : action == 0 ? "error" : String.valueOf (-action - 4);
    }

    /**
     * Rules that lose against the shift are not part of the reduce/reduce conflict.
     */
    @Test
    public void testReportWithoutLosingRules () throws Exception
    {
        checkReport (build ("%left LOW\n%left 'b'\n%left HIGH", "S : A 'b' 'c' | B 'b' 'd' | C 'b' 'e' | 'a' 'b' ;\nA : 'a' %prec LOW ;\nB : 'a' %prec HIGH ;\nC : 'a' ;"),
                     "reduce/reduce conflict on 'b', resolved with the earlier rule",
                     "\tused:   B : 'a' .  (line 7)",
                     "\tunused: C : 'a' .  (line 8)",
                     "\tno example with two meanings found; an example for each choice:",
                     "\t\tused:   [B: 'a' .] 'b' 'd'",
                     "\t\tunused: [C: 'a' .] 'b' 'e'");
    }

    @Test
    public void testReduceReduceWithShiftReport () throws Exception
    {
        // on 'b', the parser can shift, or reduce A or B
        Parser parser = build ("", "S : A 'b' | B 'b' | 'a' 'b' ;\nA : 'a' ;\nB : 'a' ;");
        Assertions.assertEquals (1, parser.getShiftConflict ());
        Assertions.assertEquals (1, parser.getReduceConflict ());
        checkReport (parser,
                     "shift/reduce conflict on 'b', resolved as a shift",
                     "\tshift:  S : 'a' . 'b'  (line 3)",
                     "\treduce: A : 'a' .  (line 4)",
                     "\texample with two meanings: 'a' . 'b'",
                     "\t\tshift:  'a' . 'b'",
                     "\t\treduce: [A: 'a' .] 'b'",
                     "reduce/reduce conflict on 'b', resolved as a shift",
                     "\tunused: A : 'a' .  (line 4)",
                     "\tunused: B : 'a' .  (line 5)",
                     "\texample with two meanings: 'a' . 'b'",
                     "\t\tunused: [A: 'a' .] 'b'",
                     "\t\tunused: [B: 'a' .] 'b'");
    }

    @Test
    public void testExampleWithoutAmbiguity () throws Exception
    {
        // the grammar needs two tokens of lookahead, but it is not ambiguous
        checkReport (build ("S : A 'x' 'c' | B 'x' 'd' ;\nA : 'a' ;\nB : 'a' ;"),
                     "reduce/reduce conflict on 'x', resolved with the earlier rule",
                     "\tused:   A : 'a' .  (line 4)",
                     "\tunused: B : 'a' .  (line 5)",
                     "\tno example with two meanings found; an example for each choice:",
                     "\t\tused:   [A: 'a' .] 'x' 'c'",
                     "\t\tunused: [B: 'a' .] 'x' 'd'");
    }

    @Test
    public void testExampleGoesBackBeforeTheRule () throws Exception
    {
        // the two readings only meet in S, outside of the rules in conflict
        checkReport (build ("%token ID", "S : E ';' | D ';' ;\nE : ID | E '(' E ')' ;\nD : T ID | T '(' ID ')' ;\nT : ID ;"),
                     "reduce/reduce conflict on '(', resolved with the earlier rule",
                     "\tused:   E : ID .  (line 4)",
                     "\tunused: T : ID .  (line 6)",
                     "\texample with two meanings: ID . '(' ID ')' ';'",
                     "\t\tused:   [E: [E: ID .] '(' [E: ID] ')'] ';'",
                     "\t\tunused: [D: [T: ID .] '(' ID ')'] ';'");
    }

    @Test
    public void testExampleFollowsPrecedence () throws Exception
    {
        // an example does not use what precedence rules out, and the hint
        // leaves out the operator that has a precedence
        List<String> lines = build ("%left '+'", "E : E '+' E | E '*' E | 'a' ;").getConflictReport ().describe (false);
        Assertions.assertTrue (lines.contains ("\texample with two meanings: E '+' E . '*' E"), lines.toString ());
        Assertions.assertTrue (lines.contains ("\thint: declare the precedence and associativity of '*'"), lines.toString ());
    }

    @Test
    public void testLongExample () throws Exception
    {
        // a longer example in a grammar with many other symbols to try
        List<String> lines = build ("%token IF WHILE ELSE ID",
                                    "list : list S | ;\n" +
                                    "S : IF '(' E ')' S | IF '(' E ')' S ELSE S | WHILE '(' E ')' S | '{' list '}' | E ';' | ID '=' E ';' | ';' ;\n" +
                                    "E : E '+' T | E '-' T | T ;\nT : T '*' F | T '/' F | F ;\nF : ID | '(' E ')' | '-' F | F '[' E ']' ;").getConflictReport ().describe (false);
        Assertions.assertTrue (lines.contains ("\texample with two meanings: IF '(' E ')' IF '(' E ')' S . ELSE S"), lines.toString ());
    }

    @Test
    public void testExampleForSameRule () throws Exception
    {
        // both readings look the same, so the rules in it are not shown
        checkReport (build ("S : 'a' | 'a' ;"),
                     "reduce/reduce conflict on the end of input, resolved with the earlier rule",
                     "\tused:   S : 'a' .  (line 3)",
                     "\tunused: S : 'a' .  (line 3)",
                     "\texample with two meanings: 'a' .");
    }

    @Test
    public void testEmptyRuleHasNoHint () throws Exception
    {
        checkReport (build ("%token A", "S : x y ;\nx : A | ;\ny : A | ;"),
                     "shift/reduce conflict on A, resolved as a shift",
                     "\tshift:  x : . A  (line 4)",
                     "\treduce: x : /* empty */  (line 4)",
                     "\texample with two meanings: . A",
                     "\t\tshift:  [x: . A] [y: /* empty */]",
                     "\t\treduce: [x: /* empty */ .] [y: A]");
    }

    @Test
    public void testExampleDoesNotUseRuledOutReduction () throws Exception
    {
        // T and E would both read 'n' '<' 'n' '<' 'n', but '<' is not associative
        List<String> lines = build ("%nonassoc '<'", "S : A 'x' E | B 'x' T ;\nA : 'a' ;\nB : 'a' ;\n" +
                                    "E : E '<' E | 'n' ;\nT : 'n' '<' 'n' '<' 'n' ;").getConflictReport ().describe (false);
        Assertions.assertEquals ("\tno example with two meanings found; an example for each choice:", lines.get (3));
    }

    @Test
    public void testExampleAtEndOfInput () throws Exception
    {
        // LALR (1) merges two states, which adds the conflict.  Each example has to be a complete input.
        checkReport (build ("S : 'x' A 'c' | 'y' A | 'y' B 'd' | 'x' B ;\nA : 'a' ;\nB : 'a' ;"),
                     "reduce/reduce conflict on the end of input, resolved with the earlier rule",
                     "\tused:   A : 'a' .  (line 4)",
                     "\tunused: B : 'a' .  (line 5)",
                     "\tno example with two meanings found; an example for each choice:",
                     "\t\tused:   'y' [A: 'a' .]",
                     "\t\tunused: 'x' [B: 'a' .]");
    }

    @Test
    public void testExampleSearchIsLimited () throws Exception
    {
        // the two readings never meet, however long the text in the brackets is
        List<String> lines = build ("S : A X 'c' | B X 'd' ;\nA : 'a' ;\nB : 'a' ;\n" +
                                    "X : '(' X ')' | '[' X ']' | '{' X '}' | 'x' ;").getConflictReport ().describe (false);
        Assertions.assertEquals ("\tno example with two meanings found; an example for each choice:", lines.get (3));
        Assertions.assertEquals (6, lines.size ());
    }

    @Test
    public void testConflictWithoutExample () throws Exception
    {
        // after A or B is reduced, '<' is always a syntax error
        checkReport (build ("%nonassoc '<'", "S : R '<' 'w' ;\nR : 'z' '<' P | 'z' '<' Q ;\n" +
                            "P : A | P '<' 'v' ;\nQ : B | Q '<' 'v' ;\nA : 'a' ;\nB : 'a' ;"),
                     "reduce/reduce conflict on '<', resolved with the earlier rule",
                     "\tused:   A : 'a' .  (line 7)",
                     "\tunused: B : 'a' .  (line 8)");
    }

    @Test
    public void testReduceReduceWithSyntaxErrorReport () throws Exception
    {
        // E : E '<' E loses against '<', which leaves one rule, or two
        List<String> lines = build ("%nonassoc '<'", "E : E '<' E | G | 'a' ;\nG : E '<' E ;").getConflictReport ().describe (false);
        Assertions.assertFalse (lines.toString ().contains ("conflict on '<'"), lines.toString ());
        lines = build ("%nonassoc '<'", "S : E | G '<' | H '<' 'a' ;\nE : E '<' E | 'a' ;\nG : E '<' E ;\nH : E '<' E ;").getConflictReport ().describe (false);
        Assertions.assertTrue (lines.contains ("reduce/reduce conflict on '<', resolved as a syntax error"), lines.toString ());
    }

    @Test
    public void testRuleWithoutTerminalHasNoHint () throws Exception
    {
        // there is no operator that could get a precedence
        checkReport (build ("S : S S | 'a' ;"),
                     "shift/reduce conflict on 'a', resolved as a shift",
                     "\tshift:  S : . 'a'  (line 3)",
                     "\treduce: S : S S .  (line 3)",
                     "\texample with two meanings: S S . 'a'",
                     "\t\tshift:  S [S: S [S: . 'a']]",
                     "\t\treduce: [S: S S .] [S: 'a']");
    }

    /**
     * Follows the hint for an optional end, and checks that it resolves the
     * conflict.  testPrecedenceResolvesConflicts does it for operators.
     */
    @Test
    public void testHintResolvesConflict () throws Exception
    {
        Parser parser = build ("%nonassoc 'i'\n%nonassoc 'j'\n%nonassoc 'e'", "S : 'j' S | 'j' S 'e' S | 'x' ;");
        Assertions.assertEquals (0, parser.getShiftConflict ());
        checkReport (parser);
    }

    @Test
    public void testWarningHandler () throws Exception
    {
        final List<String> warnings = new ArrayList<String> ();
        Main.setWarningHandler (new WarningHandler ()
        {
            @Override
            public void warn (String message, long lineNumber)
            {
                warnings.add (lineNumber + ": " + message.substring (0, message.indexOf ('\n')));
            }
        });
        try
        {
            // the line of the rule that is not used
            build ("S : 'i' S\n | 'i' S 'e' S\n | 'x' ;");
            build ("S : A | B ;\nA : 'a' ;\nB : 'a' ;");
        }
        finally
        {
            Main.setWarningHandler (null);
        }
        Assertions.assertEquals (Arrays.asList ("3: shift/reduce conflict on 'e', resolved as a shift",
                                                "5: reduce/reduce conflict on the end of input, resolved with the earlier rule"),
                                 warnings);
    }

    @Test
    public void testReportShowsExtendedGrammarAsWritten () throws Exception
    {
        // an empty E is an empty A* or an empty B?
        Parser parser = buildXml ("<tokens>A B</tokens>", "<grammar rule=\"E\"><rhs>A*</rhs><rhs>B?</rhs></grammar>");
        checkReport (parser,
                     "reduce/reduce conflict on the end of input, resolved with the earlier rule",
                     "\tused:   A* : /* empty */  (line 5)",
                     "\tunused: B? : /* empty */  (line 5)",
                     "\texample with two meanings: .",
                     "\t\tused:   [A*: /* empty */ .]",
                     "\t\tunused: [B?: /* empty */ .]");
    }

    /**
     * Builds a parser with reduce/reduce conflicts between different rules.
     *
     * @param   count
     *          the number of conflicts.
     */
    private Parser buildConflicts (int count) throws Exception
    {
        StringBuilder rules = new StringBuilder ("S : 'z'");
        StringBuilder more = new StringBuilder ();
        for (int i = 0; i < count; ++i)
        {
            char ch = (char)('a' + i);
            rules.append (" | A").append (i).append (" | B").append (i);
            more.append ("\nA").append (i).append (" : '").append (ch).append ("' ;");
            more.append ("\nB").append (i).append (" : '").append (ch).append ("' ;");
        }
        return build (rules + " ;" + more);
    }

    /**
     * Counts the conflicts for which an example was searched.
     */
    private static int countSearched (ConflictReport report)
    {
        int count = 0;
        for (Conflict conflict : report.merge ())
        {
            if (conflict.m_details != null)
            {
                ++count;
            }
        }
        return count;
    }

    /**
     * The search for an example can take a while, so it is only done for the
     * conflicts that are reported.
     */
    @Test
    public void testExamplesAreSearchedWhenReported () throws Exception
    {
        // the warnings show the first ones
        ConflictReport report = buildConflicts (12).getConflictReport ();
        Assertions.assertEquals (12, report.merge ().size ());
        Assertions.assertEquals (ConflictReport.MAX_CONFLICTS, countSearched (report));
        // the analysis has all of them
        report.describe (true);
        Assertions.assertEquals (12, countSearched (report));
        Assertions.assertEquals (3, countSearched (buildConflicts (3).getConflictReport ()));

        Main.parseOptions (Collections.<String, String>singletonMap (Main.OPTION_QUIET, null));
        try
        {
            Parser parser = buildConflicts (12);
            Assertions.assertEquals (12, parser.getReduceConflict ());
            report = parser.getConflictReport ();
            Assertions.assertEquals (0, countSearched (report));
            // they can still be described
            List<String> lines = report.describe (false);
            Assertions.assertTrue (lines.contains ("\texample with two meanings: 'a' ."), lines.toString ());
            Assertions.assertEquals (ConflictReport.MAX_CONFLICTS, countSearched (report));
        }
        finally
        {
            Main.endRun ();
        }
    }

    @Test
    public void testReportIsLimited () throws Exception
    {
        ConflictReport report = buildConflicts (12).getConflictReport ();
        List<String> lines = report.describe (false);
        Assertions.assertEquals (ConflictReport.MAX_CONFLICTS * 6 + 1, lines.size ());
        Assertions.assertEquals ("2 more not shown.  Use -analysis to write all of them to a file.", lines.get (lines.size () - 1));
        Assertions.assertEquals (12 * 6, report.describe (true).size ());

        // 7 operators: 5 tokens, 5 rules to shift and 5 to reduce are listed
        StringBuilder operators = new StringBuilder ("E : 'a'");
        for (char ch : "+-*/%^&".toCharArray ())
        {
            operators.append (" | E '").append (ch).append ("' E");
        }
        report = build ("", operators + " ;").getConflictReport ();
        lines = report.describe (false);
        Assertions.assertEquals (1 + 6 + 6 + 4, lines.size ());
        Assertions.assertTrue (lines.get (0).contains (" and 2 more, resolved as a shift"), lines.get (0));
        Assertions.assertEquals ("\tshift:  2 more", lines.get (6));
        Assertions.assertEquals ("\treduce: 2 more", lines.get (12));
        Assertions.assertEquals (1 + 7 + 7 + 4, report.describe (true).size ());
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

    /**
     * The same character can be written in two ways.
     */
    @Test
    public void testCaptureSpelling () throws Exception
    {
        Parser parser = buildXml ("", "<ignore list=\"'\\n' '#' ' '\" capture=\"'\\x23' '\\x0a'\"/><grammar rule=\"E\"><rhs>'a'</rhs></grammar>");
        Assertions.assertArrayEquals (new int[]{ '\n', '#' }, parser.getCaptureList ());
    }

    private static String getError (Executable executable)
    {
        return Assertions.assertThrows (ParserException.class, executable).toString ();
    }

    /**
     * The tables store the numbers of the rules in 16 bits.
     */
    @Test
    public void testRuleLimit () throws Exception
    {
        // the parser never gets to U, so it has few states
        StringBuilder rules = new StringBuilder ("<grammar rule=\"E\"><rhs>'a'</rhs></grammar><grammar rule=\"U\">");
        for (int i = 0; i < Short.MAX_VALUE - 2; ++i)
        {
            rules.append ("<rhs>'b'</rhs>");
        }
        String text = rules.toString ();
        Parser parser = buildXml ("", text + "</grammar>");
        Assertions.assertEquals (Short.MAX_VALUE, parser.getRules ().get (Short.MAX_VALUE - 1).getId ());
        String error = "Error on line 6: the grammar has more than 32766 rules, including those that ?, *, + and | add";
        String message = getError (() -> buildXml ("", text + "\n<rhs>'c'</rhs></grammar>"));
        Assertions.assertTrue (message.contains (error), message);
        // the rules for the operator are too many
        message = getError (() -> buildXml ("", text.replaceFirst ("'a'", "'a'*") + "</grammar>"));
        Assertions.assertTrue (message.contains ("the grammar has more than 32766 rules"), message);
    }

    /**
     * The tables also store the numbers of the states in 16 bits.
     */
    @Test
    public void testStateLimit () throws Exception
    {
        Assertions.assertEquals (Short.MAX_VALUE + 1, buildXml ("", getStates (990)).getDFA ().size ());
        String message = getError (() -> buildXml ("", getStates (991)));
        Assertions.assertTrue (message.contains ("the parser needs more than 32768 states.  Use fewer or shorter rules"), message);
    }

    /**
     * Gets a grammar whose parser has 31778 states, and one more for each longer rule.
     */
    private static String getStates (int longer)
    {
        // the start, the end, one for each first symbol, and 31 for the rest of each rule
        StringBuilder rules = new StringBuilder ("<grammar rule=\"E\">");
        for (int i = 0; i < 1024; ++i)
        {
            rules.append ("<rhs>").append (getSymbol (i / 32)).append (getSymbol (i % 32));
            for (int j = i < longer ? 0 : 1; j < 31; ++j)
            {
                rules.append ("'x' ");
            }
            rules.append ("</rhs>");
        }
        return rules.append ("</grammar>").toString ();
    }

    /** Gets one of 32 characters as a symbol. */
    private static String getSymbol (int index)
    {
        return "'" + (char)(index < 26 ? 'a' + index : '0' + index - 26) + "' ";
    }
}
