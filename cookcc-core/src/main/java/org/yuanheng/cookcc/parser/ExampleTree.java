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
package org.yuanheng.cookcc.parser;

/**
 * A node of a parse tree of an example input.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class ExampleTree
{
    final int m_symbol;
    /** the right side of the rule, or null for a symbol of the input */
    final ExampleTree[] m_children;
    /** whether this is the token with the conflict, or the rule that is reduced in it */
    final boolean m_conflict;

    ExampleTree (int symbol, ExampleTree[] children, boolean conflict)
    {
        m_symbol = symbol;
        m_children = children;
        m_conflict = conflict;
    }
}
