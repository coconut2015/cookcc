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
package org.yuanheng.cookcc.codegen.yacc;

/**
 * Template view model for one right-hand side of a grammar rule.
 *
 * @author  Heng Yuan
 */
public class RhsView
{
    private final String m_terms;
    private final String m_precedence;
    private final String m_action;

    public RhsView (String terms, String precedence, String action)
    {
        m_terms = terms;
        m_precedence = precedence;
        m_action = action;
    }

    public String getTerms ()
    {
        return m_terms;
    }

    public String getPrecedence ()
    {
        return m_precedence;
    }

    public String getAction ()
    {
        return m_action;
    }
}
