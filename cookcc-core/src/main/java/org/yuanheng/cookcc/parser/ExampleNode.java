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
 * An element of a parser stack in the search for an example input.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class ExampleNode
{
    final ExampleNode m_below;
    final int m_state;
    final ExampleTree m_tree;
    final int m_size;

    ExampleNode (ExampleNode below, int state, ExampleTree tree)
    {
        m_below = below;
        m_state = state;
        m_tree = tree;
        m_size = below == null ? 1 : below.m_size + 1;
    }
}
