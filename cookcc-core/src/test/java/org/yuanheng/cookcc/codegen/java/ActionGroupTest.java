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
package org.yuanheng.cookcc.codegen.java;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests the estimated size of an action.  LargeParserTest tests the groups.
 *
 * @author  Heng Yuan
 */
public class ActionGroupTest
{
    @Test
    public void testEstimate ()
    {
        Assertions.assertEquals (0, ActionGroup.estimate (""));
        Assertions.assertEquals (0, ActionGroup.estimate (" \t\n;"));
        // return, 0
        Assertions.assertEquals (6, ActionGroup.estimate ("return 0;"));
        // $$, =, $1
        Assertions.assertEquals (27, ActionGroup.estimate ("$$ = $1;"));
        // out, add, the string
        Assertions.assertEquals (9, ActionGroup.estimate ("out.add (\"a + b, c $1\");"));
        // a, +, b
        Assertions.assertEquals (16, ActionGroup.estimate ("a+b"));
    }

    @Test
    public void testComments ()
    {
        Assertions.assertEquals (0, ActionGroup.estimate ("/* $1 + $2 */ // f (a, b)"));
        Assertions.assertEquals (6, ActionGroup.estimate ("a /* b */ c"));
        // a comment or a string that does not end is code
        Assertions.assertTrue (ActionGroup.estimate ("/* a") > 0);
        Assertions.assertTrue (ActionGroup.estimate ("\"a") > 0);
        Assertions.assertTrue (ActionGroup.estimate ("/") > 0);
    }
}
