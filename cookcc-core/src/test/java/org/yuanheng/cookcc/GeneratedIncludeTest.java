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

import static org.yuanheng.cookcc.GeneratedCode.list;

import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.yuanheng.cookcc.doc.Document;

/**
 * Tests yyPushInput and yyPopInput of a generated lexer
 * (grammars/includes.xcc), with and without line mode and Unicode input.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "linemode={0}, unicode={1}")
@MethodSource ("parameters")
public class GeneratedIncludeTest
{
    @TempDir
    public static File s_folder;

    /** The compiled lexer for each parameter combination, generated once. */
    private static final Map<String, GeneratedCode> s_lexers = new HashMap<String, GeneratedCode> ();

    public static List<Arguments> parameters ()
    {
        List<Arguments> list = new ArrayList<Arguments> ();
        for (Boolean lineMode : new Boolean[] { Boolean.FALSE, Boolean.TRUE })
        {
            list.add (Arguments.of (lineMode, Boolean.FALSE));
            list.add (Arguments.of (lineMode, Boolean.TRUE));
        }
        return list;
    }

    private static File newFolder () throws IOException
    {
        File dir = File.createTempFile ("dir", "", s_folder);
        if (!dir.delete () || !dir.mkdir ())
        {
            throw new IOException ("Unable to create folder " + dir);
        }
        return dir;
    }

    private final boolean m_lineMode;
    private final boolean m_unicode;

    public GeneratedIncludeTest (Boolean lineMode, Boolean unicode)
    {
        m_lineMode = lineMode.booleanValue ();
        m_unicode = unicode.booleanValue ();
    }

    /**
     * Returns a new instance of the lexer for this parameter combination.
     * The code is generated and compiled the first time only.
     */
    private GeneratedCode lexer () throws Exception
    {
        String key = m_lineMode + "/" + m_unicode;
        GeneratedCode lexer = s_lexers.get (key);
        if (lexer == null)
        {
            Document doc = GeneratedCode.parseXml (GeneratedCode.grammar ("includes.xcc"));
            doc.getLexer ().setLineMode (m_lineMode);
            String[] options = m_unicode ? new String[] { "-unicode" } : new String[0];
            lexer = GeneratedCode.generate (doc, newFolder (), "IncludeLexer", options);
            s_lexers.put (key, lexer);
        }
        return lexer.newInstance ();
    }

    /**
     * Writes an include file.
     *
     * @param   text
     *          the ASCII content of the file.
     * @return  the absolute path of the file.
     */
    private static String includeFile (String text) throws IOException
    {
        File file = File.createTempFile ("include", ".txt", s_folder);
        OutputStream os = new FileOutputStream (file);
        try
        {
            os.write (text.getBytes ("US-ASCII"));
        }
        finally
        {
            os.close ();
        }
        return file.getAbsolutePath ();
    }

    /**
     * Calls a public method of the lexer that takes one argument.
     */
    private static Object invoke (GeneratedCode lexer, String name, Class<?> type, Object arg) throws Exception
    {
        Object instance = lexer.getInstance ();
        Method method = instance.getClass ().getMethod (name, type);
        try
        {
            return method.invoke (instance, arg);
        }
        catch (InvocationTargetException ex)
        {
            if (ex.getCause () instanceof Exception)
            {
                throw (Exception)ex.getCause ();
            }
            throw ex;
        }
    }

    /**
     * Opens a file with the generated lexer's own open () and pushes it with yyPushInput ().
     *
     * @return  the pushed input.  The yyWrap () of the grammar closes it at its end; a test that
     *          pops it earlier has to close it.
     */
    private Closeable pushInput (GeneratedCode lexer, String file) throws Exception
    {
        Method open = lexer.getInstance ().getClass ().getDeclaredMethod ("open", String.class);
        open.setAccessible (true);
        Object input = open.invoke (null, file);
        invoke (lexer, "yyPushInput", m_unicode ? Reader.class : InputStream.class, input);
        return (Closeable)input;
    }

    @Test
    public void testPushInputBeforeLex () throws Exception
    {
        // yyPushInput () before the first yyLex () used to throw a NullPointerException,
        // since the buffer did not exist yet
        GeneratedCode lexer = lexer ();
        lexer.setInput ("b\n");
        pushInput (lexer, includeFile ("x\n"));
        lexer.call ("yyLex");
        Assertions.assertEquals (list ("WORD:x", "NL", "WORD:b", "NL", "EOF"), lexer.getOut ());
    }

    @Test
    public void testPushAndPopInputBeforeLex () throws Exception
    {
        GeneratedCode lexer = lexer ();
        lexer.setInput ("b\n");
        Closeable input = pushInput (lexer, includeFile ("x\n"));
        lexer.call ("yyPopInput");
        input.close ();
        lexer.call ("yyLex");
        Assertions.assertEquals (list ("WORD:b", "NL", "EOF"), lexer.getOut ());
    }

    @Test
    public void testOneCharBufferGrows () throws Exception
    {
        // the buffer used to grow by half its size, which is nothing for a buffer of one
        GeneratedCode lexer = lexer ();
        invoke (lexer, "setBufferSize", int.class, Integer.valueOf (1));
        List<String> out = Assertions.assertTimeoutPreemptively (Duration.ofSeconds (30),
            () -> lexer.lex ("abc de\n"));
        Assertions.assertEquals (list ("WORD:abc", "WORD:de", "NL", "EOF"), out);
    }

    @Test
    public void testOpenReadsUtf8 () throws Exception
    {
        // open () reads UTF-8 whatever the default charset is; the byte lexer reads raw bytes
        File file = File.createTempFile ("utf8", ".txt", s_folder);
        byte[] bytes = "\u00e9\u20ac".getBytes ("UTF-8");
        OutputStream os = new FileOutputStream (file);
        try
        {
            os.write (bytes);
        }
        finally
        {
            os.close ();
        }
        Method open = lexer ().getInstance ().getClass ().getDeclaredMethod ("open", String.class);
        open.setAccessible (true);
        Object input = open.invoke (null, file.getPath ());
        if (m_unicode)
        {
            Reader reader = (Reader)input;
            try
            {
                char[] chars = new char[10];
                int n = reader.read (chars);
                Assertions.assertEquals ("\u00e9\u20ac", new String (chars, 0, n));
            }
            finally
            {
                reader.close ();
            }
        }
        else
        {
            InputStream is = (InputStream)input;
            try
            {
                byte[] read = new byte[10];
                int n = is.read (read);
                Assertions.assertEquals (bytes.length, n);
            }
            finally
            {
                is.close ();
            }
        }
    }

    @Test
    public void testIncludeEndingWithNewLine () throws Exception
    {
        // In line mode, the lexer reaches the end of the included file at the
        // start of a token, right after the new line.
        String file = includeFile ("x\n");
        Assertions.assertEquals (list ("WORD:a", "NL", "WORD:x", "NL", "NL", "WORD:b", "NL", "EOF"),
                                 lexer ().lex ("a\n#include " + file + "\nb\n"));
    }

    @Test
    public void testIncludeWithoutNewLine () throws Exception
    {
        String file = includeFile ("x");
        Assertions.assertEquals (list ("WORD:a", "NL", "WORD:x", "NL", "WORD:b", "NL", "EOF"),
                                 lexer ().lex ("a\n#include " + file + "\nb\n"));
    }

    @Test
    public void testNestedIncludes () throws Exception
    {
        String inner = includeFile ("y\n");
        String outer = includeFile ("x\n#include " + inner + "\nz\n");
        Assertions.assertEquals (list ("WORD:x", "NL", "WORD:y", "NL", "NL", "WORD:z", "NL", "NL", "WORD:b", "EOF"),
                                 lexer ().lex ("#include " + outer + "\nb"));
    }

    @Test
    public void testPopInputFromActionIntoSmallBuffer () throws Exception
    {
        // "#tiny" makes the buffer two characters long, so the "#end" action's
        // yyPopInput () has to replace the buffer to restore "\nb c d e\n".
        String file = includeFile ("x\n#end\n");
        Assertions.assertEquals (list ("WORD:a", "NL", "WORD:x", "NL", "NL", "NL", "WORD:b", "WORD:c", "WORD:d", "WORD:e", "NL", "EOF"),
                                 lexer ().lex ("a\n#tiny " + file + "\nb c d e\n"));
    }
}
