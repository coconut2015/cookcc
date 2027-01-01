/*
 * Copyright (c) 2026-2027, Heng Yuan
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
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.Project;
import org.apache.tools.ant.launch.Locator;
import org.apache.tools.ant.types.Commandline;
import org.apache.tools.ant.types.Path;
import org.apache.tools.ant.types.Reference;
import org.apache.tools.ant.util.JavaEnvUtils;
import org.apache.tools.ant.util.LoaderUtils;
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
    static final String COOKCC_PATH = "cookcc.jar";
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

    /**
     * The encoding is an option of javac, not of CookCC, so an empty one is
     * left out and .xcc files, which name their own encoding, don't get it.
     */
    @Test
    public void testEncodingArgument () throws Exception
    {
        File srcDir = newFolder ("src");
        for (String encoding : new String[]{ "UTF-8", "" })
        {
            RecordingTask task = new RecordingTask ();
            task.setSrcDir (srcDir);
            task.setEncoding (encoding);
            task.setSrc ("a.xcc A.java");
            task.execute ();

            Assertions.assertEquals (2, task.commands.size ());
            Assertions.assertFalse (task.commands.get (0).contains ("-encoding"));
            List<String> args = task.commands.get (1);
            int index = args.indexOf ("-encoding");
            if (encoding.length () == 0)
            {
                Assertions.assertEquals (-1, index);
            }
            else
            {
                Assertions.assertEquals (encoding, args.get (index + 1));
            }
        }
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
            Assertions.assertEquals ("Error executing the CookCC annotation processor", ex.getMessage ());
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
     * Sets up an annotation grammar that imports a class from a library
     * outside the source directory, and compiles that library.
     *
     * @param   srcDir
     *          the source directory of the grammar.
     * @param   libDir
     *          the class output directory of the library.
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
     * Generates a lexer from a grammar with the pattern &eacute;+ in the
     * encoding IBM850, which is not the default one of any platform.
     *
     * @param   encoding
     *          the encoding attribute.
     * @return  the generated lexer.
     */
    private String generateIBM850 (String encoding) throws IOException
    {
        File srcDir = newFolder ("src");
        write (new File (srcDir, "WordLexer.java"), "abstract class WordLexer\n{\n}\n");
        String grammar = "import org.yuanheng.cookcc.*;\n" +
                         "@CookCCOption\n" +
                         "class WordScanner extends WordLexer\n" +
                         "{\n" +
                         "    @Lex (pattern = \"\u00e9+\")\n" +
                         "    void word ()\n" +
                         "    {\n" +
                         "    }\n" +
                         "    @Lex (pattern = \"<<EOF>>\")\n" +
                         "    int eof ()\n" +
                         "    {\n" +
                         "        return 0;\n" +
                         "    }\n" +
                         "}\n";
        Files.write (new File (srcDir, "WordScanner.java").toPath (), grammar.getBytes ("IBM850"));

        JavacTask task = new JavacTask ();
        task.setProject (new Project ());
        task.setSrcDir (srcDir);
        task.setEncoding (encoding);
        task.setSrc ("WordScanner.java");
        task.execute ();
        return new String (Files.readAllBytes (new File (srcDir, "WordLexer.java").toPath ()), StandardCharsets.UTF_8);
    }

    @Test
    public void testJavaEncoding () throws Exception
    {
        // the comment of the rule has the pattern
        String lexer = generateIBM850 ("IBM850");
        Assertions.assertTrue (lexer.contains ("// \\u00e9+"), lexer);
    }

    /**
     * With another encoding, the pattern has another character.
     */
    @Test
    public void testJavaWrongEncoding () throws Exception
    {
        String lexer = generateIBM850 ("ISO-8859-1");
        Assertions.assertTrue (lexer.contains ("yyLex"));
        Assertions.assertFalse (lexer.contains ("\\u00e9"), lexer);
    }

    @Test
    public void testJavaUnknownEncoding ()
    {
        Assertions.assertThrows (BuildException.class, () -> generateIBM850 ("no-such-encoding"));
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
        Assertions.assertEquals ("Error executing the CookCC annotation processor", ex.getMessage ());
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

    /**
     * The names can be in any letter case, as on the command line.  The case
     * does not depend on the system language: in Turkish, I is not the upper
     * case of i.
     */
    @Test
    public void testTableLetterCase ()
    {
        Locale locale = Locale.getDefault ();
        try
        {
            Locale.setDefault (new Locale ("tr", "TR"));
            RecordingTask task = new RecordingTask ();
            task.setLexerTable ("ECS");
            task.setParserTable ("Compressed");
            task.setSrc ("grammar.xcc");
            task.execute ();
            Assertions.assertEquals (list ("-cp", COOKCC_PATH, "org.yuanheng.cookcc.Main",
                                           "-lexertable", "ecs",
                                           "-parsertable", "compressed",
                                           "grammar.xcc"),
                                     task.commands.get (0));
        }
        finally
        {
            Locale.setDefault (locale);
        }
        IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class,
            () -> new Task ().setParserTable ("FULL"));
        Assertions.assertEquals ("Unknown parser table: FULL", ex.getMessage ());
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
     * Creates the task in a class loader that is not an AntClassLoader, as with
     * ant -lib, and gets the class path it finds.
     *
     * @param   jar
     *          the CookCC jar, or null if the class loader has no CookCC.
     * @return  the class path.
     */
    private static String getPathWithAntLib (File jar) throws Exception
    {
        List<URL> urls = new ArrayList<URL> ();
        urls.add (LoaderUtils.getClassSource (Project.class).toURI ().toURL ());
        urls.add (LoaderUtils.getClassSource (Locator.class).toURI ().toURL ());
        urls.add (LoaderUtils.getClassSource (Task.class).toURI ().toURL ());
        if (jar != null)
        {
            urls.add (jar.toURI ().toURL ());
        }
        // no parent, which would find the classes of the test
        try (URLClassLoader loader = new URLClassLoader (urls.toArray (new URL[urls.size ()]), null))
        {
            Class<?> taskClass = loader.loadClass (Task.class.getName ());
            Assertions.assertSame (loader, taskClass.getClassLoader ());
            Method method = taskClass.getDeclaredMethod ("getCookCCPath");
            method.setAccessible (true);
            return (String)method.invoke (taskClass.getDeclaredConstructor ().newInstance ());
        }
    }

    /**
     * With ant -lib, the task finds the jar that has CookCC.
     */
    @Test
    public void testCookCCPathWithAntLib () throws Exception
    {
        File jar = new File (newFolder ("with space+plus"), "cookcc.jar");
        try (ZipOutputStream out = new ZipOutputStream (new FileOutputStream (jar)))
        {
            out.putNextEntry (new ZipEntry ("org/yuanheng/cookcc/Main.class"));
            out.closeEntry ();
        }
        Assertions.assertEquals (jar.getCanonicalFile (), new File (getPathWithAntLib (jar)).getCanonicalFile ());
    }

    /**
     * Without CookCC in its class loader, the task fails.
     */
    @Test
    public void testCookCCPathNotFound ()
    {
        InvocationTargetException ex = Assertions.assertThrows (InvocationTargetException.class, () -> getPathWithAntLib (null));
        Assertions.assertEquals ("Unable to determine the runtime path of CookCC.", ex.getCause ().getMessage ());
    }
}
