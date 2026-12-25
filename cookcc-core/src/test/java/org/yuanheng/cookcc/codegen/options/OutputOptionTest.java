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
package org.yuanheng.cookcc.codegen.options;

import java.io.*;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests where the generated text goes, and that a failure to write it is
 * reported.
 *
 * @author  Heng Yuan
 */
public class OutputOptionTest
{
    @TempDir
    public File m_folder;

    private static void write (OutputOption option, OutputStream console) throws IOException
    {
        write (option, new PrintStream (console));
    }

    private static void write (OutputOption option, PrintStream console) throws IOException
    {
        PrintStream out = System.out;
        System.setOut (console);
        try
        {
            option.write ("text \u00e9\n");
        }
        finally
        {
            System.setOut (out);
        }
    }

    @Test
    public void testConsole () throws IOException
    {
        ByteArrayOutputStream console = new ByteArrayOutputStream ();
        write (new OutputOption (), console);
        Assertions.assertEquals ("text \u00e9\n", console.toString ("UTF-8"));
    }

    /**
     * Fails when the text is written, as on a full disk, or only when it is
     * flushed.
     */
    @Test
    public void testConsoleFailure ()
    {
        for (final boolean onFlush : new boolean[]{ false, true })
        {
            OutputStream full = new OutputStream ()
            {
                @Override
                public void write (int b) throws IOException
                {
                    if (!onFlush)
                    {
                        throw new IOException ("No space left on device");
                    }
                }

                @Override
                public void flush () throws IOException
                {
                    throw new IOException ("No space left on device");
                }
            };
            IOException ex = Assertions.assertThrows (IOException.class, () -> write (new OutputOption (), full));
            Assertions.assertEquals ("Unable to write to the standard output.", ex.getMessage ());
        }
    }

    /**
     * With an output file, the state of the console does not matter.
     */
    @Test
    public void testFile () throws Exception
    {
        File file = new File (m_folder, "output.txt");
        OutputOption option = new OutputOption ();
        option.handleOption (file.getPath ());
        PrintStream console = new PrintStream (new OutputStream ()
        {
            @Override
            public void write (int b) throws IOException
            {
                throw new IOException ("No space left on device");
            }
        });
        console.write ('a');
        Assertions.assertTrue (console.checkError ());
        write (option, console);
        Assertions.assertEquals ("text \u00e9\n", new String (Files.readAllBytes (file.toPath ()), "UTF-8"));
    }

    @Test
    public void testFileFailure ()
    {
        OutputOption option = new OutputOption ();
        option.setOutput (new File (m_folder, "missing/output.txt"));
        Assertions.assertThrows (IOException.class, () -> option.write ("text"));
    }
}
