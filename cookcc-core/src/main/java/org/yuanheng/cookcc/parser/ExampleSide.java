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
 * The parser stack of one choice in an {@link ExampleStep}: the first symbols of the path to the
 * conflict, and the elements added since.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class ExampleSide
{
    /** the rule that this choice reduces, until that is done; null if it shifts */
    final Production m_reduce;
    final int m_pathSize;
    final ExampleNode m_top;

    ExampleSide (Production reduce, int pathSize, ExampleNode top)
    {
        m_reduce = reduce;
        m_pathSize = pathSize;
        m_top = top;
    }

    int getTopSize ()
    {
        return m_top == null ? 0 : m_top.m_size;
    }
}
