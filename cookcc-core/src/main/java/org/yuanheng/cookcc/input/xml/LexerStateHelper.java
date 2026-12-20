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
package org.yuanheng.cookcc.input.xml;

import org.yuanheng.cookcc.doc.LexerDoc;
import org.yuanheng.cookcc.doc.RuleDoc;

import cookxml.core.interfaces.NoAdd;

/**
 * @author  Heng Yuan
 */
public class LexerStateHelper implements NoAdd
{
    private String m_name;

    public LexerStateHelper (LexerDoc lexer)
    {
    }

    public void setName (String name)
    {
        m_name = name;
    }

    public void add (RuleDoc ruleDoc)
    {
        checkName ();
        ruleDoc.addStates (m_name);
    }

    /**
     * Checks that there is at least one state name.
     */
    void checkName ()
    {
        if (m_name == null || m_name.replace (',', ' ').trim ().length () == 0)
        {
            throw new IllegalArgumentException ("<state> needs a name");
        }
    }
}
