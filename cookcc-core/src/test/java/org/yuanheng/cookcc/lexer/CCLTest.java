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
package org.yuanheng.cookcc.lexer;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import org.yuanheng.cookcc.exception.EscapeSequenceException;

/**
 * @author  Heng Yuan
 */
public class CCLTest
{
    @Test
    public void escTest () throws EscapeSequenceException
    {
        Assertions.assertEquals ('\007', CCL.esc ("\\abc", new int[]{ 0 }));
        Assertions.assertEquals ('\b', CCL.esc ("\\bc", new int[]{ 0 }));

        Assertions.assertEquals ('\1', CCL.esc ("\\1", new int[]{ 0 }));
        Assertions.assertEquals ('\12', CCL.esc ("\\12", new int[]{ 0 }));
        Assertions.assertEquals ('\123', CCL.esc ("\\123", new int[]{ 0 }));
        Assertions.assertEquals ('\123', CCL.esc ("\\1234", new int[]{ 0 }));
        Assertions.assertEquals ('\123', CCL.esc ("\\123]", new int[]{ 0 }));

        Assertions.assertEquals ('\b', CCL.esc ("\b", new int[]{ 0 }));

        Assertions.assertEquals (1, CCL.esc ("\\x1", new int[]{ 0 }));
        Assertions.assertEquals (18, CCL.esc ("\\x12", new int[]{ 0 }));

        Assertions.assertEquals ('\u655f', CCL.esc ("\\u655f", new int[]{ 0 }));
        Assertions.assertEquals ('\u1234', CCL.esc ("\\u12345", new int[]{ 0 }));
        Assertions.assertEquals ('\u1234', CCL.esc ("\\u1234]", new int[]{ 0 }));
    }

    @Test
    public void testCCL () throws Exception
    {
        CCL ccl = CCL.getByteCCL ();
        Assertions.assertEquals ("[x]", ccl.toString (ccl.parseCCL ("[x]")));
        Assertions.assertEquals ("[Zabj-o]", ccl.toString (ccl.parseCCL ("[abj-oZ]")));
        Assertions.assertEquals ("[^A-Z]", ccl.toString (ccl.parseCCL ("[^A-Z]")));
        Assertions.assertEquals ("[^\\nA-Z]", ccl.toString (ccl.parseCCL ("[^A-Z\\n]")));
    }

    private static void checkRange (String expected, int first, int last)
    {
        CCL ccl = CCL.getCharacterCCL ();
        boolean[] chars = ccl.EMPTY.clone ();
        for (int i = first; i <= last; ++i)
        {
            chars[i] = true;
        }
        Assertions.assertEquals (expected, ccl.toString (chars));
    }

    @Test
    public void testWholeCharacters ()
    {
        checkRange ("[\\u{1f600}]", 0x1f600, 0x1f600);
        checkRange ("[\\u{1f600}\\u{1f601}]", 0x1f600, 0x1f601);
        checkRange ("[\\u{1f600}-\\u{1f64f}]", 0x1f600, 0x1f64f);
        checkRange ("[\\u{10fffe}\\u{10ffff}]", 0x10fffe, 0x10ffff);
        checkRange ("[\\ud83d]", 0xd83d, 0xd83d);
        checkRange ("[\\ud800-\\udfff]", 0xd800, 0xdfff);
        Assertions.assertNull (CCL.getCharacterCCL ().getPosixCCL ("[:^none:]", false));
    }
}
