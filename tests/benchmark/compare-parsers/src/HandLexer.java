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
package bench;

/** The lexer of the handwritten parser, for a text that is in memory. */
class HandLexer
{
    private final static int ID_PART = 1;
    private final static int DIGIT = 2;
    private final static int SPACE = 4;
    private final static byte[] s_classes = new byte[128];

    private final static int SIZE = 512;
    private final static String[] s_words = new String[SIZE];
    private final static int[] s_types = new int[SIZE];

    static
    {
        for (int c = 'a'; c <= 'z'; ++c)
        {
            s_classes[c] = ID_PART;
            s_classes[c - 'a' + 'A'] = ID_PART;
        }
        s_classes['_'] = ID_PART;
        for (int c = '0'; c <= '9'; ++c)
        {
            s_classes[c] = ID_PART | DIGIT;
        }
        s_classes[' '] = SPACE;
        s_classes['\t'] = SPACE;
        s_classes['\r'] = SPACE;
        s_classes['\n'] = SPACE;
        for (int i = 0; i < Tokens.KEYWORDS.length; ++i)
        {
            int slot = Tokens.KEYWORDS[i].hashCode () & (SIZE - 1);
            while (s_words[slot] != null)
            {
                slot = (slot + 1) & (SIZE - 1);
            }
            s_words[slot] = Tokens.KEYWORDS[i];
            s_types[slot] = i + 1;
        }
    }

    private final char[] m_text;
    private int m_start;
    private int m_pos;

    HandLexer (String text)
    {
        // the \0 at the end is in no class
        m_text = new char[text.length () + 1];
        text.getChars (0, text.length (), m_text, 0);
    }

    private int skip (int pos, int classes)
    {
        char[] text = m_text;
        while (text[pos] < 128 && (s_classes[text[pos]] & classes) != 0)
        {
            ++pos;
        }
        return pos;
    }

    /** Returns the text of the last token if its type has one. */
    String value (int type)
    {
        return type >= Tokens.ID && type <= Tokens.STR ? new String (m_text, m_start, m_pos - m_start) : null;
    }

    int next ()
    {
        char[] text = m_text;
        int pos = m_pos;
        while (true)
        {
            pos = skip (pos, SPACE);
            if (text[pos] != '-' || text[pos + 1] != '-')
            {
                break;
            }
            while (pos < text.length - 1 && text[pos] != '\n')
            {
                ++pos;
            }
        }
        m_start = pos;
        char c = text[pos++];
        if (c == 0 && pos == text.length)
        {
            m_pos = pos - 1;
            return Tokens.EOF;
        }
        int type = Tokens.OTHER;
        int classes = c < 128 ? s_classes[c] : 0;
        if (classes == ID_PART)
        {
            pos = skip (pos, ID_PART);
            type = word (m_start, pos);
        }
        else if (classes == (ID_PART | DIGIT))
        {
            return number (pos);
        }
        else
        {
            switch (c)
            {
                case '(':
                    type = Tokens.LP;
                    break;
                case ')':
                    type = Tokens.RP;
                    break;
                case ',':
                    type = Tokens.COMMA;
                    break;
                case ';':
                    type = Tokens.SEMI;
                    break;
                case '.':
                    type = Tokens.DOT;
                    break;
                case '*':
                    type = Tokens.STAR;
                    break;
                case '+':
                    type = Tokens.PLUS;
                    break;
                case '-':
                    type = Tokens.MINUS;
                    break;
                case '/':
                    type = Tokens.SLASH;
                    break;
                case '%':
                    type = Tokens.PERCENT;
                    break;
                case '=':
                    type = Tokens.EQ;
                    break;
                case '<':
                    type = text[pos] == '=' ? Tokens.LE : text[pos] == '>' ? Tokens.NE : Tokens.LT;
                    pos += type == Tokens.LT ? 0 : 1;
                    break;
                case '>':
                    type = text[pos] == '=' ? Tokens.GE : Tokens.GT;
                    pos += type == Tokens.GT ? 0 : 1;
                    break;
                case '|':
                    if (text[pos] == '|')
                    {
                        ++pos;
                        type = Tokens.CONCAT;
                    }
                    break;
                case '\'':
                    return string (pos);
                default:
                    break;
            }
        }
        m_pos = pos;
        return type;
    }

    private int word (int start, int end)
    {
        char[] text = m_text;
        int hash = 0;
        for (int i = start; i < end; ++i)
        {
            hash = hash * 31 + text[i];
        }
        for (int slot = hash & (SIZE - 1); s_words[slot] != null; slot = (slot + 1) & (SIZE - 1))
        {
            String word = s_words[slot];
            if (word.length () == end - start)
            {
                int i = start;
                while (i < end && word.charAt (i - start) == text[i])
                {
                    ++i;
                }
                if (i == end)
                {
                    return s_types[slot];
                }
            }
        }
        return Tokens.ID;
    }

    private int number (int pos)
    {
        m_pos = skip (pos, DIGIT);
        if (m_text[m_pos] != '.')
        {
            return Tokens.INT;
        }
        m_pos = skip (m_pos + 1, DIGIT);
        if (m_text[m_pos] == 'e' || m_text[m_pos] == 'E')
        {
            int digits = m_pos + 1;
            if (m_text[digits] == '+' || m_text[digits] == '-')
            {
                ++digits;
            }
            int end = skip (digits, DIGIT);
            if (end > digits)
            {
                m_pos = end;
            }
        }
        return Tokens.DEC;
    }

    private int string (int pos)
    {
        char[] text = m_text;
        // the end of the longest string so far
        int end = 0;
        while (true)
        {
            while (text[pos] != '\'' && text[pos] != '\n' && pos < text.length - 1)
            {
                ++pos;
            }
            if (text[pos] != '\'')
            {
                break;
            }
            end = ++pos;
            if (text[pos] != '\'')
            {
                break;
            }
            ++pos;
        }
        m_pos = end > 0 ? end : m_start + 1;
        return end > 0 ? Tokens.STR : Tokens.OTHER;
    }
}
