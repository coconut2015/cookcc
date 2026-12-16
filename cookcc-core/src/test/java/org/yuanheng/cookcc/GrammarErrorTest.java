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

import java.io.*;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.exception.FatalErrorException;
import org.yuanheng.cookcc.input.xml.XmlParser;
import org.yuanheng.cookcc.input.yacc.YaccParser;
import org.yuanheng.cookcc.lexer.Lexer;
import org.yuanheng.cookcc.parser.Parser;

/**
 * Checks the errors CookCC reports for bad grammars.  Each file in the
 * grammars/errors test resources is one bad grammar, and states the error it
 * must give in a comment of the form
 * <pre>
 * &lt;!-- expect: ExceptionClassSimpleName: message --&gt;
 * </pre>
 * where the message is the exception's {@link Throwable#toString ()}.  A
 * file that is not well-formed XML, or that has a tag or attribute that
 * CookCC does not know, expects a FatalErrorException, whose
 * message is the text the command line tool prints after "error: ", with
 * the file's name in place of its path.  To add a case, add a file.
 *
 * @author  Heng Yuan
 */
public class GrammarErrorTest
{
    private final static Pattern s_expect = Pattern.compile ("<!--\\s*expect:\\s*(\\w+):\\s(.*?)\\s*-->", Pattern.DOTALL);

    /**
     * Lists the bad grammars.
     *
     * @return  the .xcc files in grammars/errors, sorted by name, each named
     *          after its file name.
     */
    static List<Named<File>> grammars () throws Exception
    {
        URL url = GeneratedCode.class.getResource ("grammars/errors");
        Assertions.assertNotNull (url, "Missing test resource directory grammars/errors");
        File[] files = new File (url.toURI ()).listFiles ((dir, name) -> name.endsWith (".xcc"));
        Assertions.assertNotNull (files);
        Assertions.assertTrue (files.length > 0, "No .xcc files in grammars/errors");
        Arrays.sort (files);
        List<Named<File>> list = new ArrayList<Named<File>> ();
        for (File file : files)
        {
            list.add (Named.of (file.getName (), file));
        }
        return list;
    }

    private static String readFile (File file) throws IOException
    {
        StringBuilder builder = new StringBuilder ();
        InputStream is = new FileInputStream (file);
        try
        {
            Reader reader = new InputStreamReader (is, "UTF-8");
            char[] buffer = new char[4096];
            int length;
            while ((length = reader.read (buffer)) > 0)
            {
                builder.append (buffer, 0, length);
            }
        }
        finally
        {
            is.close ();
        }
        return builder.toString ();
    }

    @ParameterizedTest (name = "{0}")
    @MethodSource ("grammars")
    public void testGrammarError (File file) throws Exception
    {
        Matcher matcher = s_expect.matcher (readFile (file));
        Assertions.assertTrue (matcher.find (), file.getName () + " has no \"expect:\" comment");
        String expectedClass = matcher.group (1);
        String expectedMessage = matcher.group (2);

        Exception ex = Assertions.assertThrows (Exception.class, () ->
        {
            Document doc = GeneratedCode.parseXml (file);
            Lexer.getLexer (doc, new OptionMap ());
            Parser.getParser (doc, new OptionMap ());
        }, file.getName () + " was accepted");
        Assertions.assertEquals (expectedClass, ex.getClass ().getSimpleName (), file.getName ());
        String message;
        if (ex instanceof FatalErrorException)
        {
            // XML errors start with the file's path, which depends on
            // where the tests run
            message = ex.getMessage ().replace (file.getPath (), file.getName ());
        }
        else
        {
            // CookCC's exceptions put their text in toString (), not getMessage ()
            message = ex.toString ();
        }
        Assertions.assertEquals (expectedMessage, message, file.getName ());
    }

    /**
     * A missing input file is reported as an error that names the file, with no
     * stack trace.
     */
    @Test
    public void testMissingFile () throws Exception
    {
        File file = new File ("nosuchdir", "nosuch.xcc");
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> XmlParser.parse (file));
        Assertions.assertTrue (ex.getMessage ().startsWith (file.getPath ()), ex.getMessage ());
        Assertions.assertNull (ex.getCause ());
    }

    /**
     * A missing yacc input file is reported the same way as a missing .xcc file.
     */
    @Test
    public void testMissingYaccFile () throws Exception
    {
        File file = new File ("nosuchdir", "nosuch.y");
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> YaccParser.parse (file));
        Assertions.assertTrue (ex.getMessage ().startsWith (file.getPath ()), ex.getMessage ());
        Assertions.assertNull (ex.getCause ());
    }
}
