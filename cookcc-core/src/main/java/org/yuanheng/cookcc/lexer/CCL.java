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

import java.util.HashMap;

import org.yuanheng.cookcc.exception.CCLException;
import org.yuanheng.cookcc.exception.EscapeSequenceException;
import org.yuanheng.cookcc.exception.LexerException;

/**
 * @author  Heng Yuan
 */
public class CCL
{
    public static CCL getByteCCL ()
    {
        return ByteCCL.s_instance;
    }

    public static CCL getCharacterCCL ()
    {
        return CharacterCCL.s_instance;
    }

    /* 0 to max, then add <<EOF>> as a token */
    public final int MAX_SYMBOL;
    public final int EOF;

    /**
     * The number of characters.  A Unicode lexer reads <code>char</code>s, so
     * its symbols end at U+FFFF, but the sets have the characters up to
     * U+10FFFF.  {@link NFAFactory} turns the ones above U+FFFF into surrogate
     * pairs.
     */
    public final int CHAR_COUNT;

    public final boolean[] EMPTY;
    public final boolean[] ANY;
    public final boolean[] ALL;

    public final boolean[] LOWER;
    public final boolean[] UPPER;
    public final boolean[] ASCII;
    public final boolean[] ALPHA;
    public final boolean[] DIGIT;
    public final boolean[] ALNUM;
    public final boolean[] PUNCT;
    public final boolean[] GRAPH;
    public final boolean[] PRINT;
    public final boolean[] BLANK;
    public final boolean[] CNTRL;
    public final boolean[] XDIGIT;
    public final boolean[] SPACE;

    public final boolean[] WORD;    // this one is non-standard

    private final HashMap<String, boolean[]> m_posixCCL;

    CCL (int maxSymbol, int maxChar)
    {
        MAX_SYMBOL = maxSymbol + 1;
        EOF = MAX_SYMBOL;
        CHAR_COUNT = maxChar + 1;

        EMPTY = new boolean[CHAR_COUNT + 1];
        ALL = negate (EMPTY.clone ());

        ANY = parseCCL ("[^\\n]");

        LOWER = parseCCL ("[a-z]");
        UPPER = parseCCL ("[A-Z]");
        ASCII = parseCCL ("[\\x0-\\x7f]");
        ALPHA = parseCCL ("[A-Za-z]");
        DIGIT = parseCCL ("[0-9]");
        ALNUM = parseCCL ("[A-Za-z0-9]");
        PUNCT = parseCCL ("[!\"#$%&'()*+,\\-./:;<=>?@\\[\\\\\\]^_`{|}~]");
        GRAPH = merge (ALNUM.clone (), PUNCT);
        PRINT = GRAPH;
        BLANK = parseCCL ("[ \t]");
        CNTRL = parseCCL ("[\\x0-\\x1f\\x7f]");
        XDIGIT = parseCCL ("[0-9a-fA-F]");
        SPACE = parseCCL ("[ \\t\\n\\x0B\\f\\r]");
        WORD = parseCCL ("[a-zA-Z0-9_]");

        m_posixCCL = new HashMap<String, boolean[]> ();
        m_posixCCL.put ("[:lower:]", LOWER);
        m_posixCCL.put ("[:upper:]", UPPER);
        m_posixCCL.put ("[:ascii:]", ASCII);
        m_posixCCL.put ("[:alpha:]", ALPHA);
        m_posixCCL.put ("[:digit:]", DIGIT);
        m_posixCCL.put ("[:alnum:]", ALNUM);
        m_posixCCL.put ("[:punct:]", PUNCT);
        m_posixCCL.put ("[:graph:]", GRAPH);
        m_posixCCL.put ("[:print:]", PRINT);
        m_posixCCL.put ("[:blank:]", BLANK);
        m_posixCCL.put ("[:cntrl:]", CNTRL);
        m_posixCCL.put ("[:xdigit:]", XDIGIT);
        m_posixCCL.put ("[:space:]", SPACE);
        m_posixCCL.put ("[:word:]", WORD);
    }

    public boolean[] getPosixCCL (String name)
    {
        if (name.startsWith ("[:^"))
        {
            boolean[] ccl = m_posixCCL.get ("[:" + name.substring (3));
            return ccl == null ? null : subtract (ANY.clone (), ccl);
        }
        return m_posixCCL.get (name);
    }

    /**
     * Parses an octal escape sequence such as <code>\101</code>.
     *
     * @param   text            the escape sequence: a backslash followed by 1 to 3 digits
     * @param   lineNumber      the line number of the pattern, for the error message
     * @param   pattern         the pattern, for the error message
     * @return  the character value
     * @throws  LexerException  if a digit is 8 or 9
     */
    static int parseOct (String text, long lineNumber, String pattern)
    {
        int value = 0;
        for (int i = 1; i < text.length (); ++i)
        {
            char ch = text.charAt (i);
            if (ch > '7')
            {
                throw new LexerException (lineNumber, pattern, "Invalid octal escape sequence " + text + ".");
            }
            value = value * 8 + (ch - '0');
        }
        return value;
    }

    /**
     * Compute the escape sequence character.
     *
     * @param   input                   input char array
     * @param   currentPos              an array size 1 of the current position to be scanned.  New
     *                                  position after scan is stored back into this array.
     * @return  the character scanned, or -1 on error (end of input etc).  pos
     *          also stores the scanned position.
     * @throws  EscapeSequenceException when the input has invalid format or is empty
     */
    public static char esc (String input, int[] currentPos) throws EscapeSequenceException
    {
        int start = currentPos[0];    // remember the original position for error reporting
        int pos = currentPos[0];
        if (input.charAt (pos) != '\\')
        {
            ++currentPos[0];
            return input.charAt (pos);    // not a escape code
        }
        else
        {
            ++pos;                    // skip '\\'
            if (pos >= input.length ())
                throw new EscapeSequenceException ("\\");
            char ch = input.charAt (pos++);
            currentPos[0] = pos;
            switch (ch)
            {
                case 'b':
                case 'B':
                    return '\b';
                case 'f':
                case 'F':
                    return '\f';
                case 'n':
                case 'N':
                    return '\n';
                case 'r':
                case 'R':
                    return '\r';
                case 's':
                case 'S':
                    return ' ';
                case 't':
                case 'T':
                    return '\t';
                case 'e':
                case 'E':
                    return '\033';
                case 'x':
                {
                    int rval = 0;

                    if (pos >= input.length ())
                        throw new EscapeSequenceException (input.substring (start));
                    ch = input.charAt (pos++);
                    if ('0' <= ch && ch <= '9')
                        rval = ch - '0';
                    else if ('a' <= ch && ch <= 'f')
                        rval = ch - 'a' + 10;
                    else if ('A' <= ch && ch <= 'F')
                        rval = ch - 'A' + 10;
                    else
                        throw new EscapeSequenceException (input.substring (start));

                    if (pos >= input.length ())
                    {
                        currentPos[0] = pos;
                        return (char)rval;
                    }

                    ch = input.charAt (pos++);
                    if ('0' <= ch && ch <= '9')
                        rval = (rval << 4) + ch - '0';
                    else if ('a' <= ch && ch <= 'f')
                        rval = (rval << 4) + ch - 'a' + 10;
                    else if ('A' <= ch && ch <= 'F')
                        rval = (rval << 4) + ch - 'A' + 10;

                    currentPos[0] = pos;
                    return (char)rval;
                }

                case 'u':
                {
                    int rval = 0;

                    if (pos >= input.length ())
                        throw new EscapeSequenceException (input.substring (start));
                    ch = input.charAt (pos++);
                    if ('0' <= ch && ch <= '9')
                        rval = ch - '0';
                    else if ('a' <= ch && ch <= 'f')
                        rval = ch - 'a' + 10;
                    else if ('A' <= ch && ch <= 'F')
                        rval = ch - 'A' + 10;
                    else
                        throw new EscapeSequenceException (input.substring (start));

                    for (int i = 0; i < 3; ++i)
                    {
                        if (pos >= input.length ())
                        {
                            currentPos[0] = pos;
                            return (char)rval;
                        }

                        ch = input.charAt (pos++);
                        if ('0' <= ch && ch <= '9')
                            rval = (rval << 4) + ch - '0';
                        else if ('a' <= ch && ch <= 'f')
                            rval = (rval << 4) + ch - 'a' + 10;
                        else if ('A' <= ch && ch <= 'F')
                            rval = (rval << 4) + ch - 'A' + 10;
                        else
                            break;
                    }
                    currentPos[0] = pos;
                    return (char)rval;
                }

                default:
                {
                    if (ch < '0' || ch > '7')
                    {
                        currentPos[0] = pos;
                        return ch;
                    }
                    else
                    {
                        int rval = ch - '0';

                        if (pos >= input.length ())
                        {
                            currentPos[0] = pos;
                            return (char)rval;
                        }

                        ch = input.charAt (pos++);
                        if ('0' <= ch && ch <= '7')
                            rval = (rval << 3) + ch - '0';
                        else
                        {
                            currentPos[0] = pos;
                            return (char)rval;
                        }

                        if (pos >= input.length ())
                        {
                            currentPos[0] = pos;
                            return (char)rval;
                        }

                        ch = input.charAt (pos++);
                        if ('0' <= ch && ch <= '7')
                            rval = (rval << 3) + ch - '0';
                        currentPos[0] = pos;
                        return (char)rval;
                    }
                }
            }
        }
    }

    public boolean[] parseCCL (String input) throws CCLException
    {
        int[] escPos = new int[1];
        int pos = 0;

        boolean[] map = new boolean[CHAR_COUNT + 1];

        pos++;                        // skip past the [
        boolean negative = input.charAt (pos) == '^';
        if (negative)                // check for negative
            pos++;

        int start = pos;            // mark the start

        try
        {
            char first = '\0';
            char ch;
            while (pos < input.length () && (ch = input.charAt (pos)) != ']')
            {
                if (ch != '-')            // potentially the first side of a range
                {
                    escPos[0] = pos;
                    first = esc (input, escPos);    // check escape sequence
                    map[first] = true;
                    pos = escPos[0];
                }
                else if (pos == start)    // leading '-'
                {
                    map['-'] = true;
                    ++pos;
                }
                else                    // now we have a range
                {
                    char last;
                    ++pos;                // skip '-'
                    escPos[0] = pos;
                    last = esc (input, escPos);    // check escape sequence
                    pos = escPos[0];
                    if (last < first)
                    {
                        char tmp = last;
                        last = first;
                        first = tmp;
                    }
                    for (int i = first; i <= last; ++i)
                        map[i] = true;
                }
            }
        }
        catch (Exception ex)
        {
            throw new CCLException (input, ex);
        }

        if (input.charAt (pos) != ']')
            throw new CCLException (input);            // give error

        if (negative)
            negate (map);

        return map;
    }

    public static boolean[] merge (boolean[] c1, boolean[] c2)
    {
        for (int i = 0; i < c1.length; ++i)
            c1[i] |= c2[i];
        return c1;
    }

    public static boolean[] subtract (boolean[] c1, boolean[] c2)
    {
        for (int i = 0; i < c1.length; ++i)
            c1[i] &= !c2[i];
        return c1;
    }

    /**
     * Changes a set to the characters that are not in it.  The halves of
     * surrogate pairs are not characters, so the new set has none of them.
     *
     * @param   c   the set.
     * @return  the same set.
     */
    public static boolean[] negate (boolean[] c)
    {
        for (int i = 0; i < (c.length - 1); ++i)    // does not count EOF
            c[i] = !c[i] && !isSurrogate (i);
        return c;
    }

    /**
     * Checks if a value is half of a surrogate pair.
     *
     * @param   ch  the value.
     * @return  true if it is from U+D800 to U+DFFF.
     */
    static boolean isSurrogate (int ch)
    {
        return ch >= Character.MIN_SURROGATE && ch <= Character.MAX_SURROGATE;
    }

    static String toString (int c)
    {
        int j = -1;
        switch (c)
        {
            case 0:
                j = '0';
                break;
            case '\b':
                j = 'b';
                break;
            case '\f':
                j = 'f';
                break;
            case '\t':
                j = 't';
                break;
            case '\n':
                j = 'n';
                break;
            case '\r':
                j = 'r';
                break;
            case ' ':
                j = 's';
                break;
            case '"':
            case '\'':
            case '\\':
            case '-':
            case '[':
            case ']':
                j = c;
                break;
        }

        if (j > 0)
            return "\\" + (char)j;

        if (c >= 32 && c < 127)
            return Character.toString ((char)c);

        if (c > Character.MAX_VALUE)
            return "\\u{" + Integer.toHexString (c) + "}";

        return "\\u" + Integer.toHexString (c);
    }

    private String printCCL (boolean[] ccl)
    {
        String s = "";
        int cont = 0;
        int i;

        for (i = 0; i < ccl.length - 1; i++)    // don't count EOF
        {
            if (ccl[i])
            {
                if (cont == 0)
                    s += toString (i);
                ++cont;
            }
            else
            {
                if (cont == 2)
                    s += toString (i - 1);
                else if (cont > 2)
                {
                    s += '-';
                    s += toString (i - 1);
                }
                cont = 0;
            }
        }
        if (cont == 2)
            s += toString (i - 1);
        else if (cont > 2)
        {
            s += '-';
            s += toString (i - 1);
        }
        return s;
    }

    /**
     * Convert a CCL map to a string representation for debugging purpose.
     *
     * @param   ccl the character class map to be converted.
     * @return  the string representation of the character class.
     */
    public String toString (boolean[] ccl)
    {
        if (ccl == ANY)
            return ".";
        if (ccl == ALL)
            return "ALL";

        boolean[] neg = negate (ccl.clone ());
        String s1 = printCCL (ccl);
        String s2 = printCCL (neg);

        // [^...] cannot have the halves of surrogate pairs
        boolean surrogate = false;
        for (int i = Character.MIN_SURROGATE; i <= Character.MAX_SURROGATE && i < ccl.length - 1; ++i)
        {
            surrogate |= ccl[i];
        }

        if (surrogate || s1.length () < s2.length ())
            return "[" + s1 + "]";
        else
        {
            if (s2.length () == 0)
            {
                return "(.|\\n)";
            }
            else if (s2.equals ("\\n"))
            {
                return ".";
            }
            return "[^" + s2 + "]";
        }
    }
}
