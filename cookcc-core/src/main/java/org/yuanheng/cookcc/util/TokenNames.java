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
 * Helpers for the readable names of tokens, which are written as strings after the tokens in the
 * {@code <tokens>} tag and in yacc token declarations.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class TokenNames
{
    private TokenNames ()
    {
    }

    /**
     * Checks that a name can be shown in a one line message.
     *
     * @param   name
     *          the name.
     * @return  the name.
     * @throws  IllegalArgumentException
     *          if the name is blank or has control characters.
     */
    public static String check (String name)
    {
        if (name.trim ().isEmpty ())
        {
            throw new IllegalArgumentException ("the name of a token is empty");
        }
        for (int i = 0; i < name.length (); ++i)
        {
            if (Character.isISOControl (name.charAt (i)))
            {
                throw new IllegalArgumentException ("the name of a token has a control character");
            }
        }
        return name;
    }

    /**
     * Reads a name from its string.
     *
     * @param   text
     *          the name in double quotes.  <code>\"</code> is a double quote and <code>\\</code> is
     *          a backslash.
     * @return  the name.
     * @throws  IllegalArgumentException
     *          if the name has another escape sequence, or cannot be the name of a token.
     */
    public static String unquote (String text)
    {
        StringBuilder buffer = new StringBuilder ();
        int end = text.length () - 1;
        for (int i = 1; i < end; ++i)
        {
            char ch = text.charAt (i);
            if (ch == '\\')
            {
                ++i;
                ch = text.charAt (i);
                if (ch != '"' && ch != '\\')
                {
                    throw new IllegalArgumentException ("unknown escape sequence \\" + ch + " in token name " + text + ", use \\\\ for a backslash");
                }
            }
            buffer.append (ch);
        }
        return check (buffer.toString ());
    }

    /**
     * Writes a name as a string.
     *
     * @param   name
     *          the name.
     * @return  the name in double quotes, which {@link #unquote(String)} can read.
     */
    public static String quote (String name)
    {
        return "\"" + name.replace ("\\", "\\\\").replace ("\"", "\\\"") + "\"";
    }
}
