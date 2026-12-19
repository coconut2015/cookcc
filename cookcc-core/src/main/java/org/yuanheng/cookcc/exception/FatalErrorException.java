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
package org.yuanheng.cookcc.exception;

/**
 * Thrown by {@link org.yuanheng.cookcc.Main#run(String[])} when CookCC cannot generate its output.
 * The message is the one the command line prints after {@code error: }.  An exception made from a
 * message alone (an input error such as a bad option or an unclosed comment) has no cause; one
 * that wraps another exception keeps it as the cause.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class FatalErrorException extends RuntimeException
{
    private static final long serialVersionUID = 2894617094683466412L;

    private final boolean m_reported;

    public FatalErrorException (String msg)
    {
        this (msg, null, false);
    }

    public FatalErrorException (String msg, Throwable cause)
    {
        this (msg, cause, false);
    }

    /**
     * Creates an error that may already have been reported, such as in the
     * output of <code>-lang xtx</code>.
     *
     * @param   msg
     *          the message.
     * @param   cause
     *          the cause, or null.
     * @param   reported
     *          whether the error has been reported, so that the command line does not print it
     *          again.
     */
    public FatalErrorException (String msg, Throwable cause, boolean reported)
    {
        super (msg, cause);
        m_reported = reported;
    }

    /**
     * Checks if the error has already been reported, such as in the output of
     * <code>-lang xtx</code>.
     *
     * @return  true if the command line should not print the error.
     */
    public boolean isReported ()
    {
        return m_reported;
    }
}
