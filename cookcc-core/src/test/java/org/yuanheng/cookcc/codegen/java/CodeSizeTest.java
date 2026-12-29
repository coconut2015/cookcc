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
 * @author  Heng Yuan
 */
public class CodeSizeTest
{
    @Test
    public void testSwitchSize ()
    {
        // no gaps
        Assertions.assertEquals (8, CodeSize.getSwitchSize (1, 1));
        Assertions.assertEquals (800, CodeSize.getSwitchSize (100, 100));
        // up to twice as many numbers as labels, the labels are larger
        Assertions.assertEquals (800, CodeSize.getSwitchSize (100, 200));
        Assertions.assertEquals (804, CodeSize.getSwitchSize (100, 201));
        // with large gaps, javac does not use the range
        Assertions.assertEquals (2000, CodeSize.getSwitchSize (100, 500));
        Assertions.assertEquals (2000, CodeSize.getSwitchSize (100, 501));
        Assertions.assertEquals (2000, CodeSize.getSwitchSize (100, 100000));
    }

    /**
     * Each string that is a label of a switch has much more bytecode than other strings.
     */
    @Test
    public void testStringLabels ()
    {
        Assertions.assertEquals (31, CodeSize.estimateCode ("case \"a\":"));
        Assertions.assertEquals (31, CodeSize.estimateCode ("case /* : */ \"a:->\" // :\n :"));
        Assertions.assertEquals (62, CodeSize.estimateCode ("case \"a\": case \"b\":"));
        // case, two strings, the comma, - and >
        Assertions.assertEquals (15 + 44 + 3, CodeSize.estimateCode ("case \"a\", \"b\" ->"));
    }

    @Test
    public void testOtherLabels ()
    {
        Assertions.assertEquals (9, CodeSize.estimateCode ("case 1:"));
        Assertions.assertEquals (9, CodeSize.estimateCode ("case 'a':"));
        Assertions.assertEquals (9, CodeSize.estimateCode ("case A:"));
        Assertions.assertEquals (12, CodeSize.estimateCode ("case -1:"));
        // strings after the label
        Assertions.assertEquals (15, CodeSize.estimateCode ("case 1: a (\"b\");"));
        Assertions.assertEquals (18, CodeSize.estimateCode ("case 1 -> a (\"b\");"));
        Assertions.assertEquals (9, CodeSize.estimateCode ("default: \"a\""));
        // not the word case
        Assertions.assertEquals (6, CodeSize.estimateCode ("cases (\"a\")"));
        Assertions.assertEquals (6, CodeSize.estimateCode ("lowercase (\"a\")"));
        Assertions.assertEquals (6, CodeSize.estimateCode ("\"case\" \"a\""));
        Assertions.assertEquals (3, CodeSize.estimateCode ("/* case */ \"a\""));
    }
}
