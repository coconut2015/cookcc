/*
 * Copyright (c) 2026-2027, Heng Yuan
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
package org.yuanheng.cookcc.codegen.xtx;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.w3c.dom.Element;

/**
 * A lexer that runs the tables of an XTX document, as a code generator for
 * another language would.  It only uses what the documentation of XTX says.
 *
 * @author  Heng Yuan
 */
class XtxLexer
{
    private final Element m_lexer;
    private final Map<String, int[]> m_arrays;
    private final String m_table;
    private final boolean m_utf8;
    private final boolean m_unicode;
    private final int m_eof;
    private final int m_columns;
    private final int m_states;

    XtxLexer (String xtx) throws Exception
    {
        Element root = XtxReader.parse (xtx);
        m_lexer = XtxReader.child (root, "lexer");
        Assertions.assertNotNull (m_lexer, xtx);
        m_arrays = XtxReader.arrays (m_lexer);
        m_table = m_lexer.getAttribute ("table");
        m_utf8 = "true".equals (m_lexer.getAttribute ("utf8"));
        m_unicode = "true".equals (m_lexer.getAttribute ("unicode"));
        Element stats = XtxReader.child (m_lexer, "stats");
        m_eof = XtxReader.intAttr (stats, "eof");
        int columns = 0;
        for (Element array : XtxReader.children (m_lexer, "array"))
        {
            if ("next".equals (array.getAttribute ("name")) && XtxReader.attr (array, "columns") != null)
            {
                columns = XtxReader.intAttr (array, "columns");
            }
        }
        m_columns = columns;
        m_states = XtxReader.intAttr (stats, "states");
    }

    String getAttribute (String name)
    {
        return m_lexer.getAttribute (name);
    }

    int getStateCount ()
    {
        return m_states;
    }

    /**
     * Gets the symbols of a text: its UTF-8 bytes, or its chars.
     */
    int[] getSymbols (String text)
    {
        if (m_utf8)
        {
            return getSymbols (text.getBytes (StandardCharsets.UTF_8));
        }
        int[] symbols = new int[text.length ()];
        for (int i = 0; i < symbols.length; ++i)
        {
            symbols[i] = text.charAt (i);
        }
        return symbols;
    }

    static int[] getSymbols (byte[] bytes)
    {
        int[] symbols = new int[bytes.length];
        for (int i = 0; i < symbols.length; ++i)
        {
            symbols[i] = bytes[i] & 0xff;
        }
        return symbols;
    }

    private String getText (int[] symbols, int start, int end)
    {
        if (m_unicode)
        {
            StringBuilder b = new StringBuilder ();
            for (int i = start; i < end; ++i)
            {
                b.append ((char)symbols[i]);
            }
            return b.toString ();
        }
        byte[] bytes = new byte[end - start];
        for (int i = start; i < end; ++i)
        {
            bytes[i - start] = (byte)symbols[i];
        }
        return new String (bytes, m_utf8 ? StandardCharsets.UTF_8 : StandardCharsets.ISO_8859_1);
    }

    /**
     * Gets the state after a symbol, or 0.
     */
    int move (int state, int symbol)
    {
        if (symbol == 0 && m_arrays.containsKey ("nul"))
        {
            return m_arrays.get ("nul")[state];
        }
        int[] next = m_arrays.get ("next");
        if ("full".equals (m_table))
        {
            return next[state * m_columns + symbol];
        }
        int c = m_arrays.get ("ecs")[symbol];
        if ("ecs".equals (m_table))
        {
            return next[state * m_columns + c];
        }
        int[] base = m_arrays.get ("base");
        int[] check = m_arrays.get ("check");
        int[] def = m_arrays.get ("default");
        int[] meta = m_arrays.get ("meta");
        while (check[c + base[state]] != state)
        {
            if (def == null)
            {
                return 0;
            }
            state = def[state];
            if (state >= m_states)
            {
                c = meta == null ? 0 : meta[c];
            }
        }
        return next[c + base[state]];
    }

    int getAccept (int state)
    {
        return m_arrays.get ("accept")[state];
    }

    /**
     * Splits an input into tokens, in the state INITIAL.
     *
     * @return  for each token, the id or internal kind of its case, its text, and its groups.
     */
    List<String> scan (int[] symbols)
    {
        int begin = XtxReader.intAttr (XtxReader.child (m_lexer, "state"), "begin");
        List<String> tokens = new ArrayList<String> ();
        int start = 0;
        while (start < symbols.length)
        {
            int state = begin;
            if ("true".equals (getAttribute ("bolstates")) && (start == 0 || symbols[start - 1] == '\n'))
            {
                ++state;
            }
            int matched = 0;
            int end = start;
            int pos = start;
            int last = state;
            while ((state = move (state, pos < symbols.length ? symbols[pos] : m_eof)) != 0)
            {
                last = state;
                if (pos < symbols.length)
                {
                    ++pos;
                }
                if (getAccept (state) != 0)
                {
                    matched = getAccept (state);
                    end = pos;
                }
                if (pos == symbols.length && last == state && move (state, m_eof) == 0)
                {
                    break;
                }
            }
            if ("false".equals (getAttribute ("backup")))
            {
                Assertions.assertNotEquals (0, getAccept (last), "the lexer needs backup");
            }
            Assertions.assertTrue (matched > 0 && end > start, "no match at " + start);
            Element elm = XtxReader.children (m_lexer, "case").get (matched - 1);
            Assertions.assertEquals (matched, XtxReader.intAttr (elm, "value"));
            int textEnd = getTextEnd (elm, symbols, start, end);
            Assertions.assertTrue (textEnd > start && textEnd <= end, "the text ends at " + textEnd);
            StringBuilder b = new StringBuilder ();
            String kind = XtxReader.attr (elm, "internal");
            b.append (kind == null ? elm.getAttribute ("id") : kind);
            b.append (':').append ("malformed".equals (kind) ? Integer.toHexString (symbols[start]) : getText (symbols, start, textEnd));
            for (Element group : XtxReader.children (elm, "group"))
            {
                int from = getPosition (XtxReader.child (group, "start"), symbols, start, textEnd);
                int to = getPosition (XtxReader.child (group, "end"), symbols, start, textEnd);
                Assertions.assertTrue (from >= start && from <= to && to <= textEnd, group.getAttribute ("name"));
                b.append ('|').append (group.getAttribute ("name")).append ('=').append (getText (symbols, from, to));
            }
            tokens.add (b.toString ());
            start = textEnd;
        }
        return tokens;
    }

    private int getTextEnd (Element elm, int[] symbols, int start, int end)
    {
        Element trail = XtxReader.child (elm, "trail");
        if (trail != null)
        {
            return skip (trail.getAttribute ("from"), XtxReader.intAttr (trail, "length"),
                         trail.getAttribute ("wholechars"), symbols, start, end);
        }
        Element split = XtxReader.child (elm, "trailsplit");
        if (split == null)
        {
            return end;
        }
        int[] head = getNumbers (XtxReader.child (split, "head"));
        int[] tail = getNumbers (XtxReader.child (split, "tail"));
        boolean[] accepts = new boolean[end - start + 1];
        int state = 0;
        for (int i = start; state >= 0; ++i)
        {
            accepts[i - start] = head[state] == 1;
            state = i == end ? -1 : move (head, state, symbols[i]);
        }
        state = 0;
        for (int i = end; state >= 0; --i)
        {
            if (tail[state] == 1 && accepts[i - start])
            {
                return i;
            }
            state = i == start ? -1 : move (tail, state, symbols[i - 1]);
        }
        throw new AssertionError ("no place for the end of the text");
    }

    private static int[] getNumbers (Element elm)
    {
        String[] parts = elm.getTextContent ().trim ().split ("\\s+");
        int[] numbers = new int[parts.length];
        for (int i = 0; i < parts.length; ++i)
        {
            numbers[i] = Integer.parseInt (parts[i]);
        }
        return numbers;
    }

    private static int move (int[] dfa, int state, int symbol)
    {
        for (int i = 0; i < dfa[state + 1]; ++i)
        {
            int range = state + 2 + i * 3;
            if (symbol >= dfa[range] && symbol <= dfa[range + 1])
            {
                return dfa[range + 2];
            }
        }
        return -1;
    }

    private int getPosition (Element elm, int[] symbols, int start, int end)
    {
        int pos = skip (elm.getAttribute ("from"), XtxReader.intAttr (elm, "offset"), elm.getAttribute ("wholechars"),
                        symbols, start, end);
        for (Element scan : XtxReader.children (elm, "scan"))
        {
            String[] chars = scan.getAttribute ("chars").trim ().split ("\\s+");
            while (pos < end && !contains (chars, symbols[pos]))
            {
                ++pos;
            }
            pos = skip ("start", XtxReader.intAttr (scan, "skip"), scan.getAttribute ("wholechars"), symbols, pos, end);
        }
        return pos;
    }

    private static boolean contains (String[] ranges, int symbol)
    {
        for (int i = 0; i < ranges.length; i += 2)
        {
            if (symbol >= Integer.parseInt (ranges[i]) && symbol <= Integer.parseInt (ranges[i + 1]))
            {
                return true;
            }
        }
        return false;
    }

    // moves from the start or the end by bytes or chars, or by whole characters
    private int skip (String from, int count, String wholeChars, int[] symbols, int start, int end)
    {
        boolean forward = "start".equals (from);
        if (!"true".equals (wholeChars))
        {
            return forward ? start + count : end - count;
        }
        int pos = forward ? start : end;
        for (int i = 0; i < count; ++i)
        {
            do
            {
                pos += forward ? 1 : -1;
            }
            while (pos > start && pos < end && isInside (symbols[pos]));
        }
        return pos;
    }

    private boolean isInside (int symbol)
    {
        return m_utf8 ? (symbol & 0xc0) == 0x80 : Character.isLowSurrogate ((char)symbol);
    }
}
