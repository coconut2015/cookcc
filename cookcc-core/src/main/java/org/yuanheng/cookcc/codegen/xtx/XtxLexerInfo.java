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

import org.w3c.dom.Element;

import org.yuanheng.cookcc.dfa.LexerDFAInfo;
import org.yuanheng.cookcc.dfa.RunLengths;
import org.yuanheng.cookcc.doc.*;
import org.yuanheng.cookcc.parser.Token;
import org.yuanheng.cookcc.util.TerminalUtils;

/**
 * The lexer of an XTX document, with the same properties as
 * {@link LexerDFAInfo}, so that the code generator templates can read it.
 * Everything comes from the XTX except the code: the action and pattern text
 * of each case come from the grammar, found by the id of the case, as a code
 * generator for another language would find them in its own source.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class XtxLexerInfo
{
    private final Element m_lexer;
    private final Map<String, int[]> m_arrays;
    private final XtxTable m_dfa;
    private final RuleDoc[] m_cases;
    private final String[] m_states;
    private final int[] m_begins;
    private final List<Token> m_tokens;
    private final Element m_stats;
    private int[] m_premulEcs;
    private int[] m_ecsRuns;
    private int[] m_premulEcsRuns;
    private int[] m_premulTable;

    /**
     * Reads the lexer of an XTX document.
     *
     * @param   root
     *          the XTX root element.
     * @param   doc
     *          the grammar, for the code.
     * @param   patterns
     *          the patterns of the grammar by their id.
     * @param   unicode
     *          whether the lexer reads Unicode characters.
     */
    public XtxLexerInfo (Element root, Document doc, Map<String, PatternDoc> patterns, boolean unicode)
    {
        m_lexer = XtxReader.child (root, "lexer");
        m_stats = XtxReader.child (m_lexer, "stats");
        m_arrays = XtxReader.arrays (m_lexer);
        m_dfa = new XtxTable (m_arrays, XtxReader.rows (m_lexer, "next"), XtxReader.intAttr (m_stats, "states"), 0, 0);
        m_tokens = new ArrayList<Token> ();
        for (Token token : XtxParserInfo.readTokens (root))
        {
            if (token.value > TerminalUtils.INIT_MAX_TERMINALS)
            {
                m_tokens.add (token);
            }
        }

        List<Element> states = XtxReader.children (m_lexer, "state");
        m_states = new String[states.size ()];
        m_begins = new int[states.size ()];
        for (int i = 0; i < m_states.length; ++i)
        {
            m_states[i] = states.get (i).getAttribute ("name");
            m_begins[i] = XtxReader.intAttr (states.get (i), "begin");
        }
        m_cases = readCases (doc.getLexer (), patterns, unicode);
    }

    private RuleDoc[] readCases (LexerDoc lexerDoc, Map<String, PatternDoc> patterns, boolean unicode)
    {
        // the rule of each pattern of the grammar, for its action
        Map<PatternDoc, RuleDoc> ruleOf = new HashMap<PatternDoc, RuleDoc> ();
        for (LexerStateDoc state : lexerDoc.getLexerStates ())
        {
            for (RuleDoc rule : state.getRules ())
            {
                for (PatternDoc pattern : rule.getPatterns ())
                {
                    ruleOf.put (pattern, rule);
                }
            }
        }

        List<RuleDoc> cases = new ArrayList<RuleDoc> ();
        RuleDoc internal = null;
        RuleDoc last = null;
        RuleDoc lastSource = null;
        for (Element elm : XtxReader.children (m_lexer, "case"))
        {
            String kind = XtxReader.attr (elm, "internal");
            PatternDoc pattern;
            if (kind != null)
            {
                if (internal == null)
                {
                    internal = RuleDoc.createInternalRule (lexerDoc, unicode, false);
                    cases.add (internal);
                }
                pattern = null;
                for (PatternDoc p : internal.getPatterns ())
                {
                    if (kind.equals (XtxWriter.getInternalKind (p)))
                    {
                        pattern = p;
                    }
                }
                if (pattern == null)
                {
                    throw new IllegalArgumentException ("unknown internal case: " + kind);
                }
                last = null;
                lastSource = null;
            }
            else
            {
                PatternDoc source = patterns.get (elm.getAttribute ("id"));
                if (source == null)
                {
                    throw new IllegalArgumentException ("no pattern has the id " + elm.getAttribute ("id"));
                }
                RuleDoc sourceRule = ruleOf.get (source);
                if (sourceRule != lastSource)
                {
                    last = new RuleDoc (lexerDoc);
                    last.setAction (sourceRule.getAction ());
                    lastSource = sourceRule;
                    cases.add (last);
                }
                pattern = new PatternDoc (false);
                pattern.setPattern (source.getPattern ());
                last.addPattern (pattern);
            }
            readCase (elm, pattern);
        }
        return cases.toArray (new RuleDoc[cases.size ()]);
    }

    private static void readCase (Element elm, PatternDoc pattern)
    {
        pattern.setCaseValue (XtxReader.intAttr (elm, "value"));
        pattern.setNewLine (XtxReader.boolAttr (elm, "newline"));
        Element trail = XtxReader.child (elm, "trail");
        if (trail != null)
        {
            int length = XtxReader.intAttr (trail, "length");
            pattern.setTrailContext ((length << 2) | ("start".equals (trail.getAttribute ("from")) ? 0x01 : 0x02));
            pattern.setTrailWholeChars (XtxReader.boolAttr (trail, "wholechars"));
        }
        Element split = XtxReader.child (elm, "trailsplit");
        if (split != null)
        {
            pattern.setTrailContext (0x03);
            pattern.setTrailTables (XtxReader.chars (XtxReader.child (split, "head").getTextContent ()),
                                    XtxReader.chars (XtxReader.child (split, "tail").getTextContent ()));
        }
        List<PatternGroup> groups = new ArrayList<PatternGroup> ();
        for (Element group : XtxReader.children (elm, "group"))
        {
            groups.add (new PatternGroup (group.getAttribute ("name"),
                                          readPosition (XtxReader.child (group, "start")),
                                          readPosition (XtxReader.child (group, "end"))));
        }
        pattern.setGroups (groups);
    }

    private static GroupPosition readPosition (Element elm)
    {
        int offset = XtxReader.intAttr (elm, "offset");
        boolean wholeChars = XtxReader.boolAttr (elm, "wholechars");
        GroupPosition position = "end".equals (elm.getAttribute ("from")) ?
                                 GroupPosition.atEnd (offset, wholeChars) : GroupPosition.atStart (offset, wholeChars);
        for (Element scan : XtxReader.children (elm, "scan"))
        {
            position = position.scan (XtxReader.chars (scan.getAttribute ("chars")));
            int skip = XtxReader.intAttr (scan, "skip");
            boolean scanWholeChars = XtxReader.boolAttr (scan, "wholechars");
            if (skip != 0 || scanWholeChars)
            {
                position = position.skip (skip, scanWholeChars);
            }
        }
        return position;
    }

    public int getEof ()
    {
        return XtxReader.intAttr (m_stats, "eof");
    }

    public boolean getYywrap ()
    {
        return XtxReader.boolAttr (m_lexer, "yywrap");
    }

    public int getMaxSymbol ()
    {
        return XtxReader.intAttr (m_stats, "maxsymbol");
    }

    public boolean getBol ()
    {
        return XtxReader.boolAttr (m_lexer, "bol");
    }

    public boolean getBolStates ()
    {
        return XtxReader.boolAttr (m_lexer, "bolstates");
    }

    public int[] getAccept ()
    {
        return m_arrays.get ("accept");
    }

    public boolean getEob ()
    {
        return XtxReader.boolAttr (m_lexer, "eob");
    }

    public int[] getNul ()
    {
        return m_arrays.get ("nul");
    }

    public int getEobCase ()
    {
        return getEob () ? XtxReader.intAttr (m_stats, "eobcase") : 0;
    }

    public int[] getEcs ()
    {
        return m_arrays.get ("ecs");
    }

    public int[] getPremulEcs ()
    {
        if (m_premulEcs == null)
        {
            m_premulEcs = LexerDFAInfo.getPremulEcs (getEcs ());
        }
        return m_premulEcs;
    }

    public int[] getEcsRuns ()
    {
        if (m_ecsRuns == null)
        {
            m_ecsRuns = RunLengths.encode (getEcs ());
        }
        return m_ecsRuns;
    }

    public int[] getPremulEcsRuns ()
    {
        if (m_premulEcsRuns == null)
        {
            m_premulEcsRuns = RunLengths.encode (getPremulEcs ());
        }
        return m_premulEcsRuns;
    }

    public int getPremulWidth ()
    {
        if ("ecs".equals (getTable ()))
        {
            return getEcsGroupCount () + 1;
        }
        return getMaxSymbol () + 2;
    }

    public int[] getPremulTable ()
    {
        if (m_premulTable == null)
        {
            m_premulTable = LexerDFAInfo.getPremulTable (m_dfa.getTable (), getAccept (), getPremulWidth ());
        }
        return m_premulTable;
    }

    public int getEcsGroupCount ()
    {
        return XtxReader.intAttr (m_stats, "classes");
    }

    public String[] getStates ()
    {
        return m_states.clone ();
    }

    public int[] getBegins ()
    {
        return m_begins.clone ();
    }

    public int getCaseCount ()
    {
        return XtxReader.intAttr (m_stats, "cases");
    }

    public boolean isLineMode ()
    {
        return XtxReader.boolAttr (m_lexer, "linemode");
    }

    public boolean isPosition ()
    {
        return XtxReader.boolAttr (m_lexer, "position");
    }

    public boolean getBackup ()
    {
        return XtxReader.boolAttr (m_lexer, "backup");
    }

    public RuleDoc[] getCases ()
    {
        return m_cases;
    }

    public boolean getGroups ()
    {
        return LexerDFAInfo.hasGroups (m_cases);
    }

    public boolean getGroupScans ()
    {
        return LexerDFAInfo.hasGroupScans (m_cases);
    }

    public boolean getTrailSplits ()
    {
        return LexerDFAInfo.hasTrailSplits (m_cases);
    }

    public boolean getGroupWholeChars ()
    {
        return LexerDFAInfo.hasGroupWholeChars (m_cases);
    }

    public String getTable ()
    {
        return m_lexer.getAttribute ("table");
    }

    public Object getDfa ()
    {
        return m_dfa;
    }

    public Collection<Token> getTokens ()
    {
        return m_tokens;
    }
}
