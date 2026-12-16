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
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.Project;
import org.apache.tools.ant.types.Commandline;
import org.apache.tools.ant.types.Path;
import org.apache.tools.ant.types.Reference;
import org.apache.tools.ant.util.JavaEnvUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for the CookCC Ant task.
 * <p>
 * The task builds a command line and runs it as a separate process.  These
 * tests replace the two methods that touch the environment,
 * {@code executeCmd} and {@code getCookCCPath}, so that the command lines
 * can be checked without starting any process.
 *
 * @author  Heng Yuan
 */
public class TaskTest
{
    private static final String COOKCC_PATH = "cookcc.jar";
    private static final String PROCESSOR = "org.yuanheng.cookcc.input.ap.CookCCProcessor";

    @TempDir
    public File tmp;

    private File newFolder (String name)
    {
        File dir = new File (tmp, name);
        Assertions.assertTrue (dir.mkdirs (), "Unable to create folder " + dir);
        return dir;
    }

    private File newFile (String name) throws IOException
    {
        File file = new File (tmp, name);
        Assertions.assertTrue (file.createNewFile (), "Unable to create file " + file);
        return file;
    }

    /**
     * A task that records the commands instead of executing them.
     */
    private static class RecordingTask extends Task
    {
        final List<String> executables = new ArrayList<String> ();
        final List<List<String>> commands = new ArrayList<List<String>> ();
        boolean fail;

        @Override
        protected String getCookCCPath ()
        {
            return COOKCC_PATH;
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

    /**
     * A task that records the messages it logs.
     */
    private static class LoggingTask extends Task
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

    private static Task.Option option (String name, String value)
    {
        Task.Option option = new Task.Option ();
        option.setName (name);
        option.setValue (value);
        return option;
    }

    private static List<String> list (String... args)
    {
        return Arrays.asList (args);
    }

    //
    // Grammar files (.xcc) are processed by running org.yuanheng.cookcc.Main.
    //

    @Test
    public void testXccFile ()
    {
        RecordingTask task = new RecordingTask ();
        task.setSrc ("grammar.xcc");
        task.execute ();

        Assertions.assertEquals (1, task.commands.size ());
        Assertions.assertTrue (task.executables.get (0).matches ("java(\\.exe)?"));
        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main", "grammar.xcc"),
                             task.commands.get (0));
    }

    @Test
    public void testXccAllSettings ()
    {
        RecordingTask task = new RecordingTask ();
        task.setAnalysis (true);
        task.setDebug (true);
        task.setDefaultReduce (true);
        task.setLexerTable ("compressed");
        task.setParserTable ("ecs");
        task.setLang ("plain");
        task.setSrc ("grammar.xcc");
        task.execute ();

        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main",
                                   "-analysis", "-debug", "-defaultreduce",
                                   "-lexertable", "compressed",
                                   "-parsertable", "ecs",
                                   "-lang", "plain",
                                   "grammar.xcc"),
                             task.commands.get (0));
    }

    @Test
    public void testXccOptions ()
    {
        RecordingTask task = new RecordingTask ();
        task.addConfiguredOption (option ("-class", "MyLexer"));
        task.addConfiguredOption (option ("-public", null));
        // options without a name are ignored
        task.addConfiguredOption (option (null, "ignored"));
        task.addConfiguredOption (option ("", "ignored"));
        task.setSrc ("grammar.xcc");
        task.execute ();

        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main",
                                   "-class", "MyLexer", "-public", "grammar.xcc"),
                             task.commands.get (0));
    }

    @Test
    public void testXccOneCommandPerFile ()
    {
        RecordingTask task = new RecordingTask ();
        task.setDebug (true);
        // files are separated by spaces; extra spaces are ignored
        task.setSrc (" a.xcc  b.xcc ");
        task.execute ();

        Assertions.assertEquals (2, task.commands.size ());
        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main", "-debug", "a.xcc"),
                             task.commands.get (0));
        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main", "-debug", "b.xcc"),
                             task.commands.get (1));
    }

    @Test
    public void testXccSrcAnyWhiteSpace ()
    {
        RecordingTask task = new RecordingTask ();
        // files can also be separated by tabs and new lines, as in a multi-line attribute
        task.setSrc ("a.xcc\n\t c.xcc");
        task.execute ();

        Assertions.assertEquals (2, task.commands.size ());
        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main", "a.xcc"),
                             task.commands.get (0));
        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main", "c.xcc"),
                             task.commands.get (1));
    }

    @Test
    public void testXccSrcRelativeToBaseDir ()
    {
        // a relative file name is relative to the project's base directory,
        // not to the directory Ant was started from
        File baseDir = newFolder ("proj");
        Project project = new Project ();
        project.setBaseDir (baseDir);
        RecordingTask task = new RecordingTask ();
        task.setProject (project);
        File absolute = new File (tmp, "other.xcc");
        task.setSrc ("api.xcc " + absolute.getPath ());
        task.execute ();

        Assertions.assertEquals (2, task.commands.size ());
        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main",
                                   new File (baseDir, "api.xcc").getPath ()),
                             task.commands.get (0));
        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main",
                                   absolute.getPath ()),
                             task.commands.get (1));
    }

    @Test
    public void testXccDestDir ()
    {
        File destDir = newFolder ("dest");
        RecordingTask task = new RecordingTask ();
        task.setDestDir (destDir);
        task.setLang ("java");
        task.addConfiguredOption (option ("-class", "MyLexer"));
        task.setSrc ("grammar.xcc");
        task.execute ();

        // -d is a Java code generator option, so it comes after -lang
        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main",
                                   "-lang", "java", "-d", destDir.getPath (),
                                   "-class", "MyLexer", "grammar.xcc"),
                             task.commands.get (0));
    }

    @Test
    public void testXccDestDirDefaultLanguage ()
    {
        File destDir = newFolder ("dest");
        RecordingTask task = new RecordingTask ();
        task.setDestDir (destDir);
        task.setSrc ("grammar.xcc");
        task.execute ();

        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main",
                                   "-d", destDir.getPath (), "grammar.xcc"),
                             task.commands.get (0));
    }

    @Test
    public void testXccDestDirOtherLanguage ()
    {
        File destDir = newFolder ("dest");
        RecordingTask task = new RecordingTask ();
        task.setDestDir (destDir);
        task.setLang ("yacc");
        task.setSrc ("grammar.xcc");
        task.execute ();

        // only the Java code generator has the -d option
        Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main",
                                   "-lang", "yacc", "grammar.xcc"),
                             task.commands.get (0));
    }

    @Test
    public void testXccFailureStopsAtFirstFile ()
    {
        RecordingTask task = new RecordingTask ();
        task.fail = true;
        task.setSrc ("a.xcc b.xcc");
        try
        {
            task.execute ();
            Assertions.fail ("expected the task to fail");
        }
        catch (BuildException ex)
        {
            Assertions.assertEquals ("Error executing CookCC", ex.getMessage ());
        }
        Assertions.assertEquals (1, task.commands.size ());
    }

    @Test
    public void testNoSourceDoesNothing ()
    {
        RecordingTask task = new RecordingTask ();
        task.execute ();
        Assertions.assertTrue (task.commands.isEmpty ());

        task.setSrc ("   ");
        task.execute ();
        Assertions.assertTrue (task.commands.isEmpty ());
    }

    //
    // Java files are processed by running javac with the CookCC annotation processor.
    //

    @Test
    public void testJavaFile () throws Exception
    {
        File srcDir = newFolder ("src");
        RecordingTask task = new RecordingTask ();
        task.setSrcDir (srcDir);
        task.setSrc ("pkg/Lexer.java");
        task.execute ();

        String src = srcDir.getPath ();
        Assertions.assertEquals (1, task.commands.size ());
        Assertions.assertTrue (task.executables.get (0).matches ("javac(\\.exe)?"));
        Assertions.assertEquals (list ("-proc:only",
                                   "-processor", PROCESSOR,
                                   "-cp", COOKCC_PATH + File.pathSeparatorChar + src,
                                   "-s", src,
                                   "-Ad=" + src,
                                   new File (srcDir, "pkg/Lexer.java").getPath ()),
                             task.commands.get (0));
    }

    @Test
    public void testJavaAllSettings () throws Exception
    {
        File srcDir = newFolder ("src");
        File destDir = newFolder ("dest");
        RecordingTask task = new RecordingTask ();
        task.setSrcDir (srcDir);
        task.setDestDir (destDir);
        task.setAnalysis (true);
        task.setDebug (true);
        task.setDefaultReduce (true);
        task.setLexerTable ("full");
        task.setParserTable ("compressed");
        task.setLang ("java");
        // a leading "-" is removed, and the value is appended with "="
        task.addConfiguredOption (option ("-generics", null));
        task.addConfiguredOption (option ("class", "MyParser"));
        task.setSrc ("A.java B.java");
        task.execute ();

        String src = srcDir.getPath ();
        Assertions.assertEquals (1, task.commands.size ());
        Assertions.assertEquals (list ("-proc:only",
                                   "-processor", PROCESSOR,
                                   "-cp", COOKCC_PATH + File.pathSeparatorChar + src,
                                   "-s", src,
                                   "-Aanalysis", "-Adebug", "-Adefaultreduce",
                                   "-Alexertable=full",
                                   "-Aparsertable=compressed",
                                   "-Alang=java",
                                   "-Ad=" + destDir.getPath (),
                                   "-Agenerics", "-Aclass=MyParser",
                                   new File (srcDir, "A.java").getPath (),
                                   new File (srcDir, "B.java").getPath ()),
                             task.commands.get (0));
    }

    @Test
    public void testJavaNonJavaLangHasNoOutputDir () throws Exception
    {
        File srcDir = newFolder ("src");
        RecordingTask task = new RecordingTask ();
        task.setSrcDir (srcDir);
        task.setLang ("plain");
        task.setSrc ("A.java");
        task.execute ();

        List<String> args = task.commands.get (0);
        Assertions.assertTrue (args.contains ("-Alang=plain"));
        for (String arg : args)
        {
            Assertions.assertFalse (arg.startsWith ("-Ad="), arg);
        }
    }

    @Test
    public void testJavaRequiresSrcDir ()
    {
        RecordingTask task = new RecordingTask ();
        task.setSrc ("A.java");
        try
        {
            task.execute ();
            Assertions.fail ("expected the task to fail");
        }
        catch (IllegalArgumentException ex)
        {
            Assertions.assertEquals ("Source directory is not specified.", ex.getMessage ());
        }
        Assertions.assertTrue (task.commands.isEmpty ());
    }

    @Test
    public void testJavaFailure () throws Exception
    {
        RecordingTask task = new RecordingTask ();
        task.fail = true;
        task.setSrcDir (newFolder ("src"));
        task.setSrc ("A.java");
        try
        {
            task.execute ();
            Assertions.fail ("expected the task to fail");
        }
        catch (RuntimeException ex)
        {
            Assertions.assertEquals ("Error executing CookCC using APT", ex.getMessage ());
        }
    }

    @Test
    public void testJavaClasspath () throws Exception
    {
        File srcDir = newFolder ("src");
        File libDir = newFolder ("lib");
        File libJar = newFile ("lib.jar");
        RecordingTask task = new RecordingTask ();
        task.setProject (new Project ());
        task.setSrcDir (srcDir);
        // the nested <classpath> element
        task.createClasspath ().setLocation (libDir);
        // the classpath attribute
        task.setClasspath (new Path (task.getProject (), libJar.getPath ()));
        task.setSrc ("A.java");
        task.execute ();

        // the grammar's class path comes after CookCC and the source directory
        String src = srcDir.getPath ();
        Assertions.assertEquals (list ("-proc:only",
                                   "-processor", PROCESSOR,
                                   "-cp", COOKCC_PATH + File.pathSeparatorChar + src +
                                          File.pathSeparatorChar + libDir.getPath () +
                                          File.pathSeparatorChar + libJar.getPath (),
                                   "-s", src,
                                   "-Ad=" + src,
                                   new File (srcDir, "A.java").getPath ()),
                             task.commands.get (0));
    }

    @Test
    public void testJavaClasspathRef () throws Exception
    {
        File srcDir = newFolder ("src");
        File libDir = newFolder ("lib");
        Project project = new Project ();
        project.addReference ("lib.path", new Path (project, libDir.getPath ()));
        RecordingTask task = new RecordingTask ();
        task.setProject (project);
        task.setSrcDir (srcDir);
        task.setClasspathRef (new Reference (project, "lib.path"));
        task.setSrc ("A.java");
        task.execute ();

        List<String> args = task.commands.get (0);
        Assertions.assertEquals (COOKCC_PATH + File.pathSeparatorChar + srcDir.getPath () +
                                 File.pathSeparatorChar + libDir.getPath (),
                                 args.get (args.indexOf ("-cp") + 1));
    }

    @Test
    public void testJavaEmptyClasspath () throws Exception
    {
        File srcDir = newFolder ("src");
        RecordingTask task = new RecordingTask ();
        task.setProject (new Project ());
        task.setSrcDir (srcDir);
        // an empty <classpath/> adds nothing, not even a separator
        task.createClasspath ();
        task.setSrc ("A.java");
        task.execute ();

        List<String> args = task.commands.get (0);
        Assertions.assertEquals (COOKCC_PATH + File.pathSeparatorChar + srcDir.getPath (),
                                 args.get (args.indexOf ("-cp") + 1));
    }

    private static void write (File file, String text) throws IOException
    {
        Assertions.assertTrue (file.getParentFile ().isDirectory () || file.getParentFile ().mkdirs ());
        Files.write (file.toPath (), text.getBytes (StandardCharsets.UTF_8));
    }

    /**
     * A task that runs javac with the real CookCC annotation processor, which
     * Maven puts on the class path of the tests.
     */
    private static class JavacTask extends Task
    {
        @Override
        protected String getCookCCPath ()
        {
            // Surefire starts the tests with a manifest-only jar, so
            // java.class.path does not have the test class path.
            return System.getProperty ("surefire.test.class.path", System.getProperty ("java.class.path"));
        }
    }

    /**
     * Sets up an annotation grammar that imports a class from a library
     * outside the source directory, and compiles that library.
     *
     * @param   srcDir  the source directory of the grammar.
     * @param   libDir  the class output directory of the library.
     */
    private static void createGrammarWithLibrary (File srcDir, File libDir) throws IOException
    {
        File libSrcDir = new File (libDir.getParentFile (), "libsrc");
        File counter = new File (libSrcDir, "lib/Counter.java");
        write (counter,
               "package lib;\n" +
               "public class Counter\n" +
               "{\n" +
               "\tpublic int count;\n" +
               "}\n");
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler ();
        Assertions.assertNotNull (javac, "the tests need a JDK");
        Assertions.assertTrue (libDir.isDirectory () || libDir.mkdirs ());
        Assertions.assertEquals (0, javac.run (null, null, null, "-d", libDir.getPath (), counter.getPath ()));

        write (new File (srcDir, "pkg/WordLexer.java"),
               "package pkg;\n" +
               "public abstract class WordLexer\n" +
               "{\n" +
               "}\n");
        write (new File (srcDir, "pkg/WordScanner.java"),
               "package pkg;\n" +
               "import lib.Counter;\n" +
               "import org.yuanheng.cookcc.CookCCOption;\n" +
               "import org.yuanheng.cookcc.Lex;\n" +
               "@CookCCOption\n" +
               "public class WordScanner extends WordLexer\n" +
               "{\n" +
               "\tfinal Counter words = new Counter ();\n" +
               "\t@Lex (pattern = \"[a-z]+\")\n" +
               "\tprotected void word ()\n" +
               "\t{\n" +
               "\t\t++words.count;\n" +
               "\t}\n" +
               "\t@Lex (pattern = \"[^a-z]\")\n" +
               "\tprotected void ignore ()\n" +
               "\t{\n" +
               "\t}\n" +
               "\t@Lex (pattern = \"<<EOF>>\")\n" +
               "\tprotected int eof ()\n" +
               "\t{\n" +
               "\t\treturn 0;\n" +
               "\t}\n" +
               "}\n");
    }

    /**
     * Runs javac and CookCC on a grammar that imports a class from a library.
     * With the library on the task's class path, the lexer is generated.
     */
    @Test
    public void testJavaImportFromClasspath () throws Exception
    {
        File srcDir = newFolder ("src");
        File libDir = new File (tmp, "lib");
        createGrammarWithLibrary (srcDir, libDir);

        JavacTask task = new JavacTask ();
        task.setProject (new Project ());
        task.setSrcDir (srcDir);
        task.createClasspath ().setLocation (libDir);
        task.setSrc ("pkg/WordScanner.java");
        task.execute ();

        String lexer = new String (Files.readAllBytes (new File (srcDir, "pkg/WordLexer.java").toPath ()), StandardCharsets.UTF_8);
        Assertions.assertTrue (lexer.contains ("yyLex"), "WordLexer.java was not generated");
    }

    /**
     * Without the library on the class path, javac cannot resolve the import
     * and the task fails.
     */
    @Test
    public void testJavaImportWithoutClasspath () throws Exception
    {
        File srcDir = newFolder ("src");
        File libDir = new File (tmp, "lib");
        createGrammarWithLibrary (srcDir, libDir);

        JavacTask task = new JavacTask ();
        task.setProject (new Project ());
        task.setSrcDir (srcDir);
        task.setSrc ("pkg/WordScanner.java");
        RuntimeException ex = Assertions.assertThrows (RuntimeException.class, () -> task.execute ());
        Assertions.assertEquals ("Error executing CookCC using APT", ex.getMessage ());
    }

    @Test
    public void testXccRunsBeforeJava () throws Exception
    {
        RecordingTask task = new RecordingTask ();
        task.setSrcDir (newFolder ("src"));
        task.setSrc ("A.java grammar.xcc");
        task.execute ();

        Assertions.assertEquals (2, task.commands.size ());
        Assertions.assertTrue (task.executables.get (0).matches ("java(\\.exe)?"));
        Assertions.assertTrue (task.executables.get (1).matches ("javac(\\.exe)?"));
    }

    //
    // Attribute validation.
    //

    @Test
    public void testLexerTableValues ()
    {
        Task task = new Task ();
        task.setLexerTable ("ecs");
        task.setLexerTable ("full");
        task.setLexerTable ("compressed");
        try
        {
            task.setLexerTable ("unknown");
            Assertions.fail ("expected an invalid lexer table to be rejected");
        }
        catch (IllegalArgumentException ex)
        {
            Assertions.assertEquals ("Unknown lexer table: unknown", ex.getMessage ());
        }
    }

    @Test
    public void testParserTableValues ()
    {
        Task task = new Task ();
        task.setParserTable ("ecs");
        task.setParserTable ("compressed");
        try
        {
            // "full" is valid for the lexer, but not for the parser
            task.setParserTable ("full");
            Assertions.fail ("expected an invalid parser table to be rejected");
        }
        catch (IllegalArgumentException ex)
        {
            Assertions.assertEquals ("Unknown parser table: full", ex.getMessage ());
        }
    }

    @Test
    public void testSrcDirMustExist ()
    {
        Task task = new Task ();
        File missing = new File (tmp, "missing");
        IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class,
            () -> task.setSrcDir (missing));
        Assertions.assertEquals ("Invalid source directory.", ex.getMessage ());
    }

    @Test
    public void testDestDirMustBeDirectory () throws Exception
    {
        Task task = new Task ();
        File file = newFile ("file.txt");
        Assertions.assertThrows (IllegalArgumentException.class, () -> task.setDestDir (file));
    }

    //
    // Environment checks.
    //

    @Test
    public void testRequiresJava8 ()
    {
        RecordingTask task = new RecordingTask ()
        {
            @Override
            protected boolean isJava8OrLater ()
            {
                return false;
            }
        };
        task.setSrc ("grammar.xcc");
        try
        {
            task.execute ();
            Assertions.fail ("expected the task to fail");
        }
        catch (BuildException ex)
        {
            Assertions.assertTrue (ex.getMessage ().startsWith ("CookCC requires Java 8 or later"), ex.getMessage ());
        }
        Assertions.assertTrue (task.commands.isEmpty ());
    }

    @Test
    public void testCurrentJavaIsAccepted ()
    {
        Assertions.assertTrue (new Task ().isJava8OrLater ());
    }

    @Test
    public void testJavacFoundInJdk ()
    {
        // the tests run on a JDK, so javac is found without a warning
        LoggingTask task = new LoggingTask ();
        String javac = task.getJavacExecutable ();
        Assertions.assertTrue (new File (javac).isFile (), javac);
        Assertions.assertTrue (task.warnings.isEmpty ());
    }

    //
    // Running commands.
    //

    @Test
    public void testExecuteCmdSuccess ()
    {
        LoggingTask task = new LoggingTask ();
        Commandline cmd = new Commandline ();
        cmd.setExecutable (JavaEnvUtils.getJreExecutable ("java"));
        cmd.createArgument ().setValue ("-version");

        Assertions.assertFalse (task.executeCmd (cmd));
        Assertions.assertTrue (task.errors.isEmpty ());
    }

    @Test
    public void testExecuteCmdReportsExitCode ()
    {
        LoggingTask task = new LoggingTask ();
        Commandline cmd = new Commandline ();
        cmd.setExecutable (JavaEnvUtils.getJreExecutable ("java"));
        cmd.createArgument ().setValue ("-no-such-option");

        Assertions.assertTrue (task.executeCmd (cmd));
        Assertions.assertEquals (1, task.errors.size ());
        Assertions.assertTrue (task.errors.get (0).contains ("exited with code"), task.errors.get (0));
    }

    @Test
    public void testExecuteCmdReportsStartFailure ()
    {
        LoggingTask task = new LoggingTask ();
        Commandline cmd = new Commandline ();
        cmd.setExecutable ("cookcc-no-such-program");

        Assertions.assertTrue (task.executeCmd (cmd));
        Assertions.assertEquals (1, task.errors.size ());
        Assertions.assertTrue (task.errors.get (0).startsWith ("Unable to run cookcc-no-such-program: "), task.errors.get (0));
    }

    //
    // Classpath lookup.
    //

    /**
     * The task can only find the CookCC classpath when Ant loads it through an
     * AntClassLoader, i.e. through &lt;taskdef classpath="..."&gt;.  Loaded any
     * other way (here: the plain test classpath), it fails before running anything.
     */
    @Test
    public void testCookCCPathRequiresAntClassLoader ()
    {
        final List<Commandline> executed = new ArrayList<Commandline> ();
        Task task = new Task ()
        {
            @Override
            protected boolean executeCmd (Commandline cmd)
            {
                executed.add (cmd);
                return false;
            }
        };
        task.setSrc ("grammar.xcc");
        try
        {
            task.execute ();
            Assertions.fail ("expected the task to fail");
        }
        catch (RuntimeException ex)
        {
            Assertions.assertEquals ("Unable to determine the runtime path of CookCC.", ex.getMessage ());
        }
        Assertions.assertTrue (executed.isEmpty ());
    }
}
