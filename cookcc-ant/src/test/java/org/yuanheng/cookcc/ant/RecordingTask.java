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

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.tools.ant.types.Commandline;

/**
 * A task that records the commands instead of executing them.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class RecordingTask extends Task
{
    final List<String> executables = new ArrayList<String> ();
    final List<List<String>> commands = new ArrayList<List<String>> ();
    boolean fail;

    @Override
    protected String getCookCCPath ()
    {
        return TaskTest.COOKCC_PATH;
    }

    @Override
    protected boolean executeCmd (Commandline cmd)
    {
        executables.add (new File (cmd.getExecutable ()).getName ());
        commands.add (Arrays.asList (cmd.getArguments ()));
        // executeCmd returns true on failure.
        return fail;
    }
}
