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

/**
 * Helpers that look into the code of an action.  They only know literals,
 * comments and words, and do not parse the code.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class ActionUtils
{
    private ActionUtils ()
    {
    }

    /**
     * Checks if an action has a return statement with a value.  Those in
     * literals and comments do not count.
     *
     * @param   input
     *          the user action code.
     * @return  true if there is a return that is not followed by a semicolon.
     */
    public static boolean returnsValue (String input)
    {
        int length = input.length ();
        int i = 0;
        // whether the last word was a return
        boolean found = false;
        while (i < length)
        {
            int end = skipText (input, i);
            char ch = input.charAt (i);
            if (end > i && ch == '/')
            {
                // a comment can be between the return and the value
                i = end;
                continue;
            }
            if (Character.isWhitespace (ch))
            {
                ++i;
                continue;
            }
            if (found && ch != ';')
            {
                return true;
            }
            found = false;
            if (end == i)
            {
                while (end < length && Character.isJavaIdentifierPart (input.charAt (end)))
                {
                    ++end;
                }
                found = input.substring (i, end).equals ("return");
                end = Math.max (end, i + 1);
            }
            i = end;
        }
        return false;
    }

    /**
     * Finds the end of a string literal, a character literal or a comment.
     *
     * @param   input
     *          the action code.
     * @param   start
     *          where the literal or comment could start.
     * @return  the position after it, or start if there is none.  A literal
     *          that does not end on its line and a comment that does not end
     *          are none.
     */
    public static int skipText (String input, int start)
    {
        char quote = input.charAt (start);
        if (quote == '/')
        {
            if (input.startsWith ("//", start))
            {
                int end = input.indexOf ('\n', start);
                return end < 0 ? input.length () : end;
            }
            if (input.startsWith ("/*", start))
            {
                int end = input.indexOf ("*/", start + 2);
                return end < 0 ? start : end + 2;
            }
            return start;
        }
        if (quote != '"' && quote != '\'')
        {
            return start;
        }
        for (int i = start + 1; i < input.length (); ++i)
        {
            char ch = input.charAt (i);
            if (ch == quote)
            {
                return i + 1;
            }
            if (ch == '\n')
            {
                break;
            }
            if (ch == '\\')
            {
                ++i;
            }
        }
        return start;
    }
}
