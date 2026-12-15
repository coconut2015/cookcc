/*
 * Copyright (c) 2008-2026, Heng Yuan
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
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.exception.FatalErrorException;
import org.yuanheng.cookcc.interfaces.CodeGen;
import org.yuanheng.cookcc.interfaces.OptionHandler;

/**
 * @author Heng Yuan
 */
public class Main
{
	public static String OPTION_HELP = "-help";
	public static String OPTION_QUIET = "-quiet";
	public static String OPTION_LANG = "-lang";
	public static String OPTION_DEBUG = "-debug";
	public static String OPTION_UNICODE = "-unicode";
	public static String OPTION_LEXER_ANALYSIS = "-lexeranalysis";
	public static String OPTION_ANALYSIS = "-analysis";
	public static String OPTION_DEFAULTREDUCE = "-defaultreduce";

	public static String OPTION_LEXERTABLE = "-lexertable";
	public static String OPTION_PARSERTABLE = "-parsertable";

	public static String LEXER_ANALYSIS_FILE = "cookcc_lexer_analysis.txt";
	public static String PARSER_ANALYSIS_FILE = "cookcc_parser_analysis.txt";

	private static Properties s_codeGenDrivers = new Properties ();
	private static Properties s_inputParsers = new Properties ();

	static
	{
		try
		{
			s_codeGenDrivers.load (Main.class.getClassLoader ().getResourceAsStream ("codegen.properties"));
			s_inputParsers.load (Main.class.getClassLoader ().getResourceAsStream ("input.properties"));
		}
		catch (Exception ex)
		{
			ex.printStackTrace ();
		}
	}

	private static String s_lang = s_codeGenDrivers.getProperty ("default");
	private static CodeGen s_codeGen;
	private static boolean s_quiet;

	private static OptionHandler s_helpOption = new OptionHandler ()
	{
		@Override
		public String getOption ()
		{
			return OPTION_HELP;
		}

		@Override
		public boolean requireArguments ()
		{
			return false;
		}

		@Override
		public void handleOption (String value) throws Exception
		{
		}

		@Override
		public String toString ()
		{
			return OPTION_HELP + "\t\t\t\tPrint this help message.";
		}

	};

	private static OptionHandler s_quietOption = new OptionHandler ()
	{
		@Override
		public String getOption ()
		{
			return OPTION_QUIET;
		}

		@Override
		public boolean requireArguments ()
		{
			return false;
		}

		@Override
		public void handleOption (String value) throws Exception
		{
			s_quiet = true;
		}

		@Override
		public String toString ()
		{
			return OPTION_QUIET + "\t\t\t\tSuppress console messages.";
		}
	};

	private static OptionHandler s_lexerAnalysisOption = new OptionHandler ()
	{
		@Override
		public String getOption ()
		{
			return OPTION_LEXER_ANALYSIS;
		}

		@Override
		public boolean requireArguments ()
		{
			return false;
		}

		@Override
		public void handleOption (String value) throws Exception
		{
		}

		@Override
		public String toString ()
		{
			return OPTION_LEXER_ANALYSIS + "\t\t\tGenerate analysis output for the lexer.";
		}
	};

	private static OptionHandler s_analysisOption = new OptionHandler ()
	{
		@Override
		public String getOption ()
		{
			return OPTION_ANALYSIS;
		}

		@Override
		public boolean requireArguments ()
		{
			return false;
		}

		@Override
		public void handleOption (String value) throws Exception
		{
		}

		@Override
		public String toString ()
		{
			return OPTION_ANALYSIS + "\t\t\tGenerate analysis output for the parser.";
		}
	};

	private static OptionHandler s_defaultReduceOption = new OptionHandler ()
	{
		@Override
		public String getOption ()
		{
			return OPTION_DEFAULTREDUCE;
		}

		@Override
		public boolean requireArguments ()
		{
			return false;
		}

		@Override
		public void handleOption (String value) throws Exception
		{
		}

		@Override
		public String toString ()
		{
			return OPTION_DEFAULTREDUCE + "\t\t\tUse default reduce states for the parser.";
		}
	};

	private static OptionHandler s_lexerTableOption = new OptionHandler ()
	{
		@Override
		public String getOption ()
		{
			return OPTION_LEXERTABLE;
		}

		@Override
		public boolean requireArguments ()
		{
			return true;
		}

		@Override
		public void handleOption (String value) throws Exception
		{
			String table = value.toLowerCase ();
			if (!"ecs".equals (table) &&
				!"full".equals (table) &&
				!"compressed".equals (table))
				throw new IllegalArgumentException ("Invalid table choice: " + table);
		}

		@Override
		public String toString ()
		{
			return OPTION_LEXERTABLE + "\t\t\tSelect lexer DFA table format.\n" +
				"\tAvailable formats:\t\t[ecs, full, compressed]";
		}
	};

	private static OptionHandler s_parserTableOption = new OptionHandler ()
	{
		@Override
		public String getOption ()
		{
			return OPTION_PARSERTABLE;
		}

		@Override
		public boolean requireArguments ()
		{
			return true;
		}

		@Override
		public void handleOption (String value) throws Exception
		{
			String table = value.toLowerCase ();
			if (!"ecs".equals (table) &&
				!"compressed".equals (table))
				throw new IllegalArgumentException ("Invalid table choice: " + table);
		}

		@Override
		public String toString ()
		{
			return OPTION_PARSERTABLE + "\t\t\tSelect parser DFA table format.\n" +
				"\tAvailable formats:\t\t[ecs, compressed]";
		}
	};

	private static OptionHandler s_langOption = new OptionHandler ()
	{
		@Override
		public String getOption ()
		{
			return OPTION_LANG;
		}

		@Override
		public boolean requireArguments ()
		{
			return true;
		}

		@Override
		public void handleOption (String value) throws Exception
		{
			s_lang = value;
		}

		@Override
		public String toString ()
		{
			StringBuffer buffer = new StringBuffer ();
			buffer.append (OPTION_LANG).append ("\t\t\t\tSelect output language.  Default is ");
			buffer.append (s_codeGenDrivers.getProperty ("default"));
			buffer.append ("\t\tAvailable languages:\t\t");
			buffer.append (Arrays.toString (getLanguages ()));
			return buffer.toString ();
		}
	};

	private static OptionHandler s_debugOption = new OptionHandler ()
	{
		@Override
		public String getOption ()
		{
			return OPTION_DEBUG;
		}

		@Override
		public boolean requireArguments ()
		{
			return false;
		}

		@Override
		public void handleOption (String value) throws Exception
		{
		}

		@Override
		public String toString ()
		{
			return OPTION_DEBUG + "\t\t\t\tGenerate debug code.";
		}
	};

	private static OptionHandler s_unicodeOption = new OptionHandler ()
	{
		@Override
		public String getOption ()
		{
			return OPTION_UNICODE;
		}

		@Override
		public boolean requireArguments ()
		{
			return false;
		}

		@Override
		public void handleOption (String value) throws Exception
		{
		}

		@Override
		public String toString ()
		{
			return OPTION_UNICODE + "\t\t\tSet the input as unicode.";
		}
	};

	private static OptionMap s_options = new OptionMap ();

	static
	{
		s_options.registerOptionHandler (s_helpOption);
		s_options.registerOptionHandler (s_langOption);
		s_options.registerOptionHandler (s_quietOption);
		s_options.registerOptionHandler (s_lexerAnalysisOption);
		s_options.registerOptionHandler (s_analysisOption);
		s_options.registerOptionHandler (s_defaultReduceOption);
		s_options.registerOptionHandler (s_lexerTableOption);
		s_options.registerOptionHandler (s_parserTableOption);
		s_options.registerOptionHandler (s_debugOption);
		s_options.registerOptionHandler (s_unicodeOption);
	}

	private static int parseOptions (String[] args) throws Exception
	{
		OptionMap optionParsers = s_options;
		int i;
		for (i = 0; i < args.length; )
		{
			int count = optionParsers.handleOption (args, i);

			if (count > 0)
				i += count;
			else
				break;
		}

		CodeGen codeGen = getCodeGen ();
		optionParsers = codeGen.getOptions ();
		for (; i < args.length; )
		{
			int count = optionParsers.handleOption (args, i);
			if (count > 0)
			{
				i += count;
				continue;
			}

			count = s_options.handleOption (args, i);
			if (count > 0)
				i += count;
			else
				break;
		}

		if (s_options.hasOption (OPTION_HELP) || args.length == 0)
		{
			Package p = Package.getPackage ("org.yuanheng.cookcc");

			System.out.println ("CookCC version " + p.getImplementationVersion ());
			System.out.println ("Usage: cookcc [cookcc options] [language options] file");
			System.out.println (s_options);
			System.out.println ();
			System.out.println (s_lang + " options:");
			System.out.println (optionParsers);
			return -1;
		}

		return i;
	}

	/**
	 * Starts a new run: clears the options, the output language and the code generator that an
	 * earlier run in the same JVM left behind.
	 */
	private static void reset ()
	{
		s_options.clear ();
		s_quiet = false;
		s_lang = s_codeGenDrivers.getProperty ("default");
		s_codeGen = null;
	}

	/**
	 * Sets up a new run from a map of options, such as the ones the annotation processor gets.
	 * Options from an earlier run in the same JVM are cleared first.  The map is not changed.
	 *
	 * @param	options
	 *			the options, mapped to their values.  An option without a value maps to null.
	 * @throws	Exception
	 *			if the output language is unknown or an option value is invalid.
	 */
	public static void parseOptions (Map<String, String> options) throws Exception
	{
		reset ();
		String lang = options.get (OPTION_LANG);
		if (lang != null)
		{
			s_lang = lang;
		}

		CodeGen codeGen = getCodeGen ();
		OptionMap optionMap = codeGen.getOptions ();
		for (Map.Entry<String, String> entry : options.entrySet ())
		{
			if (OPTION_LANG.equals (entry.getKey ()))
			{
				continue;
			}
			optionMap.addOption (entry.getKey (), entry.getValue ());
		}
	}

	public static CodeGen getCodeGen (String lang) throws Exception
	{
		String codeGen = lang == null || "default".equals (lang) ? null : s_codeGenDrivers.getProperty (lang);
		if (codeGen == null)
		{
			throw new IllegalArgumentException ("unknown output language: " + lang);
		}
		Class<? extends CodeGen> codeGenClass = Class.forName (codeGen).asSubclass (CodeGen.class);
		return codeGenClass.getConstructor ().newInstance ();
	}

	public static CodeGen getCodeGen () throws Exception
	{
		if (s_codeGen != null)
			return s_codeGen;
		if (s_lang == null)
			throw new IllegalArgumentException ("output language not specified.");
		s_codeGen = getCodeGen (s_lang);
		return s_codeGen;
	}

	/**
	 * The command line entry point.  It runs CookCC and, on an error, prints the error and exits the
	 * JVM with code 1.  Code that runs CookCC inside its own JVM, such as a build tool plugin, should
	 * call {@link #run(String[])} instead.
	 *
	 * @param	args
	 *			the command line arguments.
	 */
	public static void main (String[] args)
	{
		try
		{
			run (args);
		}
		catch (FatalErrorException ex)
		{
			if (!s_quiet)
			{
				System.err.println ("error: " + ex.getMessage ());
				if (ex.getCause () != null)
				{
					ex.getCause ().printStackTrace (System.err);
				}
				System.err.flush ();
			}
			System.exit (1);
		}
	}

	/**
	 * Runs CookCC with command line arguments without exiting the JVM, so that it can be called
	 * in-process.  Warnings still go to {@code System.err}; errors are thrown instead of printed.
	 *
	 * @param	args
	 *			the command line arguments.
	 * @throws	FatalErrorException
	 *			if CookCC cannot generate its output.  The message describes the error.
	 * @since 1.0
	 */
	public static void run (String[] args)
	{
		try
		{
			reset ();
			int fileIndex = parseOptions (args);

			if (fileIndex < 0 || s_codeGen == null)
			{
				return;
			}

			if (fileIndex >= args.length)
			{
				error ("no input file specified.");
			}

			File file = new File (args[fileIndex]);
			Class<?> parserClass = getParser (getExtension (file.getName ()));
			if (parserClass == null)
			{
				error ("unknown file type: " + args[fileIndex]);
			}
			Document doc;
			try
			{
				doc = (Document)parserClass.getMethod ("parse", File.class).invoke (null, file);
			}
			catch (InvocationTargetException ex)
			{
				// report what the input parser threw, not the reflection wrapper
				throw toFatalError (ex.getCause ());
			}

			s_codeGen.generateOutput (doc);
		}
		catch (Exception ex)
		{
			throw toFatalError (ex);
		}
	}

	private static FatalErrorException toFatalError (Throwable t)
	{
		if (t instanceof FatalErrorException)
		{
			return (FatalErrorException)t;
		}
		if (t instanceof Error)
		{
			// such as OutOfMemoryError; not a CookCC error
			throw (Error)t;
		}
		String msg = t.getMessage ();
		if (msg == null)
		{
			// some exceptions, such as CookCCException, only describe themselves in toString ()
			msg = t.toString ();
		}
		return new FatalErrorException (msg, t);
	}

	private static String getExtension (String fileName)
	{
		int index = fileName.lastIndexOf ('.');
		if (index < 0)
			return "";
		return fileName.substring (index);
	}

	private static Class<?> getParser (String extension)
	{
		String className = s_inputParsers.getProperty (extension);
		if (className == null)
			return null;
		try
		{
			return Class.forName (className);
		}
		catch (Throwable t)        // use throwable since sometimes fetal errors occur and they are not exceptions
		{
			return null;
		}
	}

	/**
	 * Stops CookCC with an error caused by an exception.
	 *
	 * @param	ex
	 *			the cause.
	 * @throws	FatalErrorException
	 *			always.  {@link #main(String[])} prints it and exits with code 1.
	 */
	public static void error (Exception ex)
	{
		throw toFatalError (ex);
	}

	/**
	 * Stops CookCC with an error message.
	 *
	 * @param	msg
	 *			the error message.
	 * @throws	FatalErrorException
	 *			always.  {@link #main(String[])} prints it and exits with code 1.
	 */
	public static void error (String msg)
	{
		throw new FatalErrorException (msg);
	}

	public static void warn (String msg)
	{
		if (s_quiet)
			return;
		System.err.println ("warning: " + msg);
	}

	public static boolean isDebug (OptionMap options)
	{
		return s_options.hasOption (OPTION_DEBUG) || options.hasOption (OPTION_DEBUG);
	}

	public static boolean isUnicode (OptionMap options)
	{
		return s_options.hasOption (OPTION_UNICODE) || options.hasOption (OPTION_UNICODE);
	}

	public static File getLexerAnalysisFile (OptionMap options)
	{
		if (s_options.hasOption (OPTION_LEXER_ANALYSIS) || options.hasOption (OPTION_LEXER_ANALYSIS))
			return new File (LEXER_ANALYSIS_FILE);
		return null;
	}

	public static File getParserAnalysisFile (OptionMap options)
	{
		if (s_options.hasOption (OPTION_ANALYSIS) || options.hasOption (OPTION_ANALYSIS))
			return new File (PARSER_ANALYSIS_FILE);
		return null;
	}

	public static boolean getDefaultReduce (OptionMap options)
	{
		return s_options.hasOption (OPTION_DEFAULTREDUCE) || options.hasOption (OPTION_DEFAULTREDUCE);
	}

	public static String getLexerTable (OptionMap options)
	{
		String table = options.getArgument (OPTION_LEXERTABLE);
		if (table != null)
			return table;
		return s_options.getArgument (OPTION_LEXERTABLE);
	}

	public static String getParserTable (OptionMap options)
	{
		String table = options.getArgument (OPTION_PARSERTABLE);
		if (table != null)
			return table;
		return s_options.getArgument (OPTION_PARSERTABLE);
	}

	public static OptionMap getOptions ()
	{
		return s_options;
	}

	/**
	 * Gets the output languages CookCC supports.
	 *
	 * @return	the names of the output languages, sorted.
	 */
	public static String[] getLanguages ()
	{
		Set<String> keys = new TreeSet<String> (s_codeGenDrivers.stringPropertyNames ());
		keys.remove ("default");
		return keys.toArray (new String[keys.size ()]);
	}
}
