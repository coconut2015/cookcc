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
package org.yuanheng.cookcc.codegen;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.net.URL;
import java.util.Locale;
import java.util.Map;

import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.xtx.XtxRoundTrip;
import org.yuanheng.cookcc.dfa.LexerDFAInfo;
import org.yuanheng.cookcc.dfa.ParserDFAInfo;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.LexerDoc;
import org.yuanheng.cookcc.doc.ParserDoc;
import org.yuanheng.cookcc.interfaces.CodeGen;

import freemarker.cache.TemplateLoader;
import freemarker.core.*;
import freemarker.template.Configuration;
import freemarker.template.ObjectWrapper;
import freemarker.template.Template;
import freemarker.template.TemplateExceptionHandler;

/**
 * A utility class for code generators.
 *
 * @author  Heng Yuan
 */
public abstract class TemplatedCodeGen implements CodeGen
{
    private static Configuration s_configuration;

    static
    {
        HexBI.init ();
        JavaStringResourceBI.init ();
        JavaStringBI.init ();
        ActionCodeBI.init ();
        TypeBI.init ();

        Configuration cfg = new Configuration ();
        // an exception is thrown to Main, which reports it, so do not print it too
        cfg.setLogTemplateExceptions (false);
        cfg.setTemplateExceptionHandler (TemplateExceptionHandler.RETHROW_HANDLER);
        cfg.setTemplateLoader (new TemplateLoader ()
        {
            public Object findTemplateSource (String name) throws IOException
            {
                return getClass ().getClassLoader ().getResource (name);
            }

            public long getLastModified (Object templateSource)
            {
                return 0;
            }

            public Reader getReader (Object templateSource, String encoding) throws IOException
            {
                URL url = (URL)templateSource;
                Reader reader = new InputStreamReader (url.openStream (), "UTF-8");
                if (TemplateCoverage.getDirectory () == null)
                {
                    return reader;
                }
                // template coverage runs load the templates with markers
                return new StringReader (TemplateCoverage.readMarked (getTemplateName (url), reader));
            }

            public void closeTemplateSource (Object templateSource) throws IOException
            {
            }
        });
        cfg.setObjectWrapper (ObjectWrapper.BEANS_WRAPPER);
        // some languages write numbers with other digits
        cfg.setLocale (Locale.ENGLISH);
        if (TemplateCoverage.getDirectory () != null)
        {
            cfg.setSharedVariable (TemplateCoverage.MARK_FUNCTION, TemplateCoverage.getMarkFunction ());
        }
        s_configuration = cfg;
    }

    /**
     * Gets the template name of a template URL, which is the path after
     * <code>templates/</code>, prefixed with it.
     */
    private static String getTemplateName (URL url)
    {
        String path = url.toString ();
        int index = path.lastIndexOf ("templates/");
        return index < 0 ? path : path.substring (index);
    }

    public static Template getTemplate (String source)
    {
        try
        {
            return s_configuration.getTemplate (source);
        }
        catch (IOException ex)
        {
            ex.printStackTrace ();
            return null;
        }
    }

    /**
     * Checks if the tables of this code generator go through XTX when the
     * <code>cookcc.viaxtx</code> system property is on.
     *
     * @return  true for the code generators that tests run through XTX.
     */
    protected boolean isXtxRoundTrip ()
    {
        return false;
    }

    /**
     * Checks if this code generator can write the lexer table.  It is called
     * before the table is built.  Every table is allowed by default.
     *
     * @param   table
     *          the lexer table: full, ecs or compressed.
     * @param   unicode
     *          true for a 16-bit (Unicode) lexer.
     * @throws  IllegalArgumentException
     *          if the table cannot be written.
     */
    protected void checkLexerTable (String table, boolean unicode)
    {
    }

    /**
     * Checks if this code generator can write a lexer that matches the bytes
     * of UTF-8 text.  None can by default.
     *
     * @return  true if it can.
     */
    protected boolean isUtf8Supported ()
    {
        return false;
    }

    private void checkUtf8 (boolean unicode)
    {
        if (unicode)
        {
            throw new IllegalArgumentException ("utf8 and unicode cannot be used together.");
        }
        if (!isUtf8Supported ())
        {
            throw new IllegalArgumentException ("utf8 can only be used with -lang xtx.  For other output, use unicode instead.");
        }
    }

    public void setup (Map<String, Object> map, Document doc) throws IOException
    {
        OptionMap options = getOptions ();
        boolean unicode = doc.isUnicode () || Main.isUnicode (options);
        if (doc.isUtf8 () || Main.isUtf8 (options))
        {
            checkUtf8 (unicode);
        }

        LexerDoc lexer = doc.getLexer ();
        ParserDoc parser = doc.getParser ();

        // The table choice can come from the command line, a -A option of the
        // annotation processor, @CookCCOption or the input file, so check it
        // here, where they all meet.
        if (lexer != null)
        {
            String table = Main.getLexerTable (options);
            if (table == null)
            {
                table = lexer.getTable ();
            }
            lexer.setTable (Main.checkTable ("lexer", table, Main.LEXER_TABLES));
            checkLexerTable (lexer.getTable (), unicode);
        }
        if (parser != null)
        {
            String table = Main.getParserTable (options);
            if (table == null)
            {
                table = parser.getTable ();
            }
            parser.setTable (Main.checkTable ("parser", table, Main.PARSER_TABLES));
            if (Main.getDefaultReduce (options))
            {
                parser.setDefaultReduce (true);
            }
        }

        map.put ("debug", Main.isDebug (options));
        map.put ("tokens", doc.getTokens ());
        map.put ("code", doc.getCode ());
        map.put ("unicode", Boolean.valueOf (unicode));

        if (lexer != null)
            map.put ("lexer", LexerDFAInfo.getLexerDFAInfo (doc, options));
        if (parser != null)
            map.put ("parser", ParserDFAInfo.getParserDFAInfo (doc, options));

        // tests check that XTX holds everything the code generators need
        if (XtxRoundTrip.isOn () && isXtxRoundTrip ())
        {
            try
            {
                XtxRoundTrip.apply (map, doc);
            }
            catch (IOException ex)
            {
                throw ex;
            }
            catch (Exception ex)
            {
                throw new IOException ("XTX round trip failed: " + ex, ex);
            }
        }
    }
}
