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

import java.text.MessageFormat;
import java.util.*;

import org.w3c.dom.Element;

import org.yuanheng.cookcc.dfa.ParserDFAInfo;
import org.yuanheng.cookcc.doc.*;
import org.yuanheng.cookcc.parser.Production;
import org.yuanheng.cookcc.parser.Token;
import org.yuanheng.cookcc.util.TerminalUtils;

/**
 * The parser of an XTX document, with the same properties as
 * {@link ParserDFAInfo}, so that the code generator templates can read it.
 * Everything comes from the XTX except the code: the action and the
 * production text of each rule, and the types of the symbols, come from the
 * grammar, as a code generator for another language would find them in its
 * own source.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class XtxParserInfo
{
    private final Element m_parser;
    private final Element m_stats;
    private final ParserDoc m_parserDoc;
    private final Map<String, int[]> m_arrays;
    private final XtxTable m_dfa;
    private int[] m_premulTable;
    private final GrammarDoc[] m_cases;
    private final String[] m_symbols;
    private final List<Token> m_tokens;
    private final List<Token> m_namedTokens;
    private Map<Integer, MessageFormat> m_formats;

    /**
     * Reads the parser of an XTX document.
     *
     * @param   root
     *          the XTX root element.
     * @param   doc
     *          the grammar, for the code.
     * @param   rhsById
     *          the productions of the grammar by their id.
     */
    public XtxParserInfo (Element root, Document doc, Map<String, RhsDoc> rhsById)
    {
        m_parser = XtxReader.child (root, "parser");
        m_stats = XtxReader.child (m_parser, "stats");
        m_parserDoc = doc.getParser ();
        m_arrays = XtxReader.arrays (m_parser);
        int baseAdd = m_parser.hasAttribute ("baseadd") ? XtxReader.intAttr (m_parser, "baseadd") : 0;
        m_dfa = new XtxTable (m_arrays, XtxReader.rows (m_parser, "next"), XtxReader.intAttr (m_stats, "states"),
                              baseAdd, getUsedTerminalCount ());
        m_tokens = new ArrayList<Token> ();
        m_namedTokens = new ArrayList<Token> ();
        for (Token token : readTokens (root))
        {
            // the character tokens in XTX are only those with readable names
            if (token.value > TerminalUtils.INIT_MAX_TERMINALS)
            {
                m_tokens.add (token);
            }
            if (token.readableName != null)
            {
                m_namedTokens.add (token);
            }
        }

        m_symbols = new String[getMaxTerminal () + getNonTerminalCount () - TerminalUtils.INIT_MAX_TERMINALS];
        Arrays.fill (m_symbols, ".");
        for (Element symbol : XtxReader.children (m_parser, "symbol"))
        {
            m_symbols[XtxReader.intAttr (symbol, "value") - TerminalUtils.INIT_MAX_TERMINALS - 1] = symbol.getAttribute ("name");
        }
        m_cases = readCases (rhsById);
    }

    /**
     * Reads the tokens of an XTX document.
     *
     * @param   root
     *          the XTX root element.
     * @return  the tokens.
     */
    static List<Token> readTokens (Element root)
    {
        List<Token> tokens = new ArrayList<Token> ();
        for (Element elm : XtxReader.children (root, "token"))
        {
            tokens.add (new Token (elm.getAttribute ("name"), 0, XtxReader.intAttr (elm, "value"), null,
                                   XtxReader.attr (elm, "readable")));
        }
        return tokens;
    }

    private GrammarDoc[] readCases (Map<String, RhsDoc> rhsById)
    {
        // the grammar of each production of the grammar, for its name
        List<GrammarDoc> cases = new ArrayList<GrammarDoc> ();
        GrammarDoc last = null;
        for (Element elm : XtxReader.children (m_parser, "rule"))
        {
            String lhs = elm.getAttribute ("lhs");
            String internal = XtxReader.attr (elm, "internal");
            char type = internal == null ? 'n' : internal.charAt (0);
            if (last == null || !last.getRule ().equals (lhs))
            {
                last = new GrammarDoc (lhs);
                last.internalSetType (type);
                last.internalSetSymbol (XtxReader.intAttr (elm, "symbol"));
                cases.add (last);
            }
            int length = XtxReader.intAttr (elm, "length");
            RhsDoc rhs;
            if (internal != null)
            {
                rhs = new RhsDoc (length);
                rhs.setTerms (elm.getAttribute ("terms"));
            }
            else
            {
                RhsDoc source = rhsById.get (elm.getAttribute ("id"));
                if (source == null)
                {
                    throw new IllegalArgumentException ("no production has the id " + elm.getAttribute ("id"));
                }
                rhs = new RhsDoc ();
                rhs.setTerms (source.getTerms ());
                rhs.setAction (source.getAction ());
                String translated = XtxReader.attr (elm, "translated");
                if (translated != null)
                {
                    rhs.internalSetTranslatedTerms (translated);
                }
            }
            int value = XtxReader.intAttr (elm, "value");
            rhs.setCaseValue (value);
            int[] symbols = XtxReader.ints (elm.getAttribute ("symbols"));
            if (symbols.length != length)
            {
                throw new IllegalArgumentException ("rule " + value + " has " + symbols.length + " symbols, not " + length + ".");
            }
            rhs.setProperty ("Production", new Production (XtxReader.intAttr (elm, "symbol"), (short)value, symbols));
            last.addRhs (rhs);
        }
        return cases.toArray (new GrammarDoc[cases.size ()]);
    }

    public boolean getRecovery ()
    {
        return XtxReader.boolAttr (m_parser, "recovery");
    }

    public boolean getParseError ()
    {
        return XtxReader.boolAttr (m_parser, "parseerror");
    }

    public String getTable ()
    {
        return m_parser.getAttribute ("table");
    }

    public GrammarDoc[] getCases ()
    {
        return m_cases;
    }

    public int getCaseCount ()
    {
        return XtxReader.intAttr (m_stats, "cases");
    }

    public int[] getEcs ()
    {
        return m_arrays.get ("ecs");
    }

    public int[] getReverse ()
    {
        return m_arrays.get ("reverse");
    }

    public boolean getIgnoreList ()
    {
        return XtxReader.boolAttr (m_parser, "ignore");
    }

    public boolean getCaptureList ()
    {
        return XtxReader.boolAttr (m_parser, "capture");
    }

    public int getMaxTerminal ()
    {
        return XtxReader.intAttr (m_stats, "maxterminal");
    }

    public int getUsedTerminalCount ()
    {
        return XtxReader.intAttr (m_stats, "usedterminals");
    }

    public int getNonTerminalCount ()
    {
        return XtxReader.intAttr (m_stats, "nonterminals");
    }

    public int[] getRules ()
    {
        return m_arrays.get ("rules");
    }

    public int[] getLhs ()
    {
        return m_arrays.get ("lhs");
    }

    public Object getDfa ()
    {
        return m_dfa;
    }

    public int getPremulWidth ()
    {
        return getUsedTerminalCount () + getNonTerminalCount ();
    }

    public int[] getPremulTable ()
    {
        if (m_premulTable == null)
        {
            m_premulTable = ParserDFAInfo.getPremulTable (m_dfa.getTable (), getPremulWidth ());
        }
        return m_premulTable;
    }

    public String[] getSymbols ()
    {
        return m_symbols;
    }

    public Collection<Token> getTokens ()
    {
        return m_tokens;
    }

    public Collection<Token> getNamedTokens ()
    {
        return m_namedTokens;
    }

    /**
     * Gets the format of the value of each symbol, from the types in the
     * grammar.  The symbol values come from the XTX.
     *
     * @return  the formats by symbol value.
     */
    public Map<Integer, MessageFormat> getFormats ()
    {
        if (m_formats != null)
        {
            return m_formats;
        }
        Map<String, Integer> values = new HashMap<String, Integer> ();
        for (Token token : m_tokens)
        {
            values.put (token.name, token.value);
        }
        for (int i = 0; i < m_symbols.length; ++i)
        {
            if (!values.containsKey (m_symbols[i]))
            {
                values.put (m_symbols[i], i + TerminalUtils.INIT_MAX_TERMINALS + 1);
            }
        }
        m_formats = new HashMap<Integer, MessageFormat> ();
        int[] value = new int[1];
        for (TypeDoc typeDoc : m_parserDoc.getTypes ())
        {
            for (String name : typeDoc.getSymbols ())
            {
                value[0] = 0;
                if (name.startsWith ("'"))
                {
                    TerminalUtils.checkTerminalName (0, name, value, false, new HashMap<Integer, String> ());
                }
                if (value[0] > 0)
                {
                    m_formats.put (value[0], typeDoc.getFormat ());
                }
                else if (values.containsKey (name))
                {
                    m_formats.put (values.get (name), typeDoc.getFormat ());
                }
            }
        }
        return m_formats;
    }

    public int getShiftConflict ()
    {
        return XtxReader.intAttr (m_stats, "shiftreduce");
    }

    public int getReduceConflict ()
    {
        return XtxReader.intAttr (m_stats, "reducereduce");
    }

    public Object getProperty (String property)
    {
        return m_parserDoc.getProperty (property);
    }
}
