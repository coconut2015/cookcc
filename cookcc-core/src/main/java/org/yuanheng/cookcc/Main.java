/*
 * Copyright (c) 2008-2027, Heng Yuan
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
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.*;

import freemarker.template.TemplateException;

import org.xml.sax.SAXException;

import org.yuanheng.cookcc.codegen.xtx.XtxCodeGen;
import org.yuanheng.cookcc.codegen.xtx.XtxMessage;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.exception.CCLException;
import org.yuanheng.cookcc.exception.CookCCException;
import org.yuanheng.cookcc.exception.EscapeSequenceException;
import org.yuanheng.cookcc.exception.FatalErrorException;
import org.yuanheng.cookcc.interfaces.CodeGen;
import org.yuanheng.cookcc.interfaces.OptionHandler;
import org.yuanheng.cookcc.interfaces.WarningHandler;

/**
 * @author  Heng Yuan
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
    /** @since 1.0.0 */
    public static String OPTION_ANALYSIS_DIR = "-analysisdir";
    /** @since 1.0.0 */
    public static String OPTION_EOB = "-eob";
    /** @since 1.0.0 */
    public static String OPTION_UTF8 = "-utf8";

    /** the lexer table choices */
    public final static String[] LEXER_TABLES = { "ecs", "full", "compressed" };
    /** the parser table choices */
    public final static String[] PARSER_TABLES = { "ecs", "compressed" };
    /**
     * the end-of-buffer (EOB) choices
     * @since 1.0.0
     */
    public final static String[] EOB_CHOICES = { "auto", "on", "off" };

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

    /** the options, output language and code generator of the run on each thread */
    private final static ThreadLocal<Main> s_current = new ThreadLocal<Main> ();

    private String m_lang = s_codeGenDrivers.getProperty ("default");
    private CodeGen m_codeGen;
    private boolean m_quiet;
    private WarningHandler m_warningHandler;
    /** with -lang xtx, the warnings and errors that go into the output instead of System.err */
    private List<XtxMessage> m_messages;
    /** "pattern" or "rhs": what the last error was found in */
    private String m_errorType;
    /** the id of the pattern or production that the last error was found in */
    private String m_errorId;
    /** where in the pattern the last error was found, or -1 */
    private int m_errorOffset = -1;
    /** the line of the pattern or production that the last error was found in */
    private long m_errorLine;

    private final OptionHandler m_helpOption = new OptionHandler ()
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

    private final OptionHandler m_quietOption = new OptionHandler ()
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
            m_quiet = true;
        }

        @Override
        public String toString ()
        {
            return OPTION_QUIET + "\t\t\t\tSuppress warnings.  Errors are still reported.";
        }
    };

    private final OptionHandler m_lexerAnalysisOption = new OptionHandler ()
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

    private final OptionHandler m_analysisOption = new OptionHandler ()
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

    private final OptionHandler m_defaultReduceOption = new OptionHandler ()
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

    private final OptionHandler m_lexerTableOption = new OptionHandler ()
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
            checkTable ("lexer", value, LEXER_TABLES);
        }

        @Override
        public String toString ()
        {
            return OPTION_LEXERTABLE + "\t\t\tSelect lexer DFA table format.\n" +
                "\tAvailable formats:\t\t[ecs, full, compressed]";
        }
    };

    private final OptionHandler m_eobOption = new OptionHandler ()
    {
        @Override
        public String getOption ()
        {
            return OPTION_EOB;
        }

        @Override
        public boolean requireArguments ()
        {
            return true;
        }

        @Override
        public void handleOption (String value) throws Exception
        {
            checkEob (value);
        }

        @Override
        public String toString ()
        {
            return OPTION_EOB + "\t\t\t\tUse \\0 to mark the lexer end of buffer (EOB).\n" +
                "\tAvailable choices:\t\t[auto, on, off]\n" +
                "\tauto (the default) turns it on for the compressed table only.";
        }
    };

    private final OptionHandler m_parserTableOption = new OptionHandler ()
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
            checkTable ("parser", value, PARSER_TABLES);
        }

        @Override
        public String toString ()
        {
            return OPTION_PARSERTABLE + "\t\t\tSelect parser DFA table format.\n" +
                "\tAvailable formats:\t\t[ecs, compressed]";
        }
    };

    private final OptionHandler m_langOption = new OptionHandler ()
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
            m_lang = value;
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

    private final OptionHandler m_debugOption = new OptionHandler ()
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

    private final OptionHandler m_unicodeOption = new OptionHandler ()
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

    private final OptionHandler m_utf8Option = new OptionHandler ()
    {
        @Override
        public String getOption ()
        {
            return OPTION_UTF8;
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
            return OPTION_UTF8 + "\t\t\t\tMatch characters in UTF-8 bytes (only for -lang xtx).";
        }
    };

    private final OptionHandler m_analysisDirOption = new OptionHandler ()
    {
        @Override
        public String getOption ()
        {
            return OPTION_ANALYSIS_DIR;
        }

        @Override
        public boolean requireArguments ()
        {
            return true;
        }

        @Override
        public void handleOption (String value) throws Exception
        {
        }

        @Override
        public String toString ()
        {
            return OPTION_ANALYSIS_DIR + "\t\t\tSelect the directory of the analysis files.\n" +
                "\t\t\t\t\tDefault is the working directory.";
        }
    };

    private final OptionMap m_options = new OptionMap ();

    {
        m_options.registerOptionHandler (m_helpOption);
        m_options.registerOptionHandler (m_langOption);
        m_options.registerOptionHandler (m_quietOption);
        m_options.registerOptionHandler (m_lexerAnalysisOption);
        m_options.registerOptionHandler (m_analysisOption);
        m_options.registerOptionHandler (m_analysisDirOption);
        m_options.registerOptionHandler (m_defaultReduceOption);
        m_options.registerOptionHandler (m_lexerTableOption);
        m_options.registerOptionHandler (m_parserTableOption);
        m_options.registerOptionHandler (m_eobOption);
        m_options.registerOptionHandler (m_debugOption);
        m_options.registerOptionHandler (m_unicodeOption);
        m_options.registerOptionHandler (m_utf8Option);
    }

    private Main ()
    {
    }

    /**
     * Gets the state of the run on the current thread.  Code that calls the
     * static methods without {@link #run(String[])} or {@link #parseOptions(Map)},
     * such as tests that use a code generator directly, gets the defaults.
     *
     * @return  the state of the current run.
     */
    private static Main current ()
    {
        Main main = s_current.get ();
        if (main == null)
        {
            main = new Main ();
            s_current.set (main);
        }
        return main;
    }

    /**
     * Checks a lexer or parser table choice.
     *
     * @param   kind
     *          "lexer" or "parser", for the error message.
     * @param   table
     *          the table choice, in any letter case.
     * @param   choices
     *          the valid choices, in lower case.
     * @return  the table choice in lower case.
     * @throws  IllegalArgumentException
     *          if the table choice is not valid.
     * @since   1.0.0
     */
    public static String checkTable (String kind, String table, String[] choices)
    {
        String lower = table == null ? null : table.toLowerCase (Locale.ROOT);
        for (String choice : choices)
        {
            if (choice.equals (lower))
            {
                return lower;
            }
        }
        throw new IllegalArgumentException ("invalid " + kind + " table: " + table + ".  Valid choices are " +
            String.join (", ", choices) + ".");
    }

    /**
     * Checks an end-of-buffer (EOB) choice.
     *
     * @param   value
     *          the choice, in any letter case.
     * @return  the choice in lower case.
     * @throws  IllegalArgumentException
     *          if the choice is not valid.
     * @since   1.0.0
     */
    public static String checkEob (String value)
    {
        String lower = value == null ? null : value.toLowerCase (Locale.ROOT);
        for (String choice : EOB_CHOICES)
        {
            if (choice.equals (lower))
            {
                return lower;
            }
        }
        throw new IllegalArgumentException ("invalid eob choice: " + value + ".  Valid choices are " +
            String.join (", ", EOB_CHOICES) + ".");
    }

    private int parseOptions (String[] args) throws Exception
    {
        OptionMap optionParsers = m_options;
        int i;
        for (i = 0; i < args.length; )
        {
            int count = optionParsers.handleOption (args, i);

            if (count > 0)
            {
                i += count;
            }
            else
            {
                break;
            }
        }

        CodeGen codeGen = getCodeGenInstance ();
        String lang = m_lang;
        optionParsers = codeGen.getOptions ();
        for (; i < args.length; )
        {
            int count = optionParsers.handleOption (args, i);
            if (count > 0)
            {
                i += count;
                continue;
            }

            count = m_options.handleOption (args, i);
            if (count > 0)
            {
                if (!m_lang.equals (lang))
                {
                    // the options before it were read as those of another language
                    error (OPTION_LANG + " " + m_lang + " must come before the options of the output language.");
                }
                i += count;
            }
            else
            {
                break;
            }
        }

        if (m_options.hasOption (OPTION_HELP) || args.length == 0)
        {
            Package p = Package.getPackage ("org.yuanheng.cookcc");

            System.out.println ("CookCC version " + p.getImplementationVersion ());
            System.out.println ("Usage: cookcc [cookcc options] [language options] file");
            System.out.println (m_options);
            System.out.println ();
            System.out.println (m_lang + " options:");
            System.out.println (optionParsers);
            return -1;
        }

        return i;
    }

    /**
     * Sets up a new run on the current thread from a map of options, such as
     * the ones the annotation processor gets.  Options from an earlier run on
     * the same thread are cleared first.  The map is not changed.  Runs on
     * other threads are not affected.
     *
     * @param   options
     *          the options, mapped to their values.  An option without a value maps to null.
     * @throws  Exception
     *          if the output language is unknown or an option value is invalid.
     */
    public static void parseOptions (Map<String, String> options) throws Exception
    {
        Main main = new Main ();
        s_current.set (main);
        String lang = options.get (OPTION_LANG);
        if (lang != null)
        {
            main.m_lang = lang;
        }

        CodeGen codeGen = main.getCodeGenInstance ();
        OptionMap optionMap = codeGen.getOptions ();
        Set<String> globalOptions = new HashSet<String> (Arrays.asList (main.m_options.getAvailableOptions ()));
        for (Map.Entry<String, String> entry : options.entrySet ())
        {
            if (OPTION_LANG.equals (entry.getKey ()))
            {
                continue;
            }
            if (globalOptions.contains (entry.getKey ()))
            {
                main.m_options.addOption (entry.getKey (), entry.getValue ());
            }
            else
            {
                optionMap.addOption (entry.getKey (), entry.getValue ());
            }
        }
    }

    /**
     * Ends the run on the current thread that {@link #parseOptions(Map)}
     * started, and forgets its options and code generator.  The annotation
     * processor calls this when it is done, so that a long-running thread,
     * such as one in a build daemon, does not keep them.
     *
     * @since   1.0.0
     */
    public static void endRun ()
    {
        s_current.remove ();
    }

    public static CodeGen getCodeGen (String lang) throws Exception
    {
        String codeGen = lang == null || "default".equals (lang) ? null : s_codeGenDrivers.getProperty (lang);
        if (codeGen == null)
        {
            if ("xml".equals (lang))
            {
                // the old name of -lang xcc, removed in 1.0
                throw new IllegalArgumentException ("unknown output language: xml.  Use -lang xcc.");
            }
            throw new IllegalArgumentException ("unknown output language: " + lang);
        }
        Class<? extends CodeGen> codeGenClass = Class.forName (codeGen).asSubclass (CodeGen.class);
        return codeGenClass.getConstructor ().newInstance ();
    }

    /**
     * Gets the code generator of the run on the current thread, creating it
     * for the selected output language if needed.
     *
     * @return  the code generator.
     * @throws  Exception
     *          if the output language is unknown.
     */
    public static CodeGen getCodeGen () throws Exception
    {
        return current ().getCodeGenInstance ();
    }

    private CodeGen getCodeGenInstance () throws Exception
    {
        if (m_codeGen != null)
        {
            return m_codeGen;
        }
        if (m_lang == null)
        {
            throw new IllegalArgumentException ("output language not specified.");
        }
        m_codeGen = getCodeGen (m_lang);
        return m_codeGen;
    }

    /**
     * The command line entry point.  It runs CookCC and, on an error, prints the error and exits the
     * JVM with code 1.  Code that runs CookCC inside its own JVM, such as a build tool plugin, should
     * call {@link #run(String[])} instead.
     * <p>
     * Errors are printed even with <code>-quiet</code>.  A stack trace is printed only for an
     * unexpected error, which is a bug in CookCC, not for a mistake in the input or the options.
     *
     * @param   args
     *          the command line arguments.
     */
    public static void main (String[] args)
    {
        try
        {
            run (args);
        }
        catch (FatalErrorException ex)
        {
            if (ex.isReported ())
            {
                // already in the output, such as that of -lang xtx
                System.exit (1);
            }
            System.err.println ("error: " + ex.getMessage ());
            Throwable cause = ex.getCause ();
            if (cause != null && !isUserError (cause))
            {
                cause.printStackTrace (System.err);
            }
            System.err.flush ();
            System.exit (1);
        }
    }

    /**
     * Checks if an exception describes a mistake in the user's input or
     * options, whose message is enough, rather than a bug in CookCC.
     *
     * @param   t
     *          the exception.
     * @return  true if the exception is a user error.
     */
    public static boolean isUserError (Throwable t)
    {
        return t instanceof CookCCException ||
            t instanceof CCLException ||
            t instanceof EscapeSequenceException ||
            t instanceof IllegalArgumentException ||
            t instanceof IOException ||
            t instanceof SAXException;
    }

    /**
     * Runs CookCC with command line arguments without exiting the JVM, so that it can be called
     * in-process.  Warnings still go to {@code System.err}; errors are thrown instead of printed.
     * <p>
     * Each call has options of its own, so runs on different threads do not affect each other.
     *
     * @param   args
     *          the command line arguments.
     * @throws  FatalErrorException
     *          if CookCC cannot generate its output.  The message describes the error.
     * @since   1.0
     */
    public static void run (String[] args)
    {
        Main previous = s_current.get ();
        Main main = new Main ();
        s_current.set (main);
        try
        {
            main.runArgs (args);
        }
        catch (Exception ex)
        {
            throw toFatalError (ex);
        }
        finally
        {
            // don't keep the run's state, and its class loader, alive on this thread
            if (previous == null)
            {
                s_current.remove ();
            }
            else
            {
                s_current.set (previous);
            }
        }
    }

    private void runArgs (String[] args) throws Exception
    {
        int fileIndex = parseOptions (args);

        if (fileIndex < 0 || m_codeGen == null)
        {
            return;
        }

        if (fileIndex >= args.length)
        {
            error ("no input file specified.");
        }

        if (args[fileIndex].startsWith ("-") && args[fileIndex].length () > 1)
        {
            error (args[fileIndex] + " is not an option of CookCC or of -lang " + m_lang + ".");
        }

        if (fileIndex + 1 < args.length)
        {
            error ("unexpected argument after the input file: " + args[fileIndex + 1] + ".  Options must come before the file.");
        }

        File file = new File (args[fileIndex]);
        Class<?> parserClass = getParser (getExtension (file.getName ()));
        if (parserClass == null)
        {
            error ("unknown file type: " + args[fileIndex]);
        }
        XtxCodeGen xtx = m_codeGen instanceof XtxCodeGen ? (XtxCodeGen)m_codeGen : null;
        if (xtx != null)
        {
            m_messages = new ArrayList<XtxMessage> ();
        }
        Document doc;
        try
        {
            doc = (Document)parserClass.getMethod ("parse", File.class).invoke (null, file);
        }
        catch (InvocationTargetException ex)
        {
            // report what the input parser threw, not the reflection wrapper
            FatalErrorException error = toFatalError (ex.getCause ());
            if (xtx != null)
            {
                xtx.reportError (XtxCodeGen.SECTION_INPUT, "input", error, ex.getCause ());
            }
            throw error;
        }

        m_codeGen.generateOutput (doc);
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
        if (t instanceof TemplateException)
        {
            // an error in the grammar that a template ran into, such as a DFA
            // that is too large, and not one in the template
            for (Throwable cause = t.getCause (); cause != null; cause = cause.getCause ())
            {
                if (isUserError (cause))
                {
                    return toFatalError (cause);
                }
            }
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
        {
            return "";
        }
        return fileName.substring (index);
    }

    private static Class<?> getParser (String extension)
    {
        String className = s_inputParsers.getProperty (extension);
        if (className == null)
        {
            return null;
        }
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
     * @param   ex
     *          the cause.
     * @throws  FatalErrorException
     *          always.  {@link #main(String[])} prints it and exits with code 1.
     */
    public static void error (Exception ex)
    {
        throw toFatalError (ex);
    }

    /**
     * Stops CookCC with an error message.
     *
     * @param   msg
     *          the error message.
     * @throws  FatalErrorException
     *          always.  {@link #main(String[])} prints it and exits with code 1.
     */
    public static void error (String msg)
    {
        throw new FatalErrorException (msg);
    }

    /**
     * Prints a warning to {@code System.err}, unless <code>-quiet</code> is set.
     *
     * @param   msg
     *          the warning.
     */
    public static void warn (String msg)
    {
        Main main = current ();
        if (main.m_quiet)
        {
            return;
        }
        if (main.m_messages != null)
        {
            main.m_messages.add (new XtxMessage (false, XtxCodeGen.SECTION_GRAMMAR, "general", msg));
            return;
        }
        System.err.println ("warning: " + msg);
    }

    /**
     * Checks if <code>-quiet</code> is set, so that code can skip the work for
     * a warning that is not reported.
     *
     * @return  true if warnings are not reported.
     * @since   1.0
     */
    public static boolean isQuiet ()
    {
        return current ().m_quiet;
    }

    /**
     * Checks if warnings and errors go into the output, as with
     * <code>-lang xtx</code>, instead of {@code System.err}.  Code that
     * reports a warning about several patterns or productions then reports
     * one message for each, with {@link #addMessage(XtxMessage)}.
     *
     * @return  true if messages go into the output.
     * @since   1.0
     */
    public static boolean isCollectingMessages ()
    {
        return current ().m_messages != null;
    }

    /**
     * Gets the warnings and errors that go into the output, as with
     * <code>-lang xtx</code>.
     *
     * @return  the messages, or null if they go to {@code System.err}.
     * @since   1.0
     */
    public static List<XtxMessage> getMessages ()
    {
        return current ().m_messages;
    }

    /**
     * Adds a message to the output, when {@link #isCollectingMessages()}.  A
     * warning is left out with <code>-quiet</code>.
     *
     * @param   message
     *          the message.
     * @since   1.0
     */
    public static void addMessage (XtxMessage message)
    {
        Main main = current ();
        if (main.m_messages == null || (main.m_quiet && !message.isError ()))
        {
            return;
        }
        main.m_messages.add (message);
    }

    /**
     * Adds a warning to the output, when {@link #isCollectingMessages()}.
     *
     * @param   section
     *          the part of the grammar, such as "lexer".
     * @param   type
     *          the kind of warning, such as "shift-reduce".
     * @param   callerId
     *          the id the grammar gave the pattern or production the warning is about, or null.
     * @param   text
     *          the warning.
     * @param   lineNumber
     *          the line number in the grammar, or 0.
     * @since   1.0
     */
    public static void warn (String section, String type, String callerId, String text, long lineNumber)
    {
        addMessage (new XtxMessage (false, section, type, text).setCallerId (callerId).setPosition (lineNumber, 0));
    }

    /**
     * Notes the pattern or production that an error was found in, for the
     * messages of <code>-lang xtx</code>.
     *
     * @param   type
     *          "pattern" or "rhs", or null to forget the last one.
     * @param   callerId
     *          the id the grammar gave the pattern or production, or null.
     * @param   offset
     *          where in the pattern the error was found, in chars, or -1.
     * @param   lineNumber
     *          the line of the pattern or production, or 0.
     * @since   1.0
     */
    public static void setErrorSource (String type, String callerId, int offset, long lineNumber)
    {
        Main main = current ();
        main.m_errorType = type;
        main.m_errorId = callerId;
        main.m_errorOffset = offset;
        main.m_errorLine = lineNumber;
    }

    /**
     * Gets the line of the pattern or production that the last error was
     * found in.
     *
     * @return  the line number, or 0.
     * @since   1.0
     */
    public static long getErrorLine ()
    {
        return current ().m_errorLine;
    }

    /**
     * Gets what the last error was found in.
     *
     * @return  "pattern", "rhs", or null.
     * @since   1.0
     */
    public static String getErrorType ()
    {
        return current ().m_errorType;
    }

    /**
     * Gets the id of the pattern or production that the last error was found
     * in.
     *
     * @return  the id, or null.
     * @since   1.0
     */
    public static String getErrorId ()
    {
        return current ().m_errorId;
    }

    /**
     * Gets where in its pattern the last error was found.
     *
     * @return  the offset in chars, or -1.
     * @since   1.0
     */
    public static int getErrorOffset ()
    {
        return current ().m_errorOffset;
    }

    /**
     * Reports a warning about a line of the grammar, unless <code>-quiet</code> is set.  It is
     * printed to {@code System.err} if there is no handler for it.
     *
     * @param   lines
     *          the lines of the warning.
     * @param   lineNumber
     *          the line number in the grammar.
     * @since   1.0.0
     */
    public static void warn (List<String> lines, long lineNumber)
    {
        Main main = current ();
        if (main.m_quiet)
        {
            return;
        }
        if (main.m_messages != null)
        {
            main.m_messages.add (new XtxMessage (false, XtxCodeGen.SECTION_GRAMMAR, "general", join (lines))
                                 .setPosition (lineNumber, 0));
            return;
        }
        if (main.m_warningHandler == null)
        {
            for (String line : lines)
            {
                warn (line);
            }
            return;
        }
        main.m_warningHandler.warn (join (lines), lineNumber);
    }

    /**
     * Joins lines of a message.
     *
     * @param   lines
     *          the lines.
     * @return  the lines, separated by new lines.
     * @since   1.0
     */
    public static String join (List<String> lines)
    {
        StringBuilder message = new StringBuilder ();
        for (String line : lines)
        {
            if (message.length () > 0)
            {
                message.append ('\n');
            }
            message.append (line);
        }
        return message.toString ();
    }

    /**
     * Sets the handler for warnings about a line of the grammar, for the current run.
     *
     * @param   handler
     *          the handler, or null to print the warnings.
     * @since   1.0.0
     */
    public static void setWarningHandler (WarningHandler handler)
    {
        current ().m_warningHandler = handler;
    }

    public static boolean isDebug (OptionMap options)
    {
        return current ().m_options.hasOption (OPTION_DEBUG) || options.hasOption (OPTION_DEBUG);
    }

    public static boolean isUnicode (OptionMap options)
    {
        return current ().m_options.hasOption (OPTION_UNICODE) || options.hasOption (OPTION_UNICODE);
    }

    /**
     * Checks if the <code>-utf8</code> option is set.
     *
     * @param   options
     *          the options of the code generator.
     * @return  true if the lexer matches the bytes of UTF-8 text.
     * @since   1.0.0
     */
    public static boolean isUtf8 (OptionMap options)
    {
        return current ().m_options.hasOption (OPTION_UTF8) || options.hasOption (OPTION_UTF8);
    }

    public static File getLexerAnalysisFile (OptionMap options)
    {
        if (current ().m_options.hasOption (OPTION_LEXER_ANALYSIS) || options.hasOption (OPTION_LEXER_ANALYSIS))
        {
            return getAnalysisFile (options, LEXER_ANALYSIS_FILE);
        }
        return null;
    }

    public static File getParserAnalysisFile (OptionMap options)
    {
        if (current ().m_options.hasOption (OPTION_ANALYSIS) || options.hasOption (OPTION_ANALYSIS))
        {
            return getAnalysisFile (options, PARSER_ANALYSIS_FILE);
        }
        return null;
    }

    /**
     * Gets an analysis file in the directory that <code>-analysisdir</code>
     * selects, or in the working directory.
     *
     * @param   options
     *          the code generator's options.
     * @param   fileName
     *          the name of the analysis file.
     * @return  the analysis file.
     */
    private static File getAnalysisFile (OptionMap options, String fileName)
    {
        String dir = options.getArgument (OPTION_ANALYSIS_DIR);
        if (dir == null)
        {
            dir = current ().m_options.getArgument (OPTION_ANALYSIS_DIR);
        }
        if (dir == null)
        {
            return new File (fileName);
        }
        return new File (dir, fileName);
    }

    public static boolean getDefaultReduce (OptionMap options)
    {
        return current ().m_options.hasOption (OPTION_DEFAULTREDUCE) || options.hasOption (OPTION_DEFAULTREDUCE);
    }

    public static String getLexerTable (OptionMap options)
    {
        String table = options.getArgument (OPTION_LEXERTABLE);
        if (table != null)
        {
            return table;
        }
        return current ().m_options.getArgument (OPTION_LEXERTABLE);
    }

    /**
     * Checks if the generated lexer uses <code>\0</code> as the end-of-buffer
     * sentinel.  The <code>-eob</code> option decides it.  When it is
     * not given or is <code>auto</code>, the sentinel is used for the
     * compressed table only, where it helps the most.
     *
     * @param   options
     *          the options of the code generator.
     * @param   table
     *          the lexer table format.
     * @return  true if the lexer uses the end-of-buffer sentinel.
     * @throws  IllegalArgumentException
     *          if the option value is not valid.
     * @since   1.0.0
     */
    public static boolean isEob (OptionMap options, String table)
    {
        String value = options.getArgument (OPTION_EOB);
        if (value == null)
        {
            value = current ().m_options.getArgument (OPTION_EOB);
        }
        if (value != null)
        {
            value = checkEob (value);
            if ("on".equals (value))
            {
                return true;
            }
            if ("off".equals (value))
            {
                return false;
            }
        }
        return "compressed".equals (table);
    }

    public static String getParserTable (OptionMap options)
    {
        String table = options.getArgument (OPTION_PARSERTABLE);
        if (table != null)
        {
            return table;
        }
        return current ().m_options.getArgument (OPTION_PARSERTABLE);
    }

    /**
     * Gets the CookCC options, the ones that do not depend on the output
     * language, of the run on the current thread.
     *
     * @return  the options.
     */
    public static OptionMap getOptions ()
    {
        return current ().m_options;
    }

    /**
     * Gets the output languages CookCC supports.
     *
     * @return  the names of the output languages, sorted.
     */
    public static String[] getLanguages ()
    {
        Set<String> keys = new TreeSet<String> (s_codeGenDrivers.stringPropertyNames ());
        keys.remove ("default");
        return keys.toArray (new String[keys.size ()]);
    }
}
