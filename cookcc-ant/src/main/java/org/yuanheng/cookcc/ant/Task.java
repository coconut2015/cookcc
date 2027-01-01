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
package org.yuanheng.cookcc.ant;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

import org.apache.tools.ant.AntClassLoader;
import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.Project;
import org.apache.tools.ant.taskdefs.Execute;
import org.apache.tools.ant.types.Commandline;
import org.apache.tools.ant.types.Path;
import org.apache.tools.ant.types.Reference;
import org.apache.tools.ant.util.JavaEnvUtils;
import org.apache.tools.ant.util.LoaderUtils;

/**
 * @author  Heng Yuan
 */
public class Task extends org.apache.tools.ant.Task
{
    public static class Option
    {
        private String m_name;
        private String m_value;
        public void setName (String name)
        {
            m_name = name;
        }
        public void setValue (String value)
        {
            m_value = value;
        }
    }

    private String m_lexerTable;
    private String m_parserTable;
    private boolean m_debug;
    private boolean m_analysis;
    private boolean m_defaultReduce;
    private String m_lang;
    private File m_destDir = null;
    private File m_srcDir = null;
    private Path m_classpath = null;
    private String m_encoding;

    private final ArrayList<Option> m_options = new ArrayList<Option> ();

    private final ArrayList<String> m_aptFiles = new ArrayList<String> ();
    private final ArrayList<String> m_xccFiles = new ArrayList<String> ();

    public void setSrcDir (File srcDir)
    {
        if (!srcDir.exists () || !srcDir.isDirectory ())
        {
            throw new IllegalArgumentException ("Invalid source directory.");
        }
        m_srcDir = srcDir;
    }

    public void setDestDir (File destDir)
    {
        if (!destDir.exists () || !destDir.isDirectory ())
            throw new IllegalArgumentException ("Invalid destination directory.");
        m_destDir = destDir;
    }

    /**
     * Sets the class path that javac uses to resolve the classes that Java
     * annotation grammars import, such as the classes of the project's
     * libraries.
     *
     * @param   classpath
     *          the class path.
     */
    public void setClasspath (Path classpath)
    {
        createClasspath ().append (classpath);
    }

    /**
     * Sets the class path of Java annotation grammars to a path defined
     * elsewhere in the build file.
     *
     * @param   ref
     *          the reference to the path.
     */
    public void setClasspathRef (Reference ref)
    {
        createClasspath ().setRefid (ref);
    }

    /**
     * Creates the nested &lt;classpath&gt; element, the class path of Java
     * annotation grammars.
     *
     * @return  the class path, to which the nested element adds its entries.
     */
    public Path createClasspath ()
    {
        if (m_classpath == null)
        {
            m_classpath = new Path (getProject ());
        }
        return m_classpath.createPath ();
    }

    /**
     * Sets the encoding of Java annotation grammars.  Without it, javac uses
     * its default encoding.
     *
     * @param   encoding
     *          the encoding, such as UTF-8.
     */
    public void setEncoding (String encoding)
    {
        m_encoding = encoding;
    }

    public void setLexerTable (String table)
    {
        m_lexerTable = checkTable ("lexer", table, "ecs", "full", "compressed");
    }

    public void setParserTable (String table)
    {
        m_parserTable = checkTable ("parser", table, "ecs", "compressed");
    }

    /**
     * Checks the name of a table format.  Like the options of CookCC, it can be
     * in any letter case.
     *
     * @param   kind
     *          lexer or parser, for the error message.
     * @param   table
     *          the name.
     * @param   choices
     *          the valid names, in lower case.
     * @return  the name in lower case.
     */
    private static String checkTable (String kind, String table, String... choices)
    {
        String lower = table.toLowerCase (Locale.ROOT);
        if (!Arrays.asList (choices).contains (lower))
        {
            throw new IllegalArgumentException ("Unknown " + kind + " table: " + table);
        }
        return lower;
    }

    public void setLang (String lang)
    {
        m_lang = lang;
    }

    public void setDebug (boolean debug)
    {
        m_debug = debug;
    }

    public void setAnalysis (boolean analysis)
    {
        m_analysis = analysis;
    }

    public void setDefaultReduce (boolean defaultReduce)
    {
        m_defaultReduce = defaultReduce;
    }

    public void setSrc (String files)
    {
        // file names are separated by any white space, such as several spaces or a new line
        String[] fileNames = files.split ("\\s+");
        for (String fileName : fileNames)
        {
            if (fileName.length () == 0)
            {
                continue;
            }
            if (fileName.endsWith (".java"))
            {
                m_aptFiles.add (fileName);
            }
            else
            {
                m_xccFiles.add (fileName);
            }
        }
    }

    public void addConfiguredOption (Option option)
    {
        m_options.add (option);
    }

    /**
     * Check if Ant is running on Java 8 or later, which CookCC requires.
     *
     * @return  true if the current Java version is 8 or later.
     */
    protected boolean isJava8OrLater ()
    {
        return JavaEnvUtils.isAtLeastJavaVersion (JavaEnvUtils.JAVA_1_8);
    }

    @Override
    public void execute ()
    {
        if (!isJava8OrLater ())
            throw new BuildException ("CookCC requires Java 8 or later, but Ant is running on Java " +
                                      JavaEnvUtils.getJavaVersion () + ".");
        if (m_xccFiles.size () > 0)
            executeCookCC (m_xccFiles.toArray (new String[m_xccFiles.size ()]));
        if (m_aptFiles.size () > 0)
            executeApt (m_aptFiles.toArray (new String[m_aptFiles.size ()]));
    }

    protected void executeCookCC (String[] files)
    {
        Commandline cmd = new Commandline ();
        cmd.setExecutable (JavaEnvUtils.getJdkExecutable ("java"));
        cmd.createArgument ().setValue ("-cp");
        cmd.createArgument ().setValue (getCookCCPath ());
        cmd.createArgument ().setValue ("org.yuanheng.cookcc.Main");

        if (m_analysis)
            cmd.createArgument ().setValue ("-analysis");
        if (m_debug)
            cmd.createArgument ().setValue ("-debug");
        if (m_defaultReduce)
            cmd.createArgument ().setValue ("-defaultreduce");
        if (m_lexerTable != null)
        {
            cmd.createArgument ().setValue ("-lexertable");
            cmd.createArgument ().setValue (m_lexerTable);
        }
        if (m_parserTable != null)
        {
            cmd.createArgument ().setValue ("-parsertable");
            cmd.createArgument ().setValue (m_parserTable);
        }
        if (m_lang != null)
        {
            cmd.createArgument ().setValue ("-lang");
            cmd.createArgument ().setValue (m_lang);
        }
        // -d is a Java code generator option, so it has to come after -lang
        if (m_destDir != null && (m_lang == null || "java".equals (m_lang)))
        {
            cmd.createArgument ().setValue ("-d");
            cmd.createArgument ().setValue (m_destDir.getPath ());
        }
        for (Option option : m_options)
        {
            if (option.m_name == null || option.m_name.length () == 0)
                continue;
            cmd.createArgument ().setValue (option.m_name);
            if (option.m_value == null)
                continue;
            cmd.createArgument ().setValue (option.m_value);
        }

        for (String file : files)
        {
            Commandline newCmd = (Commandline)cmd.clone ();
            newCmd.createArgument ().setValue (resolveFile (file));
            if (executeCmd (newCmd))
            {
                throw new BuildException ("Error executing CookCC");
            }
        }
    }

    /**
     * Resolves a file name from the src attribute.  A relative name is
     * relative to the project's base directory, like other file attributes
     * in Ant, not to the directory Ant was started from.
     *
     * @param   fileName
     *          the file name.
     * @return  the path of the file.
     */
    protected String resolveFile (String fileName)
    {
        Project project = getProject ();
        if (project == null)
        {
            return fileName;
        }
        return project.resolveFile (fileName).getPath ();
    }

    /**
     * Finds the class path to run CookCC with, which is where this task was
     * loaded from.
     *
     * @return  the class path.
     */
    protected String getCookCCPath ()
    {
        ClassLoader cl = Task.class.getClassLoader ();
        if (cl instanceof AntClassLoader)
        {
            return ((AntClassLoader)cl).getClasspath ();
        }
        // loaded by Ant itself, such as with ant -lib or from Ant's lib directory
        File file = LoaderUtils.getResourceSource (cl, "org/yuanheng/cookcc/Main.class");
        if (file != null)
        {
            return file.getPath ();
        }
        throw new BuildException ("Unable to determine the runtime path of CookCC.");
    }

    /**
     * Run javac with the CookCC annotation processor.
     *
     * @param   classes
     *          the names of the classes to be processed.
     */
    protected void executeApt (String[] classes)
    {
        if (m_srcDir == null)
            throw new IllegalArgumentException ("Source directory is not specified.");

        Commandline cmd = new Commandline ();
        cmd.setExecutable (getJavacExecutable ());

        // do not compile the source code
        cmd.createArgument ().setValue ("-proc:only");

        // set the CookCC annotation processor
        cmd.createArgument ().setValue ("-processor");
        cmd.createArgument ().setValue ("org.yuanheng.cookcc.input.ap.CookCCProcessor");

        // javac reports the imports that it cannot resolve as errors, even with
        // -proc:only, so the class path also needs the classes that the
        // grammars import.
        String classpath = getCookCCPath () + File.pathSeparatorChar + m_srcDir.getPath ();
        if (m_classpath != null && m_classpath.size () > 0)
        {
            classpath = classpath + File.pathSeparatorChar + m_classpath.toString ();
        }
        cmd.createArgument ().setValue ("-cp");
        cmd.createArgument ().setValue (classpath);

        if (m_encoding != null && m_encoding.length () > 0)
        {
            cmd.createArgument ().setValue ("-encoding");
            cmd.createArgument ().setValue (m_encoding);
        }

        cmd.createArgument ().setValue ("-s");
        cmd.createArgument ().setValue (m_srcDir.getPath ());

        if (m_analysis)
            cmd.createArgument ().setValue ("-Aanalysis");
        if (m_debug)
            cmd.createArgument ().setValue ("-Adebug");
        if (m_defaultReduce)
            cmd.createArgument ().setValue ("-Adefaultreduce");
        if (m_lexerTable != null)
            cmd.createArgument ().setValue ("-Alexertable=" + m_lexerTable);
        if (m_parserTable != null)
            cmd.createArgument ().setValue ("-Aparsertable=" + m_parserTable);
        if (m_lang != null)
            cmd.createArgument ().setValue ("-Alang=" + m_lang);
        if (m_lang == null || "java".equals (m_lang))
        {
            if (m_destDir == null)
                m_destDir = m_srcDir;
            cmd.createArgument ().setValue ("-Ad=" + m_destDir.getPath ());
        }
        for (Option option : m_options)
        {
            if (option.m_name == null || option.m_name.length () == 0)
                continue;
            String arg = option.m_name;
            if (arg.startsWith ("-"))
                arg = arg.substring (1);
            arg = "-A" + arg;
            if (option.m_value != null)
                arg = arg + '=' + option.m_value;
            cmd.createArgument ().setValue (arg);
        }

        for (String className : classes)
        {
            File file = new File (m_srcDir, className);
            cmd.createArgument ().setValue (file.getPath ());
        }

        if (executeCmd (cmd))
        {
            throw new BuildException ("Error executing the CookCC annotation processor");
        }
    }

    /**
     * Locate javac, which is needed to process .java files.
     * <p>
     * javac is only part of a JDK.  If it is not found in the Java installation
     * running Ant, a warning is logged and javac is looked up on the PATH.
     *
     * @return  the path of javac, or just "javac" if it is to be found on the PATH.
     */
    protected String getJavacExecutable ()
    {
        String javac = JavaEnvUtils.getJdkExecutable ("javac");
        if (!new File (javac).isFile ())
        {
            log ("javac was not found in " + System.getProperty ("java.home") +
                 ".  Processing .java files requires a JDK, not a JRE.  Trying javac from the PATH.",
                 Project.MSG_WARN);
        }
        return javac;
    }

    /**
     * Execute a command.
     *
     * @param   cmd
     *          the command to be executed.
     * @return  true if the command could not be started or exited with a
     *          non-zero code; false if it succeeded.
     */
    protected boolean executeCmd (Commandline cmd)
    {
        System.out.println (cmd.toString ());
        int exitValue;
        try
        {
            Execute exe = new Execute ();
            exe.setCommandline (cmd.getCommandline ());
            if (getProject () != null)
            {
                // run in the project's base directory, whatever directory Ant was started from
                exe.setWorkingDirectory (getProject ().getBaseDir ());
            }
            exitValue = exe.execute ();
        }
        catch (Exception ex)
        {
            log ("Unable to run " + cmd.getExecutable () + ": " + ex.getMessage (), Project.MSG_ERR);
            return true;
        }
        if (exitValue != 0)
        {
            log (cmd.getExecutable () + " exited with code " + exitValue + ".", Project.MSG_ERR);
            return true;
        }
        return false;
    }
}
