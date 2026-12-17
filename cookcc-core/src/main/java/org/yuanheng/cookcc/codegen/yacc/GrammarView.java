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

import java.util.List;

/**
 * Template view model for one grammar rule.
 *
 * @author  Heng Yuan
 */
public class GrammarView
{
    private final String m_rule;
    private final List<RhsView> m_rhs;

    public GrammarView (String rule, List<RhsView> rhs)
    {
        m_rule = rule;
        m_rhs = rhs;
    }

    public String getRule ()
    {
        return m_rule;
    }

    public List<RhsView> getRhs ()
    {
        return m_rhs;
    }
}
