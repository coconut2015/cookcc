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
import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.yuanheng.cookcc.lexer.Lexer;

/**
 * Tests that a Unicode lexer matches characters above U+FFFF, which are two
 * <code>char</code>s each, as whole characters (grammars/wholechars.xcc and
 * wholescan.xcc).
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class WholeCharacterTest
{
    @TempDir
    public File m_folder;

    private GeneratedCode m_lexer;

    private void check (String input, String... tokens) throws Exception
    {
        List<String> expected = list (tokens);
        Assertions.assertEquals (expected, m_lexer.newInstance ().lex (input), input);
    }

    @ParameterizedTest
    @CsvSource ({ "ecs,on", "ecs,off", "compressed,on", "compressed,off" })
    public void testWholeCharacters (String table, String eob) throws Exception
    {
        File dir = new File (m_folder, table + "-" + eob);
        if (!dir.mkdir ())
        {
            throw new IOException ("Unable to create folder " + dir);
        }
        m_lexer = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("wholechars.xcc")),
                                          dir, "WholeLexer", "-lexertable", table, "-eob", eob);

        check ("axb", "ADB:3");
        check ("a\u4e2db", "ADB:3");
        check ("a\ud83d\ude00b", "ADB:4");
        check ("<\ud83d\ude00\ud83d\ude01>", "TWO:<\ud83d\ude00\ud83d\ude01>");
        check ("<x\udbff\udfff>", "TWO:<x\udbff\udfff>");
        // one character that is two chars is not two characters
        check ("<\ud83d\ude00>", "CHAR:<", "FACE:\ud83d\ude00", "CHAR:>");
        check ("<xxx>", "CHAR:<", "CHAR:x", "CHAR:x", "CHAR:x", "CHAR:>");

        check ("\ud83d\ude00\ud83d\ude0e\ud83d\udeb2\ud83d\ude0f",
               "FACE:\ud83d\ude00\ud83d\ude0e\ud83d\udeb2", "CHAR:\ud83d\ude0f");
        check ("\ud83d\ude80\ud83d\ude80", "ROCKET:4");
        check ("\ud83d\udea2\ud83d\udea2", "SHIP:4");
        check ("\ud83d\ude97\ud83d\ude97", "CAR:4");
        check ("=\ud83d\ude97", "ESCAPED:3");
        check ("^x^\ud83d\ude00^\ud83e\udc01^\ud800\udc00^\ud800\udfff",
               "MIXED:^x", "MIXED:^\ud83d\ude00", "MIXED:^\ud83e\udc01", "MIXED:^\ud800\udc00", "MIXED:^\ud800\udfff");
        // the halves of two characters in the set
        check ("^\ud83d\udc01", "CHAR:^", "CHAR:\ud83d\udc01");
        check ("^\ud83e\ude00", "CHAR:^", "CHAR:\ud83e\ude00");
        check ("&\ud83d\ude00", "SPELLED:&\ud83d\ude00");

        check ("~\u0000~\uffff~\ud83d\ude00~\udbff\udfff", "ANY:2", "ANY:2", "ANY:3", "ANY:3");
        check ("$1$\ud83d\ude00", "CHAR:$", "CHAR:1", "NOTALPHA:$\ud83d\ude00");

        check ("q\ud83d\ude00xx", "HEAD:q\ud83d\ude00:3", "CHAR:x", "CHAR:x");
        check ("q1x", "HEAD:q1:2", "CHAR:x");
        check ("zz\ud83d\ude00y", "TAIL:zz:2", "FACE:\ud83d\ude00", "CHAR:y");
        check ("zz1y", "TAIL:zz:2", "CHAR:1", "CHAR:y");

        check ("(\ud83d\ude00ab)(1c)", "START:\ud83d\ude00:ab", "START:1:c");
        check ("{ab\ud83d\ude00}{abc}", "END:ab:\ud83d\ude00", "END:ab:c");
        check ("%ab=\ud83d\ude0012%c=1", "SCAN:ab:\ud83d\ude00:12", "SCAN:c:1:");
        check ("@a\ud83d\ude00b;", "UNTIL:a\ud83d\ude00b");

        check ("\ud801\udc00\ud801\udc28", "NOCASE:\ud801\udc00", "NOCASE:\ud801\udc28");
        check ("#\n\\\\#", "ESCAPES:2", "ESCAPES:3");
        check ("_a_A", "ASCII:_a", "ASCII:_A");
    }

    @Test
    public void testGroupSearch () throws Exception
    {
        m_lexer = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("wholescan.xcc")),
                                          m_folder, "ScanLexer");
        check ("abcyab\ud801\udc01yy\ud801\udc00cyy\ud801\udc00\ud801\udc01y",
               "MARK:c", "MARK:\ud801\udc01", "MARK:c", "MARK:\ud801\udc01");
        check ("%ab=\ud83d\ude0012%c=1", "SCAN:ab:\ud83d\ude00:12", "SCAN:c:1:");
    }

    @Test
    public void testHalves () throws Exception
    {
        m_lexer = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("wholechars.xcc")),
                                          m_folder, "HalfLexer");
        check ("!\ud83d!\ude00", "HALF:2", "HALF:2");
        // half of a pair is not a character, so it is left to the default rule
        check ("~\ud83d", "CHAR:~");
        check ("\ud83dx\ude00y", "CHAR:x", "CHAR:y");
        check ("a\ud83db", "CHAR:a", "CHAR:b");
    }

    @Test
    public void testNoWarningForHalves () throws Exception
    {
        Lexer lexer = Lexer.getLexer (GeneratedCode.parseXml (GeneratedCode.grammar ("wholechars.xcc")), new OptionMap ());
        Assertions.assertNull (lexer.getIncompleteStates ());
    }
}
