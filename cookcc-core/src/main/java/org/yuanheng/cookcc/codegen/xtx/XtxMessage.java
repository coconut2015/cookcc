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
package org.yuanheng.cookcc.codegen.xtx;

import java.util.List;

/**
 * An error or a warning in an XTX document.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class XtxMessage
{
    private final boolean m_error;
    private final String m_section;
    private final String m_type;
    private final String m_text;
    private String m_callerId;
    private int m_offset = -1;
    private long m_line;
    private int m_column;

    /**
     * Creates a message.
     *
     * @param   error
     *          true for an error, false for a warning.
     * @param   section
     *          input, lexer, parser, grammar or internal.
     * @param   type
     *          the kind of message, such as unreachable.
     * @param   text
     *          the message.
     */
    public XtxMessage (boolean error, String section, String type, String text)
    {
        m_error = error;
        m_section = section;
        m_type = type;
        m_text = text;
    }

    /**
     * Checks if a list of messages has an error.
     *
     * @param   messages
     *          the messages.
     * @return  true if any of them is an error.
     */
    public static boolean hasError (List<XtxMessage> messages)
    {
        for (XtxMessage message : messages)
        {
            if (message.isError ())
            {
                return true;
            }
        }
        return false;
    }

    public boolean isError ()
    {
        return m_error;
    }

    public String getSection ()
    {
        return m_section;
    }

    public String getType ()
    {
        return m_type;
    }

    public String getText ()
    {
        return m_text;
    }

    public String getCallerId ()
    {
        return m_callerId;
    }

    public XtxMessage setCallerId (String callerId)
    {
        m_callerId = callerId;
        return this;
    }

    /**
     * Gets the position in the pattern or production text that the message
     * is about.
     *
     * @return  the 0-based position in chars, or -1 if there is none.
     */
    public int getOffset ()
    {
        return m_offset;
    }

    public XtxMessage setOffset (int offset)
    {
        m_offset = offset;
        return this;
    }

    public long getLine ()
    {
        return m_line;
    }

    public int getColumn ()
    {
        return m_column;
    }

    public XtxMessage setPosition (long line, int column)
    {
        m_line = line;
        m_column = column;
        return this;
    }
}
