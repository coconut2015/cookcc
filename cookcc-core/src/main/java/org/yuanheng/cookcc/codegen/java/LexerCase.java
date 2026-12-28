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
package org.yuanheng.cookcc.codegen.java;

import java.util.Set;

import org.yuanheng.cookcc.doc.PatternDoc;
import org.yuanheng.cookcc.doc.RuleDoc;
import org.yuanheng.cookcc.util.ActionUtils;

/**
 * A pattern and its action, for the template.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 * @see     LexerActions
 */
public class LexerCase
{
    // the largest sizes of what comes before the action
    private final static int TRAIL = 48;
    private final static int GROUPS = 16;
    private final static int NEW_LINE = 12;

    private final RuleDoc m_rule;
    private final PatternDoc m_pattern;

    LexerCase (RuleDoc rule, PatternDoc pattern)
    {
        m_rule = rule;
        m_pattern = pattern;
    }

    /**
     * Checks if the action may use local variables of lexerprolog.
     *
     * @param   names
     *          the names of the variables.
     * @return  true if the action has to be in yyLex ().
     */
    boolean isUsing (Set<String> names)
    {
        return !m_rule.getInternal () && ActionUtils.hasName (m_rule.getAction (), names);
    }

    /**
     * Estimates the size of the bytecode for the pattern, without the labels.
     *
     * @return  the estimated number of bytes.
     */
    int getSize ()
    {
        int size = NEW_LINE;
        if (!m_rule.getInternal ())
        {
            size = ParserActions.estimateCode (m_rule.getAction ());
            size += m_pattern.isNewLine () || m_pattern.getTrailContext () != 0 ? NEW_LINE : 0;
            size += m_pattern.getTrailContext () != 0 || m_pattern.getTrailHead () != null ? TRAIL : 0;
            size += m_pattern.getGroups ().isEmpty () ? 0 : GROUPS;
        }
        return size;
    }

    public RuleDoc getRule ()
    {
        return m_rule;
    }

    public PatternDoc getPattern ()
    {
        return m_pattern;
    }
}
