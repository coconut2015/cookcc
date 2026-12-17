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
package org.yuanheng.cookcc.dfa;

/**
 * The errors of a state in a compressed table, with the default value in the other columns.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class ErrorVector implements Comparable<ErrorVector>
{
    private short[] m_error;

    public ErrorVector (DFARow row, short defaultValue)
    {
        m_error = row.getStates ().clone ();

        // Like flex's templates, the error vector holds the default value on every
        // column that is not an error. Columns where the row differs from the default
        // are stored in the row itself, which is probed first, so they never reach
        // the error vector.
        for (int i = 0; i < m_error.length; ++i)
        {
            if (m_error[i] != 0)
            {
                m_error[i] = defaultValue;
            }
        }
    }

    public short[] getError ()
    {
        return m_error;
    }

    public void setError (short[] error)
    {
        m_error = error;
    }

    @Override
    public int compareTo (ErrorVector other)
    {
        int size = m_error.length;
        for (int i = 0; i < size; ++i)
        {
            if (m_error[i] != other.m_error[i])
            {
                return m_error[i] - other.m_error[i];
            }
        }
        return 0;
    }
}
