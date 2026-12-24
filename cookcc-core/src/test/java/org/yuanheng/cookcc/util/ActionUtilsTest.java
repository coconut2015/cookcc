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
package org.yuanheng.cookcc.util;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * @author  Heng Yuan
 */
public class ActionUtilsTest
{
    @Test
    public void testReturnsValue ()
    {
        String[] values = { "return 0;", "return(0);", "a (); return\n1;", "if (a) return -1; b ();", "{return $1;}", "return /* ; */ 5;",
                            "return // ;\n5;", "return \"a\";", "return 'a';", "return; return 1;", "return /5;" };
        for (String action : values)
        {
            Assertions.assertTrue (ActionUtils.returnsValue (action), action);
        }
        String[] others = { "", "return", "return;", "return ;", "return /* 1 */ ;", "return // 1\n;", "// return 1;", "/* return 1; */ return;",
                            "a (\"return 1;\");", "returns 1;", "a.return1 (2);", "_return (1);", "$$ = $1;", "a = '\"'; // return 1;", "a = b / c;" };
        for (String action : others)
        {
            Assertions.assertFalse (ActionUtils.returnsValue (action), action);
        }
    }

    private static void checkSkip (int expected, String code)
    {
        Assertions.assertEquals (expected, ActionUtils.skipText (code, 0), code);
    }

    @Test
    public void testSkipText ()
    {
        checkSkip (3, "\"a\" b");
        checkSkip (6, "\"\\\"bc\" d");
        checkSkip (4, "'\\''+");
        checkSkip (4, "// a\nb");
        checkSkip (4, "// a");
        checkSkip (7, "/* a */ b");
        Assertions.assertEquals (5, ActionUtils.skipText ("a \"b\" c", 2));
    }

    /**
     * What is not a literal or comment, or does not end, is not skipped.
     */
    @Test
    public void testNoText ()
    {
        for (String code : new String[] { "a \"b\"", " // a", "/ 2", "/", "/* a", "/*/", "\"a", "\"a\n\"", "'", "\"a\\" })
        {
            checkSkip (0, code);
        }
    }
}
