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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.exception.FatalErrorException;

/**
 * Tests that {@link Main#run(String[])} reports errors by throwing instead of exiting the JVM.
 * If it exited, the test JVM would stop and the build would fail.
 *
 * @author Heng Yuan
 */
public class MainTest
{
	@TempDir
	File m_tempDir;

	private File writeFile (String name, String content) throws IOException
	{
		File file = new File (m_tempDir, name);
		OutputStream os = new FileOutputStream (file);
		try
		{
			os.write (content.getBytes ("UTF-8"));
		}
		finally
		{
			os.close ();
		}
		return file;
	}

	@Test
	public void testUnknownFileType () throws IOException
	{
		File file = writeFile ("grammar.txt", "");
		FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
			() -> Main.run (new String[]{ file.getPath () }));
		Assertions.assertEquals ("unknown file type: " + file.getPath (), ex.getMessage ());
		Assertions.assertNull (ex.getCause ());
	}

	@Test
	public void testYaccInputError () throws IOException
	{
		// the yacc reader used to call System.exit on an input error
		File file = writeFile ("grammar.y", "/* E1: unclosed block comment */\n\n/* never closed\n");
		FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
			() -> Main.run (new String[]{ file.getPath () }));
		Assertions.assertEquals ("[4]: unclosed block comment", ex.getMessage ());
		Assertions.assertNull (ex.getCause ());
	}

	@Test
	public void testErrorKeepsCause ()
	{
		// Main keeps its options in static fields, so this calls error () directly instead of
		// passing a bad option to run (), which would leave the bad option set for later tests
		IllegalArgumentException iae = new IllegalArgumentException ("Invalid table choice: bad");
		FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
			() -> Main.error (iae));
		Assertions.assertEquals ("Invalid table choice: bad", ex.getMessage ());
		Assertions.assertSame (iae, ex.getCause ());
	}

	@Test
	public void testErrorWithoutMessage ()
	{
		// an exception without a message is described by its toString ()
		NullPointerException npe = new NullPointerException ();
		FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
			() -> Main.error (npe));
		Assertions.assertEquals (npe.toString (), ex.getMessage ());
		Assertions.assertSame (npe, ex.getCause ());
	}
}
