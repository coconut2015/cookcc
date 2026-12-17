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
package org.yuanheng.cookcc.codegen;

import java.io.IOException;
import java.io.Writer;

/**
 * Counts the output lines and keeps the output text of one run.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class CountingWriter extends Writer
{
    private final Writer m_out;
    final StringBuilder m_text = new StringBuilder ();
    int m_line = 1;

    CountingWriter (Writer out)
    {
        m_out = out;
    }

    @Override
    public void write (char[] buffer, int offset, int length) throws IOException
    {
        for (int i = offset; i < offset + length; ++i)
        {
            if (buffer[i] == '\n')
            {
                ++m_line;
            }
        }
        m_text.append (buffer, offset, length);
        m_out.write (buffer, offset, length);
    }

    @Override
    public void flush () throws IOException
    {
        m_out.flush ();
    }

    @Override
    public void close () throws IOException
    {
        m_out.close ();
    }
}
