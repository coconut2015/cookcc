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

import java.util.*;

import javax.lang.model.SourceVersion;

/**
 * Helpers that look into the code of an action.  They only know literals,
 * comments and words, and do not parse the code.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class ActionUtils
{
    private final static List<String> PRIMITIVE_TYPES = Arrays.asList ("boolean", "byte", "char", "short", "int", "long", "float", "double");
    // the words before the name of a class
    private final static List<String> CLASS_WORDS = Arrays.asList ("class", "interface", "enum", "record");

    // the start and the end of a text block of Java 15
    private final static String TEXT_BLOCK = "\"\"\"";

    private final static List<String> PASS_VALUE = Arrays.asList ("$$", "=", "$1", ";");

    private ActionUtils ()
    {
    }

    /**
     * Checks if an action has a return statement with a value.  Those in
     * literals and comments do not count.
     *
     * @param   input
     *          the user action code.
     * @return  true if there is a return that is not followed by a semicolon, or
     *          if that is not known, see {@link #isUnclear}.
     */
    public static boolean returnsValue (String input)
    {
        if (isUnclear (input))
        {
            return true;
        }
        List<String> tokens = getTokens (input);
        for (int i = 0; i + 1 < tokens.size (); ++i)
        {
            if ("return".equals (tokens.get (i)) && !";".equals (tokens.get (i + 1)))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if an action does nothing.
     *
     * @param   input
     *          the user action code.
     * @return  true if there are only spaces and comments.  It is false if that
     *          is not known, see {@link #isUnclear}.
     */
    public static boolean isEmpty (String input)
    {
        return !isUnclear (input) && getTokens (input).isEmpty ();
    }

    /**
     * Checks if all that an action does is <code>$$ = $1;</code>.
     *
     * @param   input
     *          the user action code.
     * @return  true if there is nothing else but spaces and comments.  It is
     *          false if that is not known, see {@link #isUnclear}.
     */
    public static boolean passesValue (String input)
    {
        return !isUnclear (input) && PASS_VALUE.equals (getTokens (input));
    }

    /**
     * Finds the names of the local variables and classes that a piece of code
     * declares.  There can be other names in the result, but none is missing.
     *
     * @param   input
     *          the code, such as that of parserprolog.
     * @return  the names, or null if they are not known, see {@link #isUnclear}.
     */
    public static Set<String> getDeclaredNames (String input)
    {
        if (isUnclear (input))
        {
            return null;
        }
        Set<String> names = new HashSet<String> ();
        List<String> tokens = getTokens (input);
        boolean hasPattern = false;
        for (int i = 1; i + 1 < tokens.size (); ++i)
        {
            String name = tokens.get (i);
            hasPattern |= "instanceof".equals (name);
            if (!Character.isJavaIdentifierStart (name.charAt (0)))
            {
                continue;
            }
            String before = tokens.get (i - 1);
            String after = tokens.get (i + 1);
            // a variable is after its type or another variable, and before its
            // value, the next variable, or the end
            if (CLASS_WORDS.contains (before) || (canEndType (before) && "=;,[:".contains (after)) ||
                (hasPattern && ")&|".contains (after) && isAfterType (tokens, i)))
            {
                names.add (name);
            }
        }
        return names;
    }

    private static boolean canEndType (String token)
    {
        if (Character.isJavaIdentifierStart (token.charAt (0)))
        {
            return !SourceVersion.isKeyword (token) || PRIMITIVE_TYPES.contains (token);
        }
        return ">],".contains (token);
    }

    /**
     * Checks for a type before a variable that has no value of its own, such as
     * that of <code>a instanceof B b</code>.  Unlike in {@link #canEndType}, a
     * comma does not count, and neither does the &gt; of <code>a &gt; b</code>.
     */
    private static boolean isAfterType (List<String> tokens, int index)
    {
        int i = index - 1;
        if (!">".equals (tokens.get (i)))
        {
            return !",".equals (tokens.get (i)) && canEndType (tokens.get (i));
        }
        // find the < of the type arguments
        int depth = 0;
        for (; i >= 0; --i)
        {
            String token = tokens.get (i);
            if (">".equals (token))
            {
                ++depth;
            }
            else if ("<".equals (token))
            {
                if (--depth == 0)
                {
                    return true;
                }
            }
            else if ("(){};=".contains (token))
            {
                return false;
            }
        }
        return false;
    }

    /**
     * Checks if a piece of code has one of the names.
     *
     * @param   input
     *          the code.
     * @param   names
     *          the names.
     * @return  true if it has one, or if that is not known, see {@link #isUnclear}.
     *          Without names, it is false.
     */
    public static boolean hasName (String input, Set<String> names)
    {
        if (names.isEmpty ())
        {
            return false;
        }
        return isUnclear (input) || !Collections.disjoint (getTokens (input), names);
    }

    /**
     * Checks for what can hide a name from this class, but not from javac:
     * Unicode escapes, which can also end a comment or a literal, characters
     * that are not a single char, and those that are not a part of a name.
     */
    private static boolean isUnclear (String input)
    {
        if (input.contains ("\\u"))
        {
            return true;
        }
        for (int i = 0; i < input.length (); ++i)
        {
            char ch = input.charAt (i);
            if (Character.isSurrogate (ch) || Character.isIdentifierIgnorable (ch))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Splits code into words, literals and single characters, without the
     * comments and spaces between them.  A number can be more than one token.
     */
    private static List<String> getTokens (String input)
    {
        List<String> tokens = new ArrayList<String> ();
        int length = input.length ();
        int i = 0;
        while (i < length)
        {
            char ch = input.charAt (i);
            int end = skipText (input, i);
            if (end > i)
            {
                if (ch != '/')
                {
                    tokens.add (input.substring (i, end));
                }
                i = end;
                continue;
            }
            while (end < length && Character.isJavaIdentifierPart (input.charAt (end)))
            {
                ++end;
            }
            end = Math.max (end, i + 1);
            // other characters that look like a space are errors in Java
            if (" \t\f\r\n".indexOf (ch) < 0)
            {
                tokens.add (input.substring (i, end));
            }
            i = end;
        }
        return tokens;
    }

    /**
     * Finds the end of a string literal, a text block, a character literal or a
     * comment.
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
                int end = start;
                while (end < input.length () && input.charAt (end) != '\n' && input.charAt (end) != '\r')
                {
                    ++end;
                }
                return end;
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
        int blockEnd = skipTextBlock (input, start);
        if (blockEnd > start)
        {
            return blockEnd;
        }
        for (int i = start + 1; i < input.length (); ++i)
        {
            char ch = input.charAt (i);
            if (ch == quote)
            {
                return i + 1;
            }
            if (ch == '\n' || ch == '\r')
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

    /**
     * Finds the end of a text block.  Only spaces can be between its first three
     * quotes and the end of their line.
     *
     * @return  the position after it, or start if there is none or it does not end.
     */
    private static int skipTextBlock (String input, int start)
    {
        if (!input.startsWith (TEXT_BLOCK, start))
        {
            return start;
        }
        int i = start + TEXT_BLOCK.length ();
        while (i < input.length () && " \t\f".indexOf (input.charAt (i)) >= 0)
        {
            ++i;
        }
        if (i == input.length () || (input.charAt (i) != '\n' && input.charAt (i) != '\r'))
        {
            return start;
        }
        for (; i < input.length (); ++i)
        {
            if (input.startsWith (TEXT_BLOCK, i))
            {
                return i + TEXT_BLOCK.length ();
            }
            if (input.charAt (i) == '\\')
            {
                ++i;
            }
        }
        return start;
    }
}
