/*
 * Copyright (c) 2008-2026, Heng Yuan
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
package freemarker.core;

import static freemarker.core.TemplateTestHelper.*;

import java.util.Arrays;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * @author  Heng Yuan
 */
public class JavaStringBITest
{
    /** The maximum UTF-8 length of one string constant in a class file is 65535; CookCC splits at 16383. */
    private static final int MAX_LEN = 16383;

    private static String javaString (Object array) throws Exception
    {
        return render ("${a?javastring()}", model ("a", array));
    }

    private static String repeat (String s, int count)
    {
        StringBuilder builder = new StringBuilder ();
        for (int i = 0; i < count; ++i)
            builder.append (s);
        return builder.toString ();
    }

    @Test
    public void testAsciiUsesOctal () throws Exception
    {
        Assertions.assertEquals ("(\"\\000\\012\\015\\042\\101\\177\").toCharArray ()",
                             javaString (new int[]{ 0, '\n', '\r', '"', 'A', 127 }));
    }

    @Test
    public void testNonAsciiUsesUnicodeEscape () throws Exception
    {
        Assertions.assertEquals ("(\"\\u0080\\u07ff\\u1234\\uffff\").toCharArray ()",
                             javaString (new int[]{ 0x80, 0x7ff, 0x1234, 0xffff }));
    }

    @Test
    public void testValuesAreTruncatedToChar () throws Exception
    {
        // Values go through shortValue () & 0xffff.
        Assertions.assertEquals ("(\"\\uffff\\000\\001\").toCharArray ()",
                             javaString (new int[]{ -1, 0x10000, 0x10001 }));
    }

    @Test
    public void testShortArray () throws Exception
    {
        Assertions.assertEquals ("(\"\\001\\uffff\").toCharArray ()", javaString (new short[]{ 1, -1 }));
    }

    @Test
    public void testEmptyArray () throws Exception
    {
        Assertions.assertEquals ("(\"\").toCharArray ()", javaString (new int[0]));
    }

    @Test
    public void testLongAsciiStringIsSplit () throws Exception
    {
        int[] array = new int[MAX_LEN + 1];
        Arrays.fill (array, 'a');
        String expected = "(\"" + repeat ("\\141", MAX_LEN) + "\".toString () + \"\\141\".toString ()).toCharArray ()";
        Assertions.assertEquals (expected, javaString (array));
    }

    @Test
    public void testAsciiStringAtLimitIsNotSplit () throws Exception
    {
        int[] array = new int[MAX_LEN];
        Arrays.fill (array, 'a');
        Assertions.assertFalse (javaString (array).contains (".toString ()"));
    }

    @Test
    public void testSplitCountsUtf8Length () throws Exception
    {
        // 0x80 takes 2 bytes in UTF-8: 8191 of them is 16382 bytes, which fits.
        int[] array = new int[MAX_LEN / 2];
        Arrays.fill (array, 0x80);
        Assertions.assertFalse (javaString (array).contains (".toString ()"));

        // One more makes 16384 bytes, so the last character starts a new piece.
        array = new int[MAX_LEN / 2 + 1];
        Arrays.fill (array, 0x80);
        Assertions.assertTrue (javaString (array).endsWith ("\".toString () + \"\\u0080\".toString ()).toCharArray ()"));

        // 0x800 takes 3 bytes: 5461 of them is 16383 bytes, which fits.
        array = new int[MAX_LEN / 3];
        Arrays.fill (array, 0x800);
        Assertions.assertFalse (javaString (array).contains (".toString ()"));

        array = new int[MAX_LEN / 3 + 1];
        Arrays.fill (array, 0x800);
        Assertions.assertTrue (javaString (array).endsWith ("\".toString () + \"\\u0800\".toString ()).toCharArray ()"));
    }

    @Test
    public void testPiecesAreNotOneConstant () throws Exception
    {
        // A row of a full table for a Unicode lexer has 65537 entries, which is
        // more than one class file constant can hold.  The pieces must not be
        // plain literals, or javac folds them back into one constant.
        int[] array = new int[65537];
        Arrays.fill (array, 1);
        String expr = javaString (array);
        Assertions.assertTrue (expr.startsWith ("(\"\\001"));
        Assertions.assertFalse (expr.contains ("\" + \""));
        Assertions.assertEquals (5, expr.split ("\\.toString \\(\\)", -1).length - 1);
    }

    @Test
    public void testRejectsNonArray () throws Exception
    {
        assertContains ("array", renderError ("${s?javastring()}", model ("s", "abc")));
    }
}
