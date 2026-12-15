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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.exception.FatalErrorException;
import org.yuanheng.cookcc.lexer.Lexer;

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

	@Test
	public void testLanguagesKeepDefault () throws Exception
	{
		// getLanguages () and the -lang help text used to remove "default" from the shared
		// driver properties, so later runs had no default output language
		String[] expected = new String[]{ "java", "plain", "xml", "yacc" };
		Assertions.assertArrayEquals (expected, Main.getLanguages ());
		Assertions.assertTrue (Main.getOptions ().toString ().contains ("[java, plain, xml, yacc]"));
		Assertions.assertArrayEquals (expected, Main.getLanguages ());

		File dir = new File (m_tempDir, "out");
		Assertions.assertTrue (dir.mkdir ());
		Main.run (new String[]{ "-d", dir.getPath (), "-class", "Calc", GeneratedCode.grammar ("calc.xcc").getPath () });
		Assertions.assertTrue (new File (dir, "Calc.java").isFile ());
	}

	@Test
	public void testUnknownLanguage ()
	{
		// the message used to name the current language instead of the unknown one
		IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class,
			() -> Main.getCodeGen ("nosuchlanguage"));
		Assertions.assertEquals ("unknown output language: nosuchlanguage", ex.getMessage ());
		ex = Assertions.assertThrows (IllegalArgumentException.class, () -> Main.getCodeGen ("default"));
		Assertions.assertEquals ("unknown output language: default", ex.getMessage ());
	}

	@Test
	public void testOptionsDoNotLeakBetweenRuns () throws Exception
	{
		String grammar = GeneratedCode.grammar ("calc.xcc").getPath ();
		File yacc = new File (m_tempDir, "calc.y");
		Main.run (new String[]{ "-lang", "yacc", "-o", yacc.getPath (), grammar });
		Assertions.assertTrue (yacc.isFile ());

		// a second run without -lang uses the default language again, so -d is known
		File dir = new File (m_tempDir, "out");
		Assertions.assertTrue (dir.mkdir ());
		Main.run (new String[]{ "-d", dir.getPath (), "-class", "Calc", grammar });
		Assertions.assertTrue (new File (dir, "Calc.java").isFile ());
	}

	@Test
	public void testParseOptionsMap () throws Exception
	{
		Map<String, String> options = new HashMap<String, String> ();
		options.put (Main.OPTION_LANG, "yacc");
		Main.parseOptions (options);
		Assertions.assertEquals ("org.yuanheng.cookcc.codegen.yacc.YaccCodeGen", Main.getCodeGen ().getClass ().getName ());
		// the caller's map is not changed
		Assertions.assertEquals ("yacc", options.get (Main.OPTION_LANG));

		// a new set of options starts from the defaults
		Main.parseOptions (new HashMap<String, String> ());
		Assertions.assertEquals ("org.yuanheng.cookcc.codegen.java.JavaCodeGen", Main.getCodeGen ().getClass ().getName ());
	}

	@Test
	public void testLexerWarnings () throws Exception
	{
		// Lexer.warn used to print to System.out and to ignore -quiet
		Lexer lexer = Lexer.getLexer (GeneratedCode.parseXml (GeneratedCode.grammar ("calc.xcc")), new OptionMap ());
		PrintStream out = System.out;
		PrintStream err = System.err;
		ByteArrayOutputStream outBytes = new ByteArrayOutputStream ();
		ByteArrayOutputStream errBytes = new ByteArrayOutputStream ();
		try
		{
			System.setOut (new PrintStream (outBytes, true, "UTF-8"));
			System.setErr (new PrintStream (errBytes, true, "UTF-8"));
			Main.run (new String[]{ "-help" });
			outBytes.reset ();
			lexer.warn ("loud");

			Main.run (new String[]{ "-quiet", "-help" });
			outBytes.reset ();
			lexer.warn ("quiet");
		}
		finally
		{
			System.setOut (out);
			System.setErr (err);
		}
		Assertions.assertEquals ("", outBytes.toString ("UTF-8"));
		Assertions.assertEquals (Arrays.asList ("warning: loud"),
			Arrays.asList (errBytes.toString ("UTF-8").split ("\\R")));
	}
}
