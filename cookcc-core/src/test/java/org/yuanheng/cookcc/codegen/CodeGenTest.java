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
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.Arrays;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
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
	@Rule
	public final TemporaryFolder m_folder = new TemporaryFolder ();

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
		File output = new File (m_folder.getRoot (), fileName);
		CodeGen codeGen = Main.getCodeGen (lang);
		codeGen.getOptions ().addOption ("-o", output.getPath ());
		codeGen.generateOutput (doc);
		Assert.assertTrue ("No output for " + lang, output.isFile ());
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
		optionMap.addOption ("-d", m_folder.getRoot ().getPath ());
		optionMap.addOption ("-class", className);
		for (int i = 0; i < options.length; ++i)
		{
			if (i + 1 < options.length && !options[i + 1].startsWith ("-"))
				optionMap.addOption (options[i], options[++i]);
			else
				optionMap.addOption (options[i]);
		}
		codeGen.generateOutput (parseXml (grammar (grammarName)));
		return read (new File (m_folder.getRoot (), className.replace ('.', File.separatorChar) + ".java"));
	}

	@Test
	public void testLanguages () throws Exception
	{
		java.util.List<String> languages = java.util.Arrays.asList (Main.getLanguages ());
		Assert.assertTrue (languages.containsAll (java.util.Arrays.asList ("java", "plain", "xml", "yacc")));
		Assert.assertFalse (languages.contains ("default"));
	}

	@Test (expected = IllegalArgumentException.class)
	public void testUnknownLanguage () throws Exception
	{
		Main.getCodeGen ("nosuchlanguage");
	}

	@Test
	public void testXmlOutputRoundTrip () throws Exception
	{
		// Write calc.xcc back out as XML, read that, and check that the parser
		// generated from it still computes the same results.
		File xml = generateFile ("xml", parseXml (grammar ("calc.xcc")), "calc-copy.xcc");
		Document copy = XmlParser.parse (xml);
		Assert.assertNotNull ("Unable to read the XML output", copy);

		GeneratedCode parser = GeneratedCode.generate (copy, m_folder.newFolder (), "CalcCopy");
		Assert.assertEquals (0, parser.parse ("2 ^ 3 ^ 2 - (1 + 2) * 3"));
		Assert.assertEquals (503, ((Integer)parser.getField ("result")).intValue ());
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

		Assert.assertEquals (originalParser.getRules ().size (), copyParser.getRules ().size ());
		Assert.assertEquals (originalParser.getDFA ().size (), copyParser.getDFA ().size ());
		Assert.assertEquals (0, copyParser.getShiftConflict ());
		Assert.assertEquals (0, copyParser.getReduceConflict ());
	}

	@Test
	public void testYaccOutputContainsDeclarations () throws Exception
	{
		String y = read (generateFile ("yacc", parseXml (grammar ("calc.xcc")), "calc.y"));
		Assert.assertTrue (y, y.contains ("%right"));
		Assert.assertTrue (y, y.contains ("%prec UMINUS"));
		Assert.assertTrue (y, y.contains ("%%"));
	}

	@Test
	public void testPlainOutput () throws Exception
	{
		String text = read (generateFile ("plain", parseXml (grammar ("calc.xcc")), "calc.txt"));
		Assert.assertTrue (text.length () > 0);
	}

	@Test
	public void testJavaDefaultScopeIsPackage () throws Exception
	{
		String source = generateJavaSource ("tokens.xcc", "Scanner");
		Assert.assertTrue (source.contains ("\nclass Scanner"));
	}

	@Test
	public void testJavaPublic () throws Exception
	{
		Assert.assertTrue (generateJavaSource ("tokens.xcc", "Scanner", "-public").contains ("public class Scanner"));
	}

	@Test
	public void testJavaPackage () throws Exception
	{
		String source = generateJavaSource ("tokens.xcc", "a.b.Scanner");
		Assert.assertTrue (source.contains ("package a.b;"));
		Assert.assertTrue (new File (m_folder.getRoot (), "a/b/Scanner.java").isFile ());
	}

	@Test
	public void testJavaAbstract () throws Exception
	{
		String source = generateJavaSource ("tokens.xcc", "Scanner", "-abstract");
		Assert.assertTrue (source.contains ("abstract class Scanner"));
		// An abstract class cannot be instantiated, so no main () is generated.
		Assert.assertFalse (source.contains ("public static void main"));
	}

	@Test
	public void testJavaExtend () throws Exception
	{
		Assert.assertTrue (generateJavaSource ("tokens.xcc", "Scanner", "-extend", "my.Base").contains ("extends my.Base"));
	}

	@Test
	public void testJavaGeneratedDefault () throws Exception
	{
		String source = generateJavaSource ("calc.xcc", "a.b.GenParser").replace ("\r\n", "\n");
		Assert.assertTrue (source.contains ("@interface Generated"));
		Assert.assertTrue (source.contains ("@GenParser.Generated\nclass GenParser"));
		Assert.assertEquals (5, count (source, "@GenParser.Generated"));
	}

	@Test
	public void testJavaGeneratedCompiles () throws Exception
	{
		File dir = m_folder.newFolder ();
		GeneratedCode parser = GeneratedCode.generate (parseXml (grammar ("calc.xcc")), dir, "GenCalc");
		String[] classes =
		{
			"GenCalc.class",
			"GenCalc$cc_lexer.class",
			"GenCalc$cc_parser.class",
			"GenCalc$cc_parser_symbol.class",
			"GenCalc$YYParserState.class"
		};
		for (String name : classes)
		{
			File classFile = new File (dir, name);
			Assert.assertTrue ("Missing " + name, classFile.isFile ());
			String bytes = read (classFile, "ISO-8859-1");
			Assert.assertTrue (name + " missing RuntimeInvisibleAnnotations", bytes.contains ("RuntimeInvisibleAnnotations"));
			Assert.assertTrue (name + " missing LGenCalc$Generated;", bytes.contains ("LGenCalc$Generated;"));
		}
		Assert.assertEquals (0, parser.parse ("1 + 2"));
		Assert.assertEquals (3, ((Integer)parser.getField ("result")).intValue ());
	}

	@Test
	public void testJavaNoGenerated () throws Exception
	{
		String source = generateJavaSource ("calc.xcc", "GenParser", "-nogenerated");
		Assert.assertFalse (source.contains ("Generated"));
	}

	@Test
	public void testJavaGeneratedExternalAnnotation () throws Exception
	{
		JavaCodeGen codeGen = (JavaCodeGen)Main.getCodeGen ("java");
		codeGen.setGeneratedAnnotation ("org.yuanheng.cookcc.Generated");
		String source = generateJavaSource (codeGen, "calc.xcc", "GenParser");
		Assert.assertEquals (5, count (source, "@org.yuanheng.cookcc.Generated"));
		Assert.assertFalse (source.contains ("@interface Generated"));
	}

	@Test
	public void testJavaOptionsListNoGenerated ()
	{
		Assert.assertTrue (Arrays.asList (new JavaCodeGen ().getOptions ().getAvailableOptions ()).contains ("-nogenerated"));
	}
}
