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

    public FatalErrorException (String msg)
    {
        super (msg);
    }

    public FatalErrorException (String msg, Throwable cause)
    {
        super (msg, cause);
    }
}
