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
package org.yuanheng.cookcc.dfa;

import java.io.IOException;
import java.util.Collection;
import java.util.Comparator;
import java.util.TreeSet;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.doc.*;
import org.yuanheng.cookcc.lexer.Lexer;
import org.yuanheng.cookcc.parser.Token;

/**
 * @author  Heng Yuan
 */
public class LexerDFAInfo
{
    private final static Comparator<RuleDoc> s_ruleComparator = new Comparator<RuleDoc> ()
    {
        @Override
        public int compare (RuleDoc o1, RuleDoc o2)
        {
            return o1.getId () - o2.getId ();
        }
    };

    public static LexerDFAInfo getLexerDFAInfo (Document doc, OptionMap options) throws IOException
    {
        return new LexerDFAInfo (doc.getLexer (), Lexer.getLexer (doc, options));
    }

    private final LexerDoc m_lexerDoc;
    private final Lexer m_lexer;
    private Object m_dfa;
    private int[] m_ecs;
    private int[] m_premulEcs;
    private int[] m_ecsRuns;
    private int[] m_premulEcsRuns;
    private int[] m_premulTable;

    private LexerDFAInfo (LexerDoc lexerDoc, Lexer lexer)
    {
        m_lexerDoc = lexerDoc;
        m_lexer = lexer;
    }

    public int getEof ()
    {
        return m_lexer.getCCL ().EOF;
    }

    public boolean getYywrap ()
    {
        return m_lexerDoc.isYywrap ();
    }

    /**
     * Checks if the lexer matches the bytes of UTF-8 text.
     *
     * @return  true if the input is UTF-8.
     */
    public boolean isUtf8 ()
    {
        return m_lexer.isUtf8 ();
    }

    public int getMaxSymbol ()
    {
        return m_lexer.getCCL ().MAX_SYMBOL;
    }

    public boolean getBol ()
    {
        return m_lexerDoc.isBol () || m_lexer.hasBolStates ();
    }

    public boolean getBolStates ()
    {
        return m_lexer.hasBolStates ();
    }

    public int[] getAccept ()
    {
        return m_lexer.getDFA ().getAccepts ();
    }

    public boolean getEob ()
    {
        return m_lexer.isEob ();
    }

    public int[] getNul ()
    {
        return m_lexer.getNulTransitions ();
    }

    public int getEobCase ()
    {
        return m_lexer.getEobCase ();
    }

    public int[] getEcs ()
    {
        if (m_ecs == null)
            m_ecs = m_lexer.getECS ().getGroups ().clone ();
        return m_ecs;
    }

    /**
     * Gets the equivalent character classes for a table with pre-multiplied
     * row offsets ({@link #getPremulTable}).  Each class is one more than in
     * {@link #getEcs}, since column 0 of each row holds the accept value.
     *
     * @return  the character classes, each plus 1.
     */
    public int[] getPremulEcs ()
    {
        if (m_premulEcs == null)
        {
            m_premulEcs = getPremulEcs (getEcs ());
        }
        return m_premulEcs;
    }

    /**
     * Gets {@link #getEcs} as runs.
     *
     * @return  the runs, or null to store the table as is.
     * @see     RunLengths#encode
     */
    public int[] getEcsRuns ()
    {
        if (m_ecsRuns == null)
        {
            m_ecsRuns = RunLengths.encode (getEcs ());
        }
        return m_ecsRuns;
    }

    /**
     * Gets {@link #getPremulEcs} as runs.
     *
     * @return  the runs, or null to store the table as is.
     * @see     RunLengths#encode
     */
    public int[] getPremulEcsRuns ()
    {
        if (m_premulEcsRuns == null)
        {
            m_premulEcsRuns = RunLengths.encode (getPremulEcs ());
        }
        return m_premulEcsRuns;
    }

    /**
     * Gets the equivalent character classes for a table with pre-multiplied
     * row offsets: each class plus 1.
     *
     * @param   ecs
     *          the character classes.
     * @return  the character classes, each plus 1.
     */
    public static int[] getPremulEcs (int[] ecs)
    {
        int[] premulEcs = new int[ecs.length];
        for (int i = 0; i < ecs.length; ++i)
        {
            premulEcs[i] = ecs[i] + 1;
        }
        return premulEcs;
    }

    /**
     * Gets the width of a row in {@link #getPremulTable}: the number of
     * columns of the ecs or full table, plus 1 for the accept value.
     *
     * @return  the width of each row.
     */
    public int getPremulWidth ()
    {
        if ("ecs".equals (getTable ()))
        {
            return getEcsGroupCount () + 1;
        }
        return m_lexer.getCCL ().MAX_SYMBOL + 2;
    }

    /**
     * Gets the ecs or full DFA table as one flat array, for lexers that store
     * each state as its row offset (state * width) so that a transition is a
     * single array lookup.  Row i starts at i * width.  Column 0 holds the
     * accept value of state i, and column j + 1 the state reached on input
     * column j.  The states are state numbers here; the generated lexer
     * multiplies them by the width when it loads the table, which keeps the
     * table data in the generated code as small as the char[][] form.
     *
     * @return  the flat table.
     */
    public int[] getPremulTable ()
    {
        if (m_premulTable == null)
        {
            int[][] rows = "ecs".equals (getTable ()) ? ((ECSTable)getDfa ()).getTable () : ((FullTable)getDfa ()).getTable ();
            m_premulTable = getPremulTable (rows, getAccept (), getPremulWidth ());
        }
        return m_premulTable;
    }

    /**
     * Gets an ecs or full DFA table as one flat array with the accept value
     * of each state in column 0 (see {@link #getPremulTable ()}).
     *
     * @param   rows
     *          the rows of the table.
     * @param   accept
     *          the accept value of each state.
     * @param   width
     *          the width of each row.
     * @return  the flat table.
     */
    public static int[] getPremulTable (int[][] rows, int[] accept, int width)
    {
        int[] table = new int[rows.length * width];
        for (int i = 0; i < rows.length; ++i)
        {
            int offset = i * width;
            table[offset] = accept[i];
            System.arraycopy (rows[i], 0, table, offset + 1, width - 1);
        }
        return table;
    }

    public int getEcsGroupCount ()
    {
        return m_lexer.getECS ().getGroupCount ();
    }

    public String[] getStates ()
    {
        LexerStateDoc[] lexerStates = m_lexer.getLexerStates ();
        String[] states = new String[lexerStates.length];
        for (int i = 0; i < lexerStates.length; ++i)
            states[i] = lexerStates[i].getName ();
        return states;
    }

    public int[] getBegins ()
    {
        return m_lexer.getBeginLocations ().clone ();
    }

    public int getCaseCount ()
    {
        return m_lexer.getCaseCount ();
    }

    public boolean isLineMode ()
    {
        return m_lexerDoc.isLineMode ();
    }

    public boolean isPosition ()
    {
        return m_lexerDoc.isPosition ();
    }

    public boolean getBackup ()
    {
        return m_lexer.hasBackup ();
    }

    public RuleDoc[] getCases ()
    {
        TreeSet<RuleDoc> rules = new TreeSet<RuleDoc> (s_ruleComparator);

        LexerStateDoc[] lexerStates = m_lexerDoc.getLexerStates ();
        for (LexerStateDoc lexerState : lexerStates)
        {
            for (RuleDoc rule : lexerState.getRules ())
                rules.add (rule);
        }
        return rules.toArray (new RuleDoc[rules.size ()]);
    }

    /**
     * Checks if any pattern has named groups.
     *
     * @return  true if the lexer needs the code for named groups.
     */
    public boolean getGroups ()
    {
        return hasGroups (getCases ());
    }

    /**
     * Checks if any pattern has named groups.
     *
     * @param   cases
     *          the lexer rules.
     * @return  true if the lexer needs the code for named groups.
     */
    public static boolean hasGroups (RuleDoc[] cases)
    {
        for (RuleDoc rule : cases)
        {
            for (PatternDoc pattern : rule.getPatterns ())
            {
                if (!pattern.getGroups ().isEmpty ())
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Checks if any named group has to be searched for in the matched text.
     *
     * @return  true if the lexer needs the code for the search.
     */
    public boolean getGroupScans ()
    {
        return hasGroupScans (getCases ());
    }

    /**
     * Checks if any named group has to be searched for in the matched text.
     *
     * @param   cases
     *          the lexer rules.
     * @return  true if the lexer needs the code for the search.
     */
    public static boolean hasGroupScans (RuleDoc[] cases)
    {
        for (RuleDoc rule : cases)
        {
            for (PatternDoc pattern : rule.getPatterns ())
            {
                for (PatternGroup group : pattern.getGroups ())
                {
                    if (!group.getStart ().getScans ().isEmpty () ||
                        !group.getEnd ().getScans ().isEmpty ())
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Checks if any pattern has trailing context where neither part has a
     * fixed length.
     *
     * @return  true if the lexer needs the code that finds where such a
     *          pattern ends.
     */
    public boolean getTrailSplits ()
    {
        return hasTrailSplits (getCases ());
    }

    /**
     * Checks if any pattern has trailing context where neither part has a
     * fixed length.
     *
     * @param   cases
     *          the lexer rules.
     * @return  true if the lexer needs the code that finds where such a
     *          pattern ends.
     */
    public static boolean hasTrailSplits (RuleDoc[] cases)
    {
        for (RuleDoc rule : cases)
        {
            for (PatternDoc pattern : rule.getPatterns ())
            {
                if (pattern.getTrailHead () != null)
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Checks if the place of any named group is a number of whole characters
     * from another place.
     *
     * @return  true if the lexer needs the code to count whole characters.
     */
    public boolean getGroupWholeChars ()
    {
        return hasGroupWholeChars (getCases ());
    }

    /**
     * Checks if the place of any named group is a number of whole characters
     * from another place.
     *
     * @param   cases
     *          the lexer rules.
     * @return  true if the lexer needs the code to count whole characters.
     */
    public static boolean hasGroupWholeChars (RuleDoc[] cases)
    {
        for (RuleDoc rule : cases)
        {
            for (PatternDoc pattern : rule.getPatterns ())
            {
                for (PatternGroup group : pattern.getGroups ())
                {
                    if (hasWholeChars (group.getStart ()) || hasWholeChars (group.getEnd ()))
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasWholeChars (GroupPosition position)
    {
        if (position.isWholeChars ())
        {
            return true;
        }
        for (GroupScan scan : position.getScans ())
        {
            if (scan.isWholeChars ())
            {
                return true;
            }
        }
        return false;
    }

    public String getTable ()
    {
        return m_lexerDoc.getTable ();
    }

    public Object getDfa ()
    {
        if (m_dfa != null)
            return m_dfa;
        String table = getTable ();
        if ("ecs".equals (table))
            m_dfa = new ECSTable (m_lexer);
        else if ("full".equals (table))
            m_dfa = new FullTable (m_lexer);
        else if ("compressed".equals (table))
            m_dfa = new CompressedTable (m_lexer);
        return m_dfa;
    }

    public Collection<Token> getTokens ()
    {
        return m_lexer.getTokens ();
    }
}
