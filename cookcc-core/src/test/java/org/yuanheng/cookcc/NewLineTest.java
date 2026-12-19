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
package org.yuanheng.cookcc;

import static org.yuanheng.cookcc.GeneratedCode.list;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests that the line number and ^ are right after a token that ends in \n
 * (grammars/newline.xcc), whether its action returns or falls through.  Every
 * test runs with each lexer table format, with -eob on and off.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "{0} table, eob={1}")
@MethodSource ("parameters")
public class NewLineTest
{
    @TempDir
    public static File s_folder;

    /** The compiled lexer for each parameter combination, generated once. */
    private static final Map<String, GeneratedCode> s_lexers = new HashMap<String, GeneratedCode> ();

    public static List<Arguments> parameters ()
    {
        List<Arguments> list = new ArrayList<Arguments> ();
        for (String table : new String[]{ "ecs", "full", "compressed" })
        {
            for (String eob : new String[]{ "on", "off" })
            {
                list.add (Arguments.of (table, eob));
            }
        }
        return list;
    }

    private final String m_table;
    private final String m_eob;

    public NewLineTest (String table, String eob)
    {
        m_table = table;
        m_eob = eob;
    }

    /**
     * Scans the input with a new instance of the lexer for this parameter
     * combination.
     *
     * @param   method
     *          the method of the grammar that scans the input.
     * @param   fallThrough
     *          whether the actions fall through instead of returning a token.
     * @param   newLineAction
     *          what the action for \n does before that.
     * @param   input
     *          the text to scan.
     * @return  the "out" list that the grammar actions add to.
     */
    private List<String> scan ( String  method,
                                boolean fallThrough,
                                String  newLineAction,
                                String  input) throws Exception
    {
        String key = m_table + "-" + m_eob;
        GeneratedCode lexer = s_lexers.get (key);
        if (lexer == null)
        {
            File dir = new File (s_folder, key);
            Assertions.assertTrue (dir.mkdir ());
            lexer = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("newline.xcc")),
                                            dir, "NewLineLexer", "-lexertable", m_table, "-eob", m_eob);
            s_lexers.put (key, lexer);
        }
        lexer = lexer.newInstance ();
        Object instance = lexer.getInstance ();
        instance.getClass ().getField ("fallThrough").setBoolean (instance, fallThrough);
        instance.getClass ().getField ("newLineAction").set (instance, newLineAction);
        lexer.setInput (input);
        lexer.call (method);
        return lexer.getOut ();
    }

    /**
     * Checks that the input is scanned the same way when the actions return
     * and when they fall through.
     */
    private void check (String newLineAction, String input, String... expected) throws Exception
    {
        Assertions.assertEquals (list (expected), scan ("scan", true, newLineAction, input), "fall through");
        Assertions.assertEquals (list (expected), scan ("scan", false, newLineAction, input), "return");
    }

    @Test
    public void testLines () throws Exception
    {
        check ("", "a b\nc d\n\n ;\n e\n",
               "BOL:a@1", "ID:b@1", "NL@1", "BOL:c@2", "ID:d@2", "NL@2", "NL@3", "NL@4", "ID:e@5", "NL@5", "EOF@6");
    }

    @Test
    public void testSetBOL () throws Exception
    {
        check ("bol", "a\nb c", "BOL:a@1", "NL@1", "BOL:b@2", "ID:c@2", "EOF@2");
    }

    @Test
    public void testTrailingContext () throws Exception
    {
        check ("", "12\na", "LAST:12@1", "NL@1", "BOL:a@2", "EOF@2");
    }

    @Test
    public void testNewLinePutBack () throws Exception
    {
        check ("less", "a\nb", "BOL:a@1", "NL@1", "AGAIN:NL@1", "BOL:b@2", "EOF@2");
        // "a" is followed by a token of two characters, which is put back whole
        check ("less", "a;\nb", "BOL:a@1", "NL@1", "AGAIN:;@1", "NL@1", "AGAIN:NL@1", "BOL:b@2", "EOF@2");
    }

    @Test
    public void testNothingConsumedAfterNewLine () throws Exception
    {
        check ("", "a\n!b", "BOL:a@1", "NL@1", "BOL:!@2", "ID:b@2", "EOF@2");
    }

    @Test
    public void testPushInputInAction () throws Exception
    {
        check ("push", "a\nb",
               "BOL:a@1", "NL@1", "PUSHED@1", "BOL:x@2", "NL@2", "BOL:yb@3", "EOF@3");
    }

    @Test
    public void testPushInputBetweenTokens () throws Exception
    {
        Assertions.assertEquals (list ("BOL:a@1", "NL@1", "RETURNED@1", "BOL:x@2", "NL@2", "BOL:yb@3", "EOF@3"),
                                 scan ("scanPush", false, "", "a\nb"));
    }

    @Test
    public void testPopInputBetweenTokens () throws Exception
    {
        Assertions.assertEquals (list ("BOL:x@1", "NL@1", "RETURNED@1", "BOL:yab@2", "NL@2", "BOL:c@3", "EOF@3"),
                                 scan ("scanPop", false, "", "ab\nc"));
    }

    @Test
    public void testOtherInputBetweenTokens () throws Exception
    {
        List<String> expected = list ("BOL:a@1", "NL@1", "RETURNED@1", "BOL:x@2", "EOF@2");
        Assertions.assertEquals (expected, scan ("scanSetInput", false, "", "a\n"));
        Assertions.assertEquals (expected, scan ("scanResetBuffer", false, "", "a\nb"));
        Assertions.assertEquals (list ("BOL:a@1", "NL@1", "RETURNED@1", "BOL:xyz@2", "NL@2", "BOL:x@3", "EOF@3"),
                                 scan ("scanSetBufferSize", false, "", "a\n"));
    }

    @Test
    public void testReset () throws Exception
    {
        Assertions.assertEquals (list ("BOL:a@1", "NL@1", "RETURNED@1", "BOL:x@1", "NL@1", "BOL:y@2", "EOF@2"),
                                 scan ("scanReset", false, "", "a\nb\nc"));
    }

    @Test
    public void testDroppedLines () throws Exception
    {
        // the lines that yyResetBuffer () drops count, but only after the current token
        check ("drop", "a\nb\nc\nd", "BOL:a@1", "NL@1", "DROPPED@1", "EOF@4");
        Assertions.assertEquals (list ("BOL:a@1", "NL@1", "RETURNED@1", "BOL:x@4", "EOF@4"),
                                 scan ("scanResetBuffer", false, "", "a\nb\nc\nd"));
    }
}
