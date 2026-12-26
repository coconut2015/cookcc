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

import static org.yuanheng.cookcc.GeneratedCode.grammar;
import static org.yuanheng.cookcc.GeneratedCode.parseXml;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.Arrays;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.GeneratedCode;
import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.java.JavaCodeGen;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.input.xml.XmlParser;
import org.yuanheng.cookcc.input.yacc.YaccParser;
import org.yuanheng.cookcc.interfaces.CodeGen;
import org.yuanheng.cookcc.parser.Parser;

/**
 * Tests the code generators for each output language, and the Java code
 * generator options.
 *
 * @author Heng Yuan
 */
public class CodeGenTest
{
	@TempDir
	public File m_folder;

	private File newFolder () throws IOException
	{
		File dir = File.createTempFile ("dir", "", m_folder);
		if (!dir.delete () || !dir.mkdir ())
		{
			throw new IOException ("Unable to create folder " + dir);
		}
		return dir;
	}

	private static String read (File file) throws Exception
	{
		return read (file, "UTF-8");
	}

	private static String read (File file, String charset) throws Exception
	{
		StringBuilder builder = new StringBuilder ();
		Reader reader = new InputStreamReader (new FileInputStream (file), charset);
		char[] buffer = new char[4096];
		int n;
		while ((n = reader.read (buffer)) > 0)
			builder.append (buffer, 0, n);
		reader.close ();
		return builder.toString ();
	}

	private static int count (String text, String part)
	{
		int n = 0;
		for (int i = 0; (i = text.indexOf (part, i)) >= 0; i += part.length ())
		{
			++n;
		}
		return n;
	}

	/**
	 * Generates output for a language that writes a single file (-o option).
	 */
	private File generateFile (String lang, Document doc, String fileName) throws Exception
	{
		File output = new File (m_folder, fileName);
		CodeGen codeGen = Main.getCodeGen (lang);
		codeGen.getOptions ().addOption ("-o", output.getPath ());
		codeGen.generateOutput (doc);
		Assertions.assertTrue (output.isFile (), "No output for " + lang);
		return output;
	}

	/**
	 * Generates Java source with the given options, without compiling it.
	 */
	private String generateJavaSource (String grammarName, String className, String... options) throws Exception
	{
		return generateJavaSource ((JavaCodeGen)Main.getCodeGen ("java"), grammarName, className, options);
	}

	private String generateJavaSource (JavaCodeGen codeGen, String grammarName, String className, String... options) throws Exception
	{
		OptionMap optionMap = codeGen.getOptions ();
		optionMap.addOption ("-d", m_folder.getPath ());
		optionMap.addOption ("-class", className);
		for (int i = 0; i < options.length; ++i)
		{
			if (i + 1 < options.length && !options[i + 1].startsWith ("-"))
				optionMap.addOption (options[i], options[++i]);
			else
				optionMap.addOption (options[i]);
		}
		codeGen.generateOutput (parseXml (grammar (grammarName)));
		return read (new File (m_folder, className.replace ('.', File.separatorChar) + ".java"));
	}

	@Test
	public void testLanguages () throws Exception
	{
		java.util.List<String> languages = java.util.Arrays.asList (Main.getLanguages ());
		Assertions.assertTrue (languages.containsAll (java.util.Arrays.asList ("java", "plain", "xcc", "xtx", "yacc")));
		Assertions.assertFalse (languages.contains ("default"));
	}

	@Test
	public void testUnknownLanguage () throws Exception
	{
		Assertions.assertThrows (IllegalArgumentException.class, () -> Main.getCodeGen ("nosuchlanguage"));
	}

	@Test
	public void testXmlLanguageRemoved () throws Exception
	{
		// -lang xml was renamed -lang xcc; the error names the new name
		IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class, () -> Main.getCodeGen ("xml"));
		Assertions.assertEquals ("unknown output language: xml.  Use -lang xcc.", ex.getMessage ());
	}

	@Test
	public void testXmlOutputRoundTrip () throws Exception
	{
		// Write calc.xcc back out as XML, read that, and check that the parser
		// generated from it still computes the same results.
		File xml = generateFile ("xcc", parseXml (grammar ("calc.xcc")), "calc-copy.xcc");
		Document copy = XmlParser.parse (xml);
		Assertions.assertNotNull (copy, "Unable to read the XML output");

		GeneratedCode parser = GeneratedCode.generate (copy, newFolder (), "CalcCopy");
		Assertions.assertEquals (0, parser.parse ("2 ^ 3 ^ 2 - (1 + 2) * 3"));
		Assertions.assertEquals (503, ((Integer)parser.getField ("result")).intValue ());
	}

	@Test
	public void testYaccOutputRoundTrip () throws Exception
	{
		// Write the calc.xcc grammar as yacc, read that, and check that it
		// builds an equivalent parser.
		Document original = parseXml (grammar ("calc.xcc"));
		Parser originalParser = Parser.getParser (original, new OptionMap ());

		File y = generateFile ("yacc", original, "calc.y");
		Document copy = YaccParser.parse (y);
		Parser copyParser = Parser.getParser (copy, new OptionMap ());

		Assertions.assertEquals (originalParser.getRules ().size (), copyParser.getRules ().size ());
		Assertions.assertEquals (originalParser.getDFA ().size (), copyParser.getDFA ().size ());
		Assertions.assertEquals (0, copyParser.getShiftConflict ());
		Assertions.assertEquals (0, copyParser.getReduceConflict ());
	}

	@Test
	public void testYaccOutputContainsDeclarations () throws Exception
	{
		String y = read (generateFile ("yacc", parseXml (grammar ("calc.xcc")), "calc.y"));
		Assertions.assertTrue (y.contains ("%right"), y);
		Assertions.assertTrue (y.contains ("%prec UMINUS"), y);
		Assertions.assertTrue (y.contains ("%%"), y);
	}

	@Test
	public void testPlainOutput () throws Exception
	{
		String text = read (generateFile ("plain", parseXml (grammar ("calc.xcc")), "calc.txt"));
		Assertions.assertTrue (text.length () > 0);
	}

	@Test
	public void testJavaDefaultScopeIsPackage () throws Exception
	{
		String source = generateJavaSource ("tokens.xcc", "Scanner");
		Assertions.assertTrue (source.contains ("\nclass Scanner"));
	}

	@Test
	public void testJavaPublic () throws Exception
	{
		Assertions.assertTrue (generateJavaSource ("tokens.xcc", "Scanner", "-public").contains ("public class Scanner"));
	}

	@Test
	public void testJavaPackage () throws Exception
	{
		String source = generateJavaSource ("tokens.xcc", "a.b.Scanner");
		Assertions.assertTrue (source.contains ("package a.b;"));
		Assertions.assertTrue (new File (m_folder, "a/b/Scanner.java").isFile ());
	}

	@Test
	public void testJavaAbstract () throws Exception
	{
		String source = generateJavaSource ("tokens.xcc", "Scanner", "-abstract");
		Assertions.assertTrue (source.contains ("abstract class Scanner"));
		// An abstract class cannot be instantiated, so no main () is generated.
		Assertions.assertFalse (source.contains ("public static void main"));
	}

	@Test
	public void testJavaExtend () throws Exception
	{
		Assertions.assertTrue (generateJavaSource ("tokens.xcc", "Scanner", "-extend", "my.Base").contains ("extends my.Base"));
	}

	@Test
	public void testJavaGeneratedDefault () throws Exception
	{
		String source = generateJavaSource ("calc.xcc", "a.b.GenParser").replace ("\r\n", "\n");
		Assertions.assertTrue (source.contains ("@interface Generated"));
		Assertions.assertTrue (source.contains ("@GenParser.Generated\nclass GenParser"));
		Assertions.assertEquals (5, count (source, "@GenParser.Generated"));
	}

	@Test
	public void testJavaGeneratedCompiles () throws Exception
	{
		File dir = newFolder ();
		GeneratedCode parser = GeneratedCode.generate (parseXml (grammar ("calc.xcc")), dir, "GenCalc");
		String[] classes =
		{
			"GenCalc.class",
			"GenCalc$YYLexerTables.class",
			"GenCalc$YYParserTables.class",
			"GenCalc$YYParserSymbols.class",
			"GenCalc$YYParserState.class"
		};
		for (String name : classes)
		{
			File classFile = new File (dir, name);
			Assertions.assertTrue (classFile.isFile (), "Missing " + name);
			String bytes = read (classFile, "ISO-8859-1");
			Assertions.assertTrue (bytes.contains ("RuntimeInvisibleAnnotations"), name + " missing RuntimeInvisibleAnnotations");
			Assertions.assertTrue (bytes.contains ("LGenCalc$Generated;"), name + " missing LGenCalc$Generated;");
		}
		Assertions.assertEquals (0, parser.parse ("1 + 2"));
		Assertions.assertEquals (3, ((Integer)parser.getField ("result")).intValue ());
	}

	@Test
	public void testJavaClassNamedGenerated () throws Exception
	{
		File dir = newFolder ();
		GeneratedCode parser = GeneratedCode.generate (parseXml (grammar ("calc.xcc")), dir, "Generated");
		Assertions.assertTrue (new File (dir, "Generated$YYGenerated.class").isFile ());
		String bytes = read (new File (dir, "Generated$YYLexerTables.class"), "ISO-8859-1");
		Assertions.assertTrue (bytes.contains ("LGenerated$YYGenerated;"));
		Assertions.assertEquals (0, parser.parse ("1 + 2"));
		// only the name of the class itself matters
		String source = generateJavaSource ("calc.xcc", "Generated.Parser");
		Assertions.assertTrue (source.contains ("@interface Generated"));
	}

	@Test
	public void testJavaNoGenerated () throws Exception
	{
		String source = generateJavaSource ("calc.xcc", "GenParser", "-nogenerated");
		Assertions.assertFalse (source.contains ("Generated"));
	}

	@Test
	public void testJavaGeneratedExternalAnnotation () throws Exception
	{
		JavaCodeGen codeGen = (JavaCodeGen)Main.getCodeGen ("java");
		codeGen.setGeneratedAnnotation ("org.yuanheng.cookcc.Generated");
		String source = generateJavaSource (codeGen, "calc.xcc", "GenParser");
		Assertions.assertEquals (5, count (source, "@org.yuanheng.cookcc.Generated"));
		Assertions.assertFalse (source.contains ("@interface Generated"));
	}

	@Test
	public void testJavaOptionsListNoGenerated ()
	{
		Assertions.assertTrue (Arrays.asList (new JavaCodeGen ().getOptions ().getAvailableOptions ()).contains ("-nogenerated"));
	}
}
