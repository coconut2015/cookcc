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
package org.yuanheng.cookcc;

import java.util.ArrayList;
import java.util.List;

import org.yuanheng.cookcc.interfaces.OptionHandler;

/**
 * An option that records the values passed to it.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class RecordingHandler implements OptionHandler
{
    final String m_option;
    final boolean m_requireArguments;
    final List<String> m_values = new ArrayList<String> ();

    RecordingHandler (String option, boolean requireArguments)
    {
        m_option = option;
        m_requireArguments = requireArguments;
    }

    public String getOption ()
    {
        return m_option;
    }

    public boolean requireArguments ()
    {
        return m_requireArguments;
    }

    public void handleOption (String value)
    {
        m_values.add (value);
    }

    public String toString ()
    {
        return m_option + "\thelp for " + m_option;
    }
}
