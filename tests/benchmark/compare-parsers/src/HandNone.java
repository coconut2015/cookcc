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
package bench;

/** Gives the tokens of an array to the handwritten parser that checks the syntax. */
class HandNone extends handnone.Sql
{
    private final int[] m_types;
    private final String[] m_values;
    private int m_pos;

    HandNone (int[] types, String[] values)
    {
        m_types = types;
        m_values = values;
    }

    @Override
    protected void next ()
    {
        int pos = m_pos++;
        m_type = m_types[pos];
        m_value = m_values[pos];
    }
}
