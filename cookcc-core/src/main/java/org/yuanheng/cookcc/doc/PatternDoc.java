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
package org.yuanheng.cookcc.doc;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author  Heng Yuan
 */
public class PatternDoc extends TreeDoc
{
    // atomic, so that grammars read on different threads at the same time get unique ids
    private final static AtomicInteger s_idCounter = new AtomicInteger ();

    private static int newId ()
    {
        return s_idCounter.incrementAndGet ();
    }

    private String m_pattern;
    private boolean m_nocase;
    private boolean m_bol;
    private int m_caseValue = -1;            // special value indicating no case value set, since we do get case 0.
    private boolean m_internal;
    private int m_trailContext;
    private boolean m_trailWholeChars;
    private String m_trailHead;
    private String m_trailTail;
    private boolean m_newLine;
    private List<PatternGroup> m_groups = Collections.emptyList ();
    private long m_lineNumber;
    private int m_precedence;

    public PatternDoc (boolean internal)
    {
        if (internal)
            m_precedence = Integer.MAX_VALUE;
        else
            m_precedence = newId ();
    }

    public int getPrecedence ()
    {
        return m_precedence;
    }

    public void setPattern (String pattern)
    {
        m_pattern = pattern;
    }

    public String getPattern ()
    {
        return m_pattern;
    }

    public boolean isNocase ()
    {
        return m_nocase;
    }

    public void setNocase (boolean nocase)
    {
        m_nocase = nocase;
    }

    public boolean isBOL ()
    {
        return m_bol;
    }

    public void setBOL (boolean bol)
    {
        m_bol = bol;
    }

    /**
     * Obtain the case value in the lexer.
     *
     * @return  the case value in the lexer.
     */
    public int getCaseValue ()
    {
        return m_caseValue;
    }

    /**
     * Set the case value in the lexer.  This function is for internal use.
     *
     * @param   caseValue
     *          Computed caes value in DFA.
     */
    public void setCaseValue (int caseValue)
    {
        m_caseValue = caseValue;
    }

    /**
     * Check if this pattern is internally generaeted.
     *
     * @return  if the rule is internally generated.
     */
    public boolean isInternal ()
    {
        return m_internal;
    }

    void setInternal ()
    {
        m_lineNumber = Integer.MAX_VALUE;
        m_internal = true;
    }

    /**
     * This is an internal function which is called after processing the pattern
     * to determine the trail context.
     *
     * @param   trailContext
     *          the trail context of the pattern.
     */
    public void setTrailContext (int trailContext)
    {
        m_trailContext = trailContext;
    }

    /**
     * Get the trail context of the pattern.
     *
     * @return  the trail context of the pattern.
     */
    public int getTrailContext ()
    {
        return m_trailContext;
    }

    public int getTrailLength ()
    {
        return m_trailContext >> 2;
    }

    /**
     * This is an internal function which is called after processing the pattern
     * to tell what its trail length counts.
     *
     * @param   wholeChars
     *          whether the trail length is in whole characters.
     */
    public void setTrailWholeChars (boolean wholeChars)
    {
        m_trailWholeChars = wholeChars;
    }

    /**
     * Checks if the trail length is in whole characters, which can be one or
     * two <code>char</code>s each.
     *
     * @return  true if the trail length is in whole characters.
     */
    public boolean isTrailWholeChars ()
    {
        return m_trailWholeChars;
    }

    /**
     * This is an internal function which is called after processing the pattern
     * to set the tables that find where the pattern ends, when neither the
     * pattern nor its trailing context has a fixed length.
     *
     * @param   head
     *          the DFA of the pattern, which reads forward.
     * @param   tail
     *          the DFA of the trailing context, which reads backward.
     */
    public void setTrailTables (String head, String tail)
    {
        m_trailHead = head;
        m_trailTail = tail;
    }

    /**
     * Gets the DFA of the pattern for finding where it ends, when neither the
     * pattern nor its trailing context has a fixed length.
     *
     * @return  the DFA of the pattern, or null if it is not needed.
     */
    public String getTrailHead ()
    {
        return m_trailHead;
    }

    /**
     * Gets the DFA of the trailing context for finding where the pattern ends,
     * when neither the pattern nor its trailing context has a fixed length.
     *
     * @return  the DFA of the trailing context, which reads backward, or null
     *          if it is not needed.
     */
    public String getTrailTail ()
    {
        return m_trailTail;
    }

    /**
     * This is an internal function which is called after processing the pattern
     * to tell if it can match a '\n'.
     *
     * @param   newLine
     *          whether the text that the pattern matches can have a '\n'.
     */
    public void setNewLine (boolean newLine)
    {
        m_newLine = newLine;
    }

    /**
     * Checks if the text that the pattern matches, including its trailing
     * context, can have a '\n'.  It is only known after the lexer has processed
     * the pattern.
     *
     * @return  true if the pattern can match a '\n'.
     */
    public boolean isNewLine ()
    {
        return m_newLine;
    }

    /**
     * This is an internal function which is called after processing the pattern
     * to set its named groups.
     *
     * @param   groups
     *          the named groups of the pattern.
     */
    public void setGroups (List<PatternGroup> groups)
    {
        m_groups = groups;
    }

    /**
     * Gets the named groups of the pattern.  They are only known after the
     * lexer has processed the pattern.
     *
     * @return  the named groups, or an empty list if there are none.
     */
    public List<PatternGroup> getGroups ()
    {
        return m_groups;
    }

    public long getLineNumber ()
    {
        return m_lineNumber;
    }

    public void setLineNumber (long lineNumber)
    {
        m_lineNumber = lineNumber;
    }
}
