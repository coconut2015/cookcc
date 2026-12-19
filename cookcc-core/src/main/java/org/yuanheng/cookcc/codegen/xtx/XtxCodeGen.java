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
package org.yuanheng.cookcc.codegen.xtx;

import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.*;

import org.xml.sax.SAXParseException;

import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.TemplatedCodeGen;
import org.yuanheng.cookcc.codegen.options.OutputOption;
import org.yuanheng.cookcc.dfa.LexerDFAInfo;
import org.yuanheng.cookcc.dfa.ParserDFAInfo;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.exception.*;
import org.yuanheng.cookcc.interfaces.CodeGen;
import org.yuanheng.cookcc.interfaces.OptionHandler;

/**
 * Writes the tables of a grammar as XTX (XML Table Exchange), for code
 * generators of other languages (<code>-lang xtx</code>).
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class XtxCodeGen extends TemplatedCodeGen implements CodeGen
{
    public static String OPTION_DOCTYPE = "-doctype";

    /** a message about the input file, such as XML that is not well formed */
    public final static String SECTION_INPUT = "input";
    /** a message about a lexer pattern or state */
    public final static String SECTION_LEXER = "lexer";
    /** a message about a parser rule or token */
    public final static String SECTION_PARSER = "parser";
    /** a message about the grammar as a whole */
    public final static String SECTION_GRAMMAR = "grammar";
    /** an error that is a bug in CookCC */
    public final static String SECTION_INTERNAL = "internal";

    private final OutputOption m_outputOption = new OutputOption ();

    private final OptionHandler m_doctypeOption = new OptionHandler ()
    {
        @Override
        public String getOption ()
        {
            return OPTION_DOCTYPE;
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
            return OPTION_DOCTYPE + "\t\t\t\tWrite a DOCTYPE line that names xtx.dtd.";
        }
    };

    private final OptionMap m_options = new OptionMap ();

    {
        m_options.registerOptionHandler (m_outputOption);
        m_options.registerOptionHandler (m_doctypeOption);
    }

    /**
     * Gets the XTX document of a grammar.
     *
     * @param   doc
     *          the grammar.
     * @param   messages
     *          the errors and warnings found.
     * @return  the XTX document.
     * @throws  Exception
     *          if the tables cannot be built.
     */
    public String getXtx (Document doc, List<XtxMessage> messages) throws Exception
    {
        Map<String, Object> map = new HashMap<String, Object> ();
        LexerDFAInfo lexer = null;
        ParserDFAInfo parser = null;
        boolean unicode = false;
        if (!XtxMessage.hasError (messages))
        {
            setup (map, doc);
            lexer = (LexerDFAInfo)map.get ("lexer");
            parser = (ParserDFAInfo)map.get ("parser");
            unicode = ((Boolean)map.get ("unicode")).booleanValue ();
        }
        Package p = Package.getPackage ("org.yuanheng.cookcc");
        String version = p == null ? null : p.getImplementationVersion ();
        return XtxWriter.write (doc, lexer, parser, unicode, messages,
                                m_options.hasOption (OPTION_DOCTYPE), version == null ? "unknown" : version);
    }

    @Override
    public void generateOutput (Document doc) throws Exception
    {
        List<XtxMessage> messages = Main.getMessages ();
        if (messages == null)
        {
            messages = new ArrayList<XtxMessage> ();
        }
        String xtx;
        try
        {
            xtx = getXtx (doc, messages);
        }
        catch (RuntimeException ex)
        {
            Throwable cause = ex instanceof FatalErrorException && ex.getCause () != null ? ex.getCause () : ex;
            String section;
            String type = Main.getErrorType ();
            if ("pattern".equals (type))
            {
                section = SECTION_LEXER;
            }
            else if ("rhs".equals (type))
            {
                section = SECTION_PARSER;
            }
            else if (cause instanceof UnknownNameException)
            {
                section = SECTION_LEXER;
                type = "pattern";
            }
            else if (cause instanceof ParserException)
            {
                section = SECTION_PARSER;
                type = "grammar";
            }
            else if (cause instanceof LexerException || cause instanceof CCLException ||
                     cause instanceof EscapeSequenceException || cause instanceof UnknownNameException)
            {
                section = SECTION_LEXER;
                type = "pattern";
            }
            else if (cause instanceof CookCCException || cause instanceof IllegalArgumentException)
            {
                section = SECTION_GRAMMAR;
                type = "grammar";
            }
            else
            {
                section = SECTION_INTERNAL;
                type = "internal";
            }
            FatalErrorException error = ex instanceof FatalErrorException ? (FatalErrorException)ex
                : new FatalErrorException (ex.getMessage () == null ? ex.toString () : ex.getMessage (), ex);
            reportError (section, type, error, cause);
            return;
        }
        write (xtx);
    }

    /**
     * Writes an XTX document with only an error, and stops CookCC.
     *
     * @param   section
     *          the section of the error, such as {@link #SECTION_INPUT}.
     * @param   type
     *          the type of the error.
     * @param   error
     *          the error, whose message goes into the XTX.
     * @param   cause
     *          the exception that the error came from, for the line number; or null.
     * @throws  Exception
     *          always: the error, marked as reported, or an exception from writing the output.
     */
    public void reportError (String section, String type, FatalErrorException error, Throwable cause) throws Exception
    {
        XtxMessage message = new XtxMessage (true, section, type, error.getMessage ());
        if (cause instanceof CookCCException)
        {
            message.setPosition (((CookCCException)cause).getLineNumber (), 0);
        }
        for (Throwable t = cause; t != null; t = t.getCause ())
        {
            if (t instanceof SAXParseException)
            {
                SAXParseException ex = (SAXParseException)t;
                message.setPosition (Math.max (ex.getLineNumber (), 0), Math.max (ex.getColumnNumber (), 0));
                break;
            }
        }
        if (!SECTION_INPUT.equals (section))
        {
            message.setCallerId (Main.getErrorId ());
            message.setOffset (Main.getErrorOffset ());
            if (message.getLine () <= 0 && Main.getErrorType () != null)
            {
                message.setPosition (Main.getErrorLine (), 0);
            }
        }
        List<XtxMessage> messages = Main.getMessages ();
        if (messages == null)
        {
            messages = new ArrayList<XtxMessage> ();
        }
        messages.add (message);
        write (getXtx (null, messages));
        throw new FatalErrorException (error.getMessage (), error.getCause (), true);
    }

    private void write (String xtx) throws Exception
    {
        OutputStream os = m_outputOption.getOutput () == null ? System.out : new FileOutputStream (m_outputOption.getOutput ());
        Writer writer = new OutputStreamWriter (os, "UTF-8");
        try
        {
            writer.write (xtx);
        }
        finally
        {
            if (os == System.out)
            {
                writer.flush ();
            }
            else
            {
                writer.close ();
            }
        }
    }

    @Override
    public OptionMap getOptions ()
    {
        return m_options;
    }
}
