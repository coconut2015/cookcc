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
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests trailing context where neither the pattern nor the trailing context
 * has a fixed length (grammars/trailsplit.xcc).
 *
 * @author  Heng Yuan
 */
public class TrailSplitTest
{
    @TempDir
    public File m_folder;

    private GeneratedCode m_lexer;

    private void check (String input, String... tokens) throws Exception
    {
        Assertions.assertEquals (list (tokens), m_lexer.newInstance ().lex (input), input);
    }

    @ParameterizedTest
    @CsvSource ({ "ecs,on,byte", "ecs,off,byte", "compressed,on,byte", "compressed,off,byte", "full,off,byte",
                  "ecs,on,unicode", "ecs,off,unicode", "compressed,on,unicode", "full,on,byte" })
    public void testTrailSplit (String table, String eob, String mode) throws Exception
    {
        File dir = new File (m_folder, table + "-" + eob + "-" + mode);
        if (!dir.mkdir ())
        {
            throw new IOException ("Unable to create folder " + dir);
        }
        String[] options = mode.equals ("unicode") ?
            new String[] { "-lexertable", table, "-eob", eob, "-unicode" } :
            new String[] { "-lexertable", table, "-eob", eob };
        m_lexer = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("trailsplit.xcc")),
                                          dir, "TrailLexer", options);

        // the longest r whose rest matches s
        check ("zxxxyy", "HEAD:zxx", "TAIL:xyy");
        check ("zx zxy", "HEAD:z", "TAIL:x", "HEAD:z", "TAIL:xy");
        check ("abc12: ab:", "NAME:abc", "CHAR:1", "CHAR:2", "CHAR::", "NAME:ab", "CHAR::");
        check ("key a=b = 42\n", "KEY:key a=b ", "CHAR:=", "CHAR:4", "CHAR:2");
        check ("qQqQ!", "NOCASE:qQqQ", "CHAR:!");
        check ("#abc123456;", "GROUP:#abc123456:abc", "CHAR:;");
        check ("freeze! xex!", "E:freeze", "CHAR:!", "E:xe", "TAIL:x", "CHAR:!");

        // no match when the trailing context is missing
        check ("z zy", "CHAR:z", "CHAR:z", "CHAR:y");
        check ("abc12", "CHAR:a", "CHAR:b", "CHAR:c", "CHAR:1", "CHAR:2");
        check ("qq", "CHAR:q", "CHAR:q");
        check ("freeze", "CHAR:f", "CHAR:r", "CHAR:e", "CHAR:e", "CHAR:z", "CHAR:e");
        // $ needs the end of a line
        check ("a=1x\n", "CHAR:a", "CHAR:=", "CHAR:1", "TAIL:x");
        check ("a=1", "CHAR:a", "CHAR:=", "CHAR:1");
        // empty parts
        check ("#abc;", "GROUP:#abc:abc", "CHAR:;");
        check ("zx", "HEAD:z", "TAIL:x");
        // a match longer than the buffer
        StringBuilder text = new StringBuilder ("z");
        for (int i = 0; i < 10000; ++i)
        {
            text.append ('x');
        }
        String head = text.substring (0, text.length () - 1);
        check (text.append ("yy").toString (), "HEAD:" + head, "TAIL:xyy");
    }

    /**
     * A pattern that only matches the empty string, with trailing context
     * that has no fixed length.  The action changes the state, since the next
     * match would be at the same place.  yyText () returns null for no text.
     */
    @ParameterizedTest
    @CsvSource ({ "-nogenerated,a{0}", "-unicode,a{0}", "-nogenerated,.{0}", "-unicode,.{0}", "-unicode,([^a]|bc){0}" })
    public void testEmptyHead (String option, String head) throws Exception
    {
        File file = new File (m_folder, "emptyhead.xcc");
        String grammar = "<cookcc><lexer>" +
                         "<rule><pattern>" + head + "/b+</pattern><action>out.add (\"EMPTY:\" + yyText ()); begin (B);</action></rule>" +
                         "<rule state=\"B\"><pattern>b+</pattern><action>out.add (\"B:\" + yyText ()); begin (INITIAL);</action></rule>" +
                         "<rule state=\"INITIAL, B\"><pattern>.|\\n</pattern><action>out.add (\"CHAR:\" + yyText ());</action></rule>" +
                         "<rule state=\"INITIAL, B\"><pattern>&lt;&lt;EOF>></pattern><action>return 0;</action></rule></lexer>" +
                         "<code>public java.util.List&lt;String&gt; out = new java.util.ArrayList&lt;String&gt; ();</code></cookcc>";
        Files.write (file.toPath (), grammar.getBytes ("UTF-8"));
        m_lexer = GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "EmptyHeadLexer", option);
        check ("bbbc", "EMPTY:null", "B:bbb", "CHAR:c");
        check ("cb", "CHAR:c", "EMPTY:null", "B:b");
        check ("c", "CHAR:c");
    }
}
