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

import org.yuanheng.cookcc.util.ActionUtils;

/**
 * Estimates the size of bytecode, for dividing actions between methods.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 * @see     LexerActions
 * @see     ParserActions
 */
class CodeSize
{
    /** The largest estimated size of the actions in a method of their own. */
    final static int MAX_GROUP = 5000;
    /** The size of the jump after an action that is not in yyLex () or yyParse (). */
    final static int JUMP = 3;
    // A string after case has up to 31 bytes: javac finds it by its hash code, calls
    // equals () and then uses a second switch.  9 are for the word, the string and the
    // colon.
    private final static int CASE_STRING = 22;

    private CodeSize ()
    {
    }

    /**
     * Gets the largest size of the labels of a switch.
     *
     * @param   count
     *          the number of labels.
     * @param   range
     *          the number of values from the first label to the last one.
     * @return  the number of bytes.
     */
    static int getSwitchSize (int count, int range)
    {
        // Each label has 8 bytes, or each number in the range has 4.  javac never uses
        // the range if it has more than 20 bytes for each label.
        return Math.max (8 * count, Math.min (4 * range, 20 * count));
    }

    /**
     * Estimates the size of the bytecode of a piece of Java code.  In a switch
     * on a string, it only knows the labels that are literals.
     *
     * @param   code
     *          the code, without values such as $1.
     * @return  the estimated number of bytes.
     */
    static int estimateCode (String code)
    {
        int size = 0;
        // between the word case and the : or -> after its labels
        boolean isLabel = false;
        int i = 0;
        while (i < code.length ())
        {
            int end = ActionUtils.skipText (code, i);
            char ch = code.charAt (i);
            if (end > i)
            {
                // a comment has no code
                size += ch == '/' ? 0 : isLabel && ch == '"' ? 3 + CASE_STRING : 3;
                i = end;
            }
            else if (Character.isJavaIdentifierPart (ch))
            {
                // loading a variable, reading a field and calling a method
                // take 1 to 3 bytes
                int start = i;
                while (i < code.length () && Character.isJavaIdentifierPart (code.charAt (i)))
                {
                    ++i;
                }
                isLabel |= "case".equals (code.substring (start, i));
                size += 3;
            }
            else
            {
                // + can append to a string, and a comma can store an element of
                // an array
                size += ch == '+' ? 10 : " \t\r\n.(){}[];".indexOf (ch) >= 0 ? 0 : 3;
                isLabel &= ch != ':' && !code.startsWith ("->", i);
                ++i;
            }
        }
        return size;
    }
}
