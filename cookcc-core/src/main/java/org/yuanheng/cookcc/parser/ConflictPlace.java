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
 * A state and a token with a conflict.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class ConflictPlace
{
    final int m_state;
    final int m_token;
    /** the two choices: the rules to reduce, or null for a shift */
    final Production m_first;
    final Production m_second;

    ConflictPlace (int state, int token, Production first, Production second)
    {
        m_state = state;
        m_token = token;
        m_first = first;
        m_second = second;
    }
}
