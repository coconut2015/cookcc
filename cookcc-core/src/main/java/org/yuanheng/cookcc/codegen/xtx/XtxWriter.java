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
package org.yuanheng.cookcc.codegen.xtx;

import java.util.*;

import org.yuanheng.cookcc.dfa.*;
import org.yuanheng.cookcc.doc.*;
import org.yuanheng.cookcc.parser.Production;
import org.yuanheng.cookcc.parser.Token;
import org.yuanheng.cookcc.util.TerminalUtils;

/**
 * Writes the tables of a lexer and a parser as an XTX document.  XTX holds
 * only what a code generator for another language needs from CookCC: the
 * tables, the case and rule numbers, and the ids the caller gave the patterns
 * and productions.  It holds no code.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class XtxWriter
{
    /** The XTX format version. */
    public final static int VERSION = 1;

    /** The public id of xtx.dtd. */
    public final static String PUBLIC_ID = "-//CookCC//XTX 1";

    /** Where xtx.dtd can be read. */
    public final static String SYSTEM_ID = "https://raw.githubusercontent.com/coconut2015/cookcc/master/cookcc-core/src/main/resources/xtx.dtd";

    /** The number of values on each line of an array. */
    private final static int VALUES_PER_LINE = 32;

    private final StringBuilder m_out = new StringBuilder ();

    /**
     * Writes an XTX document.
     *
     * @param   doc
     *          the grammar.
     * @param   lexer
     *          the lexer tables, or null if there is no lexer.
     * @param   parser
     *          the parser tables, or null if there is no parser.
     * @param   unicode
     *          whether the lexer reads Unicode characters.
     * @param   messages
     *          the errors and warnings; with an error, lexer and parser are not written.
     * @param   doctype
     *          whether to write a DOCTYPE line.
     * @param   generator
     *          the version of CookCC.
     * @return  the document.
     */
    public static String write (Document doc, LexerDFAInfo lexer, ParserDFAInfo parser, boolean unicode,
                                List<XtxMessage> messages, boolean doctype, String generator)
    {
        XtxWriter writer = new XtxWriter ();
        writer.writeDocument (doc, lexer, parser, unicode, messages, doctype, generator);
        return writer.m_out.toString ();
    }

    private void writeDocument (Document doc, LexerDFAInfo lexer, ParserDFAInfo parser, boolean unicode,
                                List<XtxMessage> messages, boolean doctype, String generator)
    {
        line ("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        if (doctype)
        {
            line ("<!DOCTYPE xtx PUBLIC \"" + PUBLIC_ID + "\" \"" + SYSTEM_ID + "\">");
        }
        line ("<xtx version=\"" + VERSION + "\" generator=\"" + attr (generator) + "\">");
        writeMessages (messages);
        if (!XtxMessage.hasError (messages))
        {
            writeTokens (doc, lexer, parser);
            if (lexer != null)
            {
                writeLexer (lexer, unicode);
            }
            if (parser != null)
            {
                writeParser (parser);
            }
        }
        line ("</xtx>");
    }

    private void writeMessages (List<XtxMessage> messages)
    {
        if (messages.isEmpty ())
        {
            line ("\t<messages/>");
            return;
        }
        line ("\t<messages>");
        for (XtxMessage message : messages)
        {
            StringBuilder b = new StringBuilder ();
            b.append ("\t\t<").append (message.isError () ? "error" : "warning");
            b.append (" section=\"").append (message.getSection ()).append ('"');
            b.append (" type=\"").append (message.getType ()).append ('"');
            if (message.getCallerId () != null)
            {
                b.append (" id=\"").append (attr (message.getCallerId ())).append ('"');
            }
            if (message.getOffset () >= 0)
            {
                b.append (" offset=\"").append (message.getOffset ()).append ('"');
            }
            if (message.getLine () > 0)
            {
                b.append (" line=\"").append (message.getLine ()).append ('"');
            }
            if (message.getColumn () > 0)
            {
                b.append (" column=\"").append (message.getColumn ()).append ('"');
            }
            b.append ('>').append (text (message.getText ()));
            b.append ("</").append (message.isError () ? "error" : "warning").append ('>');
            line (b.toString ());
        }
        line ("\t</messages>");
    }

    private void writeTokens (Document doc, LexerDFAInfo lexer, ParserDFAInfo parser)
    {
        Collection<Token> named = parser != null ? parser.getTokens () : (lexer != null ? lexer.getTokens () : null);
        if (named == null)
        {
            return;
        }
        // character tokens are listed only when they have a readable name
        TreeMap<Integer, Token> tokens = new TreeMap<Integer, Token> ();
        for (Token token : named)
        {
            tokens.put (token.value, token);
        }
        if (parser != null)
        {
            for (Token token : parser.getNamedTokens ())
            {
                if (!tokens.containsKey (token.value))
                {
                    tokens.put (token.value, token);
                }
            }
        }
        // the id of the <tokens> element that declares each token
        Map<String, String> ids = new HashMap<String, String> ();
        for (TokensDoc tokensDoc : doc.getTokens ())
        {
            if (tokensDoc.getCallerId () != null)
            {
                for (String name : tokensDoc.getTokens ())
                {
                    // a character token such as '+' is named by its value, as in Token
                    ids.put (TerminalUtils.checkTerminalName (0, name, new int[1], false, new HashMap<Integer, String> ()),
                             tokensDoc.getCallerId ());
                }
            }
        }
        for (Token token : tokens.values ())
        {
            StringBuilder b = new StringBuilder ();
            b.append ("\t<token name=\"").append (attr (getTokenName (token))).append ("\" value=\"").append (token.value).append ('"');
            if (token.readableName != null)
            {
                b.append (" readable=\"").append (attr (token.readableName)).append ('"');
            }
            String id = ids.get (token.name);
            if (id != null)
            {
                b.append (" id=\"").append (attr (id)).append ('"');
            }
            b.append ("/>");
            line (b.toString ());
        }
    }

    /**
     * Gets the name of a token as the grammar writes it: a character token
     * is quoted, such as <code>'+'</code>, and others as
     * <code>'\x0a'</code>.
     *
     * @param   token
     *          the token.
     * @return  the name.
     */
    static String getTokenName (Token token)
    {
        if (token.value > TerminalUtils.INIT_MAX_TERMINALS)
        {
            return token.name;
        }
        int ch = token.value;
        if (ch > ' ' && ch < 127 && ch != '\'' && ch != '\\')
        {
            return "'" + (char)ch + "'";
        }
        String hex = Integer.toHexString (ch);
        return "'\\x" + (hex.length () < 2 ? "0" : "") + hex + "'";
    }

    private void writeLexer (LexerDFAInfo lexer, boolean unicode)
    {
        String table = lexer.getTable ();
        line ("\t<lexer table=\"" + table + "\" unicode=\"" + unicode + (lexer.isUtf8 () ? "\" utf8=\"true" : "") + "\" eob=\"" + lexer.getEob () +
              "\" backup=\"" + lexer.getBackup () + "\" bol=\"" + lexer.getBol () + "\" bolstates=\"" +
              lexer.getBolStates () + "\" linemode=\"" + lexer.isLineMode () + "\" yywrap=\"" +
              lexer.getYywrap () + "\" position=\"" + lexer.isPosition () + "\">");

        Object dfa = lexer.getDfa ();
        int states = "ecs".equals (table) ? ((ECSTable)dfa).getSize () :
                     ("full".equals (table) ? ((FullTable)dfa).getSize () : ((CompressedTable)dfa).getSize ());
        int classes = "full".equals (table) ? lexer.getMaxSymbol () + 1 : lexer.getEcsGroupCount ();
        StringBuilder b = new StringBuilder ();
        b.append ("\t\t<stats states=\"").append (states).append ("\" classes=\"").append (classes);
        b.append ("\" cases=\"").append (lexer.getCaseCount ()).append ("\" maxsymbol=\"").append (lexer.getMaxSymbol ());
        b.append ("\" eof=\"").append (lexer.getEof ()).append ('"');
        if (lexer.getEob ())
        {
            b.append (" eobcase=\"").append (lexer.getEobCase ()).append ('"');
        }
        b.append ("/>");
        line (b.toString ());

        String[] names = lexer.getStates ();
        int[] begins = lexer.getBegins ();
        for (int i = 0; i < names.length; ++i)
        {
            line ("\t\t<state name=\"" + attr (names[i]) + "\" begin=\"" + begins[i] + "\"/>");
        }

        for (RuleDoc rule : lexer.getCases ())
        {
            for (PatternDoc pattern : rule.getPatterns ())
            {
                writeCase (rule, pattern);
            }
        }

        array ("accept", lexer.getAccept ());
        if ("full".equals (table))
        {
            array2 ("next", ((FullTable)dfa).getTable ());
        }
        else if ("ecs".equals (table))
        {
            array ("ecs", lexer.getEcs ());
            array2 ("next", ((ECSTable)dfa).getTable ());
        }
        else
        {
            CompressedTable compressed = (CompressedTable)dfa;
            array ("ecs", compressed.getEcs ());
            array ("base", compressed.getBase ());
            array ("next", compressed.getNext ());
            array ("check", compressed.getCheck ());
            if (compressed.getDefault () != null)
            {
                array ("default", compressed.getDefault ());
            }
            if (compressed.getMeta () != null)
            {
                array ("meta", compressed.getMeta ());
            }
        }
        if (lexer.getEob ())
        {
            array ("nul", lexer.getNul ());
        }
        line ("\t</lexer>");
    }

    private void writeCase (RuleDoc rule, PatternDoc pattern)
    {
        StringBuilder b = new StringBuilder ();
        b.append ("\t\t<case value=\"").append (pattern.getCaseValue ()).append ('"');
        if (rule.getInternal ())
        {
            b.append (" internal=\"").append (getInternalKind (pattern)).append ('"');
        }
        else if (pattern.getCallerId () != null)
        {
            b.append (" id=\"").append (attr (pattern.getCallerId ())).append ('"');
        }
        b.append (" newline=\"").append (pattern.isNewLine ()).append ('"');

        int trail = pattern.getTrailContext () & 0x03;
        boolean hasTrail = trail == 0x01 || trail == 0x02;
        if (!hasTrail && pattern.getTrailHead () == null && pattern.getGroups ().isEmpty ())
        {
            b.append ("/>");
            line (b.toString ());
            return;
        }
        b.append ('>');
        line (b.toString ());
        if (pattern.getTrailHead () != null)
        {
            line ("\t\t\t<trailsplit>");
            line ("\t\t\t\t<head>" + numbers (pattern.getTrailHead ()) + "</head>");
            line ("\t\t\t\t<tail>" + numbers (pattern.getTrailTail ()) + "</tail>");
            line ("\t\t\t</trailsplit>");
        }
        else if (hasTrail)
        {
            line ("\t\t\t<trail from=\"" + (trail == 0x01 ? "start" : "end") + "\" length=\"" +
                  pattern.getTrailLength () + "\" wholechars=\"" + pattern.isTrailWholeChars () + "\"/>");
        }
        for (PatternGroup group : pattern.getGroups ())
        {
            line ("\t\t\t<group name=\"" + attr (group.getName ()) + "\">");
            writePosition ("start", group.getStart ());
            writePosition ("end", group.getEnd ());
            line ("\t\t\t</group>");
        }
        line ("\t\t</case>");
    }

    private void writePosition (String tag, GroupPosition position)
    {
        String head = "\t\t\t\t<" + tag + " offset=\"" + position.getOffset () + "\" from=\"" +
                      (position.isFromEnd () ? "end" : "start") + "\" wholechars=\"" + position.isWholeChars () + "\"";
        if (position.getScans ().isEmpty ())
        {
            line (head + "/>");
            return;
        }
        line (head + ">");
        for (GroupScan scan : position.getScans ())
        {
            line ("\t\t\t\t\t<scan chars=\"" + numbers (scan.getChars ()) + "\" skip=\"" + scan.getSkip () +
                  "\" wholechars=\"" + scan.isWholeChars () + "\"/>");
        }
        line ("\t\t\t\t</" + tag + ">");
    }

    /**
     * Gets the kind of a pattern CookCC adds to every lexer.
     *
     * @param   pattern
     *          the pattern of the internal rule.
     * @return  default, surrogate, malformed or eof.
     */
    static String getInternalKind (PatternDoc pattern)
    {
        if ("<<EOF>>".equals (pattern.getPattern ()))
        {
            return "eof";
        }
        if (RuleDoc.SURROGATE_PATTERN.equals (pattern.getPattern ()))
        {
            return "surrogate";
        }
        if (RuleDoc.MALFORMED_PATTERN.equals (pattern.getPattern ()))
        {
            return "malformed";
        }
        return "default";
    }

    private void writeParser (ParserDFAInfo parser)
    {
        String table = parser.getTable ();
        Object dfa = parser.getDfa ();
        line ("\t<parser table=\"" + table + "\" recovery=\"" + parser.getRecovery () + "\" parseerror=\"" +
              parser.getParseError () + "\" ignore=\"" + parser.getIgnoreList () + "\" capture=\"" +
              parser.getCaptureList () + "\"" +
              ("compressed".equals (table) ? " baseadd=\"" + ((CompressedParserTable)dfa).getBaseAdd () + "\"" : "") + ">");
        int states = "ecs".equals (table) ? ((ECSParserTable)dfa).getSize () : ((CompressedParserTable)dfa).getSize ();
        line ("\t\t<stats states=\"" + states + "\" rules=\"" + (parser.getRules ().length - 1) +
              "\" cases=\"" + parser.getCaseCount () + "\" maxterminal=\"" + parser.getMaxTerminal () +
              "\" usedterminals=\"" + parser.getUsedTerminalCount () + "\" nonterminals=\"" +
              parser.getNonTerminalCount () + "\" shiftreduce=\"" + parser.getShiftConflict () +
              "\" reducereduce=\"" + parser.getReduceConflict () + "\"/>");

        String[] symbols = parser.getSymbols ();
        for (int i = 0; i < symbols.length; ++i)
        {
            if (!".".equals (symbols[i]))
            {
                line ("\t\t<symbol value=\"" + (i + TerminalUtils.INIT_MAX_TERMINALS + 1) + "\" name=\"" + attr (symbols[i]) + "\"/>");
            }
        }

        for (GrammarDoc grammar : parser.getCases ())
        {
            for (RhsDoc rhs : grammar.getRhs ())
            {
                writeRule (grammar, rhs);
            }
        }

        array ("ecs", parser.getEcs ());
        array ("reverse", parser.getReverse ());
        array ("rules", parser.getRules ());
        array ("lhs", parser.getLhs ());
        if ("ecs".equals (table))
        {
            array2 ("next", ((ECSParserTable)dfa).getTable ());
        }
        else
        {
            CompressedParserTable compressed = (CompressedParserTable)dfa;
            array ("base", compressed.getBase ());
            array ("next", compressed.getNext ());
            array ("check", compressed.getCheck ());
            if (compressed.getDefault () != null)
            {
                array ("default", compressed.getDefault ());
            }
            if (compressed.getMeta () != null)
            {
                array ("meta", compressed.getMeta ());
            }
            if (compressed.getGotoDefault () != null)
            {
                array ("gotodefault", compressed.getGotoDefault ());
            }
        }
        line ("\t</parser>");
    }

    private void writeRule (GrammarDoc grammar, RhsDoc rhs)
    {
        StringBuilder b = new StringBuilder ();
        b.append ("\t\t<rule value=\"").append (rhs.getCaseValue ()).append ('"');
        char type = grammar.getType ();
        if (type != 'n')
        {
            b.append (" internal=\"").append (type).append ('"');
        }
        else if (rhs.getCallerId () != null)
        {
            b.append (" id=\"").append (attr (rhs.getCallerId ())).append ('"');
        }
        b.append (" lhs=\"").append (attr (grammar.getRule ())).append ('"');
        Production production = (Production)rhs.getProperty ("Production");
        b.append (" symbol=\"").append (production.getSymbol ()).append ('"');
        b.append (" length=\"").append (production.size ()).append ('"');
        b.append (" symbols=\"");
        int[] symbols = production.getProduction ();
        for (int i = 0; i < symbols.length; ++i)
        {
            if (i > 0)
            {
                b.append (' ');
            }
            b.append (symbols[i]);
        }
        b.append ('"');
        if (type != 'n')
        {
            b.append (" terms=\"").append (attr (rhs.getTerms ())).append ('"');
        }
        else if (rhs.getTranslatedTerms () != null)
        {
            b.append (" translated=\"").append (attr (rhs.getTranslatedTerms ())).append ('"');
        }
        b.append ("/>");
        line (b.toString ());
    }

    private void array (String name, Object values)
    {
        int[] a = toInts (values);
        writeArray (name, a, 0, 0);
    }

    private void array2 (String name, int[][] rows)
    {
        int columns = rows.length == 0 ? 0 : rows[0].length;
        int[] a = new int[rows.length * columns];
        for (int i = 0; i < rows.length; ++i)
        {
            System.arraycopy (rows[i], 0, a, i * columns, columns);
        }
        writeArray (name, a, rows.length, columns);
    }

    private void writeArray (String name, int[] a, int rows, int columns)
    {
        int min = 0;
        int max = 0;
        for (int i = 0; i < a.length; ++i)
        {
            if (i == 0 || a[i] < min)
            {
                min = a[i];
            }
            if (i == 0 || a[i] > max)
            {
                max = a[i];
            }
        }
        StringBuilder b = new StringBuilder ();
        b.append ("\t\t<array name=\"").append (name).append ("\" size=\"").append (a.length);
        b.append ("\" min=\"").append (min).append ("\" max=\"").append (max).append ('"');
        if (columns > 0 || rows > 0)
        {
            b.append (" rows=\"").append (rows).append ("\" columns=\"").append (columns).append ('"');
        }
        if (a.length == 0)
        {
            b.append ("/>");
            line (b.toString ());
            return;
        }
        b.append ('>');
        line (b.toString ());
        for (int i = 0; i < a.length; i += VALUES_PER_LINE)
        {
            StringBuilder l = new StringBuilder ("\t\t\t");
            int end = Math.min (a.length, i + VALUES_PER_LINE);
            for (int j = i; j < end; ++j)
            {
                if (j > i)
                {
                    l.append (' ');
                }
                l.append (a[j]);
            }
            line (l.toString ());
        }
        line ("\t\t</array>");
    }

    private static int[] toInts (Object values)
    {
        if (values instanceof int[])
        {
            return (int[])values;
        }
        short[] s = (short[])values;
        int[] a = new int[s.length];
        for (int i = 0; i < s.length; ++i)
        {
            a[i] = s[i];
        }
        return a;
    }

    /**
     * Writes the characters of a string as numbers, since XML cannot hold
     * every character, such as \0.
     *
     * @param   s
     *          the string.
     * @return  the code of each char, separated by spaces.
     */
    private static String numbers (String s)
    {
        StringBuilder b = new StringBuilder ();
        for (int i = 0; i < s.length (); ++i)
        {
            if (i > 0)
            {
                b.append (' ');
            }
            b.append ((int)s.charAt (i));
        }
        return b.toString ();
    }

    private void line (String text)
    {
        m_out.append (text).append ('\n');
    }

    /**
     * Escapes text for an attribute value in double quotes.  XML 1.0 cannot
     * hold control characters other than tab, line feed and carriage return,
     * so those become U+FFFD.
     *
     * @param   s
     *          the text.
     * @return  the escaped text.
     */
    static String attr (String s)
    {
        return escape (s, true);
    }

    private static String text (String s)
    {
        return escape (s, false);
    }

    private static String escape (String s, boolean attribute)
    {
        if (s == null)
        {
            return "";
        }
        StringBuilder b = new StringBuilder (s.length ());
        for (int i = 0; i < s.length (); ++i)
        {
            char ch = s.charAt (i);
            switch (ch)
            {
                case '&':
                    b.append ("&amp;");
                    break;
                case '<':
                    b.append ("&lt;");
                    break;
                case '>':
                    b.append ("&gt;");
                    break;
                case '"':
                    b.append (attribute ? "&quot;" : "\"");
                    break;
                case '\t':
                case '\n':
                case '\r':
                    if (attribute)
                    {
                        b.append ("&#").append ((int)ch).append (';');
                    }
                    else
                    {
                        b.append (ch);
                    }
                    break;
                default:
                    b.append (ch < 0x20 || ch == 0xfffe || ch == 0xffff ? '\ufffd' : ch);
                    break;
            }
        }
        return b.toString ();
    }
}
