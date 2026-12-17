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

import freemarker.core.Environment;

/**
 * The markers that one run has passed.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class TemplateRecorder
{
    final CountingWriter m_writer;
    final StringBuilder m_hits = new StringBuilder ();

    TemplateRecorder (CountingWriter writer)
    {
        m_writer = writer;
    }

    void hit (int templateLine)
    {
        int outputLine = -1;
        Environment env = Environment.getCurrentEnvironment ();
        // output captured elsewhere (for example in a variable) has no line
        if (env != null && env.getOut () == m_writer)
        {
            outputLine = m_writer.m_line;
        }
        m_hits.append ("hit ").append (templateLine).append (' ').append (outputLine).append ('\n');
    }
}
