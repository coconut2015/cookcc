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
package org.yuanheng.cookcc.ant;

import java.util.ArrayList;
import java.util.List;

import org.apache.tools.ant.Project;

/**
 * A task that records the messages it logs.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class LoggingTask extends Task
{
    final List<String> errors = new ArrayList<String> ();
    final List<String> warnings = new ArrayList<String> ();

    @Override
    public void log (String msg, int msgLevel)
    {
        if (msgLevel == Project.MSG_ERR)
            errors.add (msg);
        else if (msgLevel == Project.MSG_WARN)
            warnings.add (msg);
    }
}
