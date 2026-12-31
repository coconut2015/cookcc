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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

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

    /**
     * Gets the character sets of a lexer that matches UTF-8 bytes.  Its
     * symbols are the bytes, and its sets have whole characters, which
     * {@link NFAFactory} turns into bytes.
     *
     * @return  the character sets.
     */
    public static CCL getUtf8CCL ()
    {
        return Utf8CCL.s_instance;
    }

    /** The number of characters with one byte in UTF-8. */
    final static int UTF8_SINGLE = 0x80;
    /** The number of characters with up to two bytes in UTF-8. */
    final static int UTF8_DOUBLE = 0x800;

    /* 0 to max, then add <<EOF>> as a token */
    public final int MAX_SYMBOL;
    public final int EOF;

    /**
     * The number of characters.  A Unicode lexer reads <code>char</code>s, so
     * its symbols end at U+FFFF, but the sets have the characters up to
     * U+10FFFF.  {@link NFAFactory} turns the ones above U+FFFF into surrogate
     * pairs.  A UTF-8 lexer has the same characters, and its symbols are bytes.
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

    /** characters with case partners, grouped by their case folding keys; built when first needed */
    private volatile Map<Integer, int[]> m_foldGroups;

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
        PRINT = merge (GRAPH.clone (), parseCCL ("[ ]"));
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

    /**
     * Gets the characters of a POSIX class, such as <code>[:alpha:]</code>, or
     * of a negated one, such as <code>[:^alpha:]</code>.
     *
     * @param   name
     *          the class, with its brackets and colons.
     * @param   nocase
     *          whether the pattern ignores case.  The set then has both cases of each letter, or neither.
     * @return  a new set, which the caller can change, or null if there is no such class.
     */
    boolean[] getPosixCCL (String name, boolean nocase)
    {
        boolean negative = name.startsWith ("[:^");
        boolean[] ccl = m_posixCCL.get (negative ? "[:" + name.substring (3) : name);
        return ccl == null ? null : copy (ccl, nocase, negative);
    }

    /**
     * Gets the characters of a class escape: <code>\d</code>, <code>\s</code>,
     * <code>\w</code>, or the upper case form, which is all other characters.
     *
     * @param   text
     *          the escape sequence: a backslash followed by the letter
     * @param   nocase
     *          whether the pattern ignores case.  The set then has both cases of each letter, or neither.
     * @return  a new set, which the caller can change
     */
    boolean[] getEscapeClass (String text, boolean nocase)
    {
        char ch = text.charAt (1);
        boolean[] ccl;
        switch (Character.toLowerCase (ch))
        {
            case 'd':
                ccl = DIGIT;
                break;
            case 's':
                ccl = SPACE;
                break;
            default:
                ccl = WORD;
                break;
        }
        return copy (ccl, nocase, Character.isUpperCase (ch));
    }

    /**
     * Copies a set, and changes the copy if asked to.  The case is folded
     * first: a negated set must not match either case of a letter in the set.
     */
    private boolean[] copy (boolean[] ccl, boolean nocase, boolean negative)
    {
        boolean[] copy = nocase ? foldCase (ccl) : ccl.clone ();
        return negative ? negate (copy) : copy;
    }

    /**
     * Checks an escape sequence for a single character.  A letter without a
     * meaning is an error, since it may have one in other regular expressions.
     *
     * @param   text
     *          the escape sequence: a backslash followed by a character
     * @param   lineNumber
     *          the line number of the pattern, for the error message
     * @param   pattern
     *          the pattern, for the error message
     * @throws  LexerException
     *          if the escape sequence is not for a character
     */
    static void checkEscape (String text, long lineNumber, String pattern)
    {
        char ch = text.charAt (1);
        if (!(ch >= 'a' && ch <= 'z' || ch >= 'A' && ch <= 'Z') || "abefnrtv".indexOf (ch) >= 0)
        {
            return;
        }
        if ("dswDSW".indexOf (ch) >= 0)
        {
            throw new LexerException (lineNumber, pattern, text + " is a character class, which cannot be in quotes" +
                                      (ch == 's' ? "; use a space" : ""));
        }
        String hint;
        switch (ch)
        {
            case 'E':
            case 'F':
            case 'T':
                hint = "; use \\" + Character.toLowerCase (ch);
                break;
            case 'N':
                hint = "; use \\n for a new line, or [^\\n] for any other character";
                break;
            case 'R':
                hint = "; use \\r for a carriage return, or \\r?\\n for the end of a line";
                break;
            case 'h':
                hint = "; use [ \\t] for a space or a tab";
                break;
            default:
                hint = "";
                break;
        }
        throw new LexerException (lineNumber, pattern, "Unsupported escape sequence " + text + hint);
    }

    /**
     * Parses an octal escape sequence such as <code>\101</code>.
     *
     * @param   text
     *          the escape sequence: a backslash followed by 1 to 3 digits
     * @param   lineNumber
     *          the line number of the pattern, for the error message
     * @param   pattern
     *          the pattern, for the error message
     * @return  the character value
     * @throws  LexerException
     *          if a digit is 8 or 9
     */
    static int parseOct (String text, long lineNumber, String pattern)
    {
        int value = 0;
        for (int i = 1; i < text.length (); ++i)
        {
            char ch = text.charAt (i);
            if (ch > '7')
            {
                throw new LexerException (lineNumber, pattern, "Invalid octal escape sequence " + text + "");
            }
            value = value * 8 + (ch - '0');
        }
        return value;
    }

    /**
     * Gets the value of a hexadecimal digit.
     *
     * @param   ch
     *          the character.
     * @return  the value, or -1 if it is not a hexadecimal digit.
     */
    private static int hexValue (char ch)
    {
        if (ch >= '0' && ch <= '9')
        {
            return ch - '0';
        }
        if (ch >= 'a' && ch <= 'f')
        {
            return ch - 'a' + 10;
        }
        if (ch >= 'A' && ch <= 'F')
        {
            return ch - 'A' + 10;
        }
        return -1;
    }

    /**
     * Compute the escape sequence character.
     *
     * @param   input
     *          input char array
     * @param   currentPos
     *          an array size 1 of the current position to be scanned.  New position after scan is
     *          stored back into this array.
     * @return  the character scanned, or -1 on error (end of input etc).  pos
     *          also stores the scanned position.
     * @throws  EscapeSequenceException
     *          when the input has invalid format or is empty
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
                case 'a':
                    return '\007';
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
                case 'v':
                    return '\013';
                case 'e':
                case 'E':
                    return '\033';
                case 'x':
                case 'u':
                {
                    // x takes 1 or 2 hex digits and u 1 to 4; a character after
                    // them that is not a digit is not part of the escape
                    int max = ch == 'x' ? 2 : 4;
                    int rval = 0;
                    int count = 0;
                    while (count < max && pos < input.length ())
                    {
                        int digit = hexValue (input.charAt (pos));
                        if (digit < 0)
                        {
                            break;
                        }
                        rval = (rval << 4) + digit;
                        ++pos;
                        ++count;
                    }
                    if (count == 0)
                    {
                        throw new EscapeSequenceException (input.substring (start, pos));
                    }
                    currentPos[0] = pos;
                    return (char)rval;
                }
                default:
                {
                    if (ch == '8' || ch == '9')
                    {
                        throw new EscapeSequenceException (input.substring (start, pos));
                    }
                    if (ch < '0' || ch > '7')
                    {
                        return ch;
                    }
                    // up to 3 octal digits
                    int rval = ch - '0';
                    for (int count = 1; count < 3 && pos < input.length (); ++count)
                    {
                        char digit = input.charAt (pos);
                        if (digit < '0' || digit > '7')
                        {
                            break;
                        }
                        rval = (rval << 3) + digit - '0';
                        ++pos;
                    }
                    currentPos[0] = pos;
                    return (char)rval;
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
     * @param   c
     *          the set.
     * @return  the same set.
     */
    public static boolean[] negate (boolean[] c)
    {
        for (int i = 0; i < (c.length - 1); ++i)    // does not count EOF
            c[i] = !c[i] && !isSurrogate (i);
        return c;
    }

    /**
     * Gets the case folding key of a character.  Two characters match each
     * other in a nocase pattern when their keys are the same.  This is the
     * rule that java.util.regex uses with UNICODE_CASE: for example,
     * <code>K</code>, <code>k</code> and the Kelvin sign U+212A all have the
     * key <code>k</code>, and <code>I</code>, <code>i</code> and U+0130 all
     * have the key <code>i</code>.
     *
     * @param   ch
     *          the character.
     * @return  the case folding key.
     */
    private static int getFoldKey (int ch)
    {
        return Character.toLowerCase (Character.toUpperCase (ch));
    }

    /**
     * Groups the characters in the character set by their case folding keys.
     * Only groups with more than one character are kept.  Case partners
     * outside the character set, such as U+0178 for \xff in byte mode, are
     * left out, like flex does.
     *
     * @return  the groups, mapped by their case folding keys.
     */
    private Map<Integer, int[]> getFoldGroups ()
    {
        if (m_foldGroups != null)
        {
            return m_foldGroups;
        }
        HashMap<Integer, ArrayList<Integer>> groups = new HashMap<Integer, ArrayList<Integer>> ();
        for (int i = 0; i < CHAR_COUNT; ++i)
        {
            int key = getFoldKey (i);
            if (key == i)
            {
                // it is added with its first partner
                continue;
            }
            ArrayList<Integer> group = groups.get (key);
            if (group == null)
            {
                group = new ArrayList<Integer> (2);
                groups.put (key, group);
                if (key < CHAR_COUNT && getFoldKey (key) == key)
                {
                    group.add (key);
                }
            }
            group.add (i);
        }
        // the other threads that use this character set only see the full map
        HashMap<Integer, int[]> foldGroups = new HashMap<Integer, int[]> ();
        for (Map.Entry<Integer, ArrayList<Integer>> entry : groups.entrySet ())
        {
            ArrayList<Integer> group = entry.getValue ();
            if (group.size () < 2)
            {
                continue;
            }
            int[] partners = new int[group.size ()];
            for (int i = 0; i < partners.length; ++i)
            {
                partners[i] = group.get (i).intValue ();
            }
            foldGroups.put (entry.getKey (), partners);
        }
        m_foldGroups = foldGroups;
        return m_foldGroups;
    }

    /**
     * Checks if a nocase pattern with a character matches other characters too.
     *
     * @param   ch
     *          the character.
     * @return  true if another character in this character set has the same case folding key.
     */
    boolean hasCasePartners (int ch)
    {
        return getFoldGroups ().containsKey (getFoldKey (ch));
    }

    /**
     * Adds the case partners of every character in a set.
     *
     * @param   ccl
     *          the character set.  It is not changed, since it can be shared with other patterns.
     * @return  a new character set with the case partners added.
     */
    boolean[] foldCase (boolean[] ccl)
    {
        Map<Integer, int[]> foldGroups = getFoldGroups ();
        boolean[] folded = ccl.clone ();
        for (int i = 0; i < CHAR_COUNT; ++i)
        {
            if (!ccl[i])
            {
                continue;
            }
            int[] partners = foldGroups.get (Integer.valueOf (getFoldKey (i)));
            if (partners == null)
            {
                continue;
            }
            for (int partner : partners)
            {
                folded[partner] = true;
            }
        }
        return folded;
    }

    /**
     * Checks if the lexer matches UTF-8 bytes.
     *
     * @return  true if the symbols are bytes and the sets have all characters.
     */
    boolean isUtf8 ()
    {
        return MAX_SYMBOL < CHAR_COUNT && MAX_SYMBOL <= Character.MAX_VALUE;
    }

    /**
     * Gets the length of a character in the input.
     *
     * @param   ch
     *          the character.
     * @param   nocase
     *          whether the pattern ignores case.
     * @return  the number of bytes or <code>char</code>s, or -1 if the character and its case partners
     *          have different lengths, which only happens in UTF-8.
     */
    int getLength (int ch, boolean nocase)
    {
        if (!isUtf8 ())
        {
            return Character.charCount (ch);
        }
        int length = getUtf8Length (ch);
        if (nocase)
        {
            int[] partners = getFoldGroups ().get (getFoldKey (ch));
            if (partners != null)
            {
                for (int partner : partners)
                {
                    if (getUtf8Length (partner) != length)
                    {
                        return -1;
                    }
                }
            }
        }
        return length;
    }

    private static int getUtf8Length (int ch)
    {
        return ch < UTF8_SINGLE ? 1 : ch < UTF8_DOUBLE ? 2 : ch < Character.MIN_SUPPLEMENTARY_CODE_POINT ? 3 : 4;
    }

    /**
     * Gets the length of the characters of a set in UTF-8.
     *
     * @param   ccl
     *          the character set.
     * @param   nocase
     *          whether the pattern ignores case.
     * @return  the number of bytes, or -1 if it is not the same for all of them.
     */
    int getUtf8Length (boolean[] ccl, boolean nocase)
    {
        int length = 0;
        for (int i = 0; i < CHAR_COUNT; ++i)
        {
            if (ccl[i])
            {
                int len = getLength (i, nocase);
                if (len < 0 || (length != 0 && len != length))
                {
                    return -1;
                }
                length = len;
            }
        }
        // an empty set matches nothing, so its length does not matter
        return length == 0 ? 1 : length;
    }

    /**
     * Gets the partners of a character, itself included.
     *
     * @param   ch
     *          a character that has case partners.
     * @return  the characters with the same case folding key.
     */
    int[] getCasePartners (int ch)
    {
        return getFoldGroups ().get (getFoldKey (ch));
    }

    /**
     * Checks that a pattern can have a character.
     *
     * @param   ch
     *          the character.
     * @param   text
     *          the text the character came from, for the error message.
     * @param   lineNumber
     *          the line number of the pattern, for the error message.
     * @param   pattern
     *          the pattern, for the error message.
     * @throws  LexerException
     *          if the character is outside the character set.
     */
    void checkChar (int ch, String text, long lineNumber, String pattern)
    {
        if (ch >= CHAR_COUNT)
        {
            throw new LexerException (lineNumber, pattern, "Character " + text + " is out of range");
        }
        if (isUtf8 () && isSurrogate (ch))
        {
            throw new LexerException (lineNumber, pattern, "\\u" + Integer.toHexString (ch) +
                                      " is half of a surrogate pair, which is not a character in UTF-8");
        }
    }

    /**
     * Checks if a value is half of a surrogate pair.
     *
     * @param   ch
     *          the value.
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
                // visible, unlike the space itself
                return "\\x20";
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
     * @param   ccl
     *          the character class map to be converted.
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
