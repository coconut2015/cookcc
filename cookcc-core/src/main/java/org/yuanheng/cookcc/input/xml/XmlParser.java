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
package org.yuanheng.cookcc.input.xml;

import java.io.*;

import org.xml.sax.ErrorHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import cookxml.core.CookXml;
import cookxml.core.adder.CallFunctionAdder;
import cookxml.core.adder.DefaultAdder;
import cookxml.core.converter.BooleanConverter;
import cookxml.core.creator.DefaultCreator;
import cookxml.core.setter.CallFunctionSetter;
import cookxml.core.setter.DefaultSetter;
import cookxml.core.taglibrary.InheritableTagLibrary;

import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.doc.*;
import org.yuanheng.cookcc.exception.FatalErrorException;

/**
 * @author  Heng Yuan
 */
public class XmlParser
{
    private final static InheritableTagLibrary s_tagLibrary;

    static
    {
        // I normally put setters/adders next to their corresponding creators, but
        // for this tutorial purpose, I separate them into four steps instead.

        // Create a TagLibrary
        InheritableTagLibrary tagLibrary = new InheritableTagLibrary ();

        // setup default setter/adder
        tagLibrary.setSetter (null, null, DefaultSetter.getInstance ());
        tagLibrary.setAdder (null, DefaultAdder.getInstance ());

        // converters
        tagLibrary.setConverter (Boolean.class, BooleanConverter.getInstance ());
        tagLibrary.setConverter (boolean.class, BooleanConverter.getInstance ());

        // Tag Creators
        tagLibrary.setCreator ("cookcc", DefaultCreator.getCreator (Document.class));
        tagLibrary.setCreator ("code", new CodeCreator ());
        tagLibrary.setCreator ("tokens", new TokensCreator ());

        tagLibrary.setCreator ("lexer", DefaultCreator.getCreator (LexerDoc.class));
        tagLibrary.addAdder ("cookcc", new CallFunctionAdder ("setLexer", Document.class, LexerDoc.class));
        tagLibrary.addAdder ("lexer", new RuleDocAdder ());
        tagLibrary.addAdder ("lexer", new CallFunctionAdder ("addShortcut", LexerDoc.class, ShortcutDoc.class));
        tagLibrary.setCreator ("shortcut", new ShortcutCreator ());
        tagLibrary.setCreator ("state", new LexerStateCreator ());
        tagLibrary.setCreator ("rule", new RuleCreator ());
        tagLibrary.setSetter ("rule", "state", new CallFunctionSetter ("addStates", RuleDoc.class, String.class));
        tagLibrary.setCreator ("pattern", new PatternCreator ());
        tagLibrary.setCreator ("action", new ActionCreator ());

        tagLibrary.setCreator ("parser", DefaultCreator.getCreator (ParserDoc.class));
        tagLibrary.addAdder ("cookcc", new CallFunctionAdder ("setParser", Document.class, ParserDoc.class));
        tagLibrary.setCreator ("grammar", new GrammarCreator ());
        tagLibrary.setCreator ("ignore", new IgnoreCreator ());
        tagLibrary.setCreator ("type", new TypeCreator ());
        tagLibrary.setCreator ("rhs", new RhsCreator ());

        // the id that a caller gives an element, copied to the XTX output
        for (String tag : new String[]{ "tokens", "shortcut", "rule", "pattern", "type", "rhs" })
        {
            tagLibrary.setSetter (tag, "id", new CallFunctionSetter ("setCallerId", TreeDoc.class, String.class));
        }
        tagLibrary.setSetter ("grammar", "id", new CallFunctionSetter ("setCallerId", GrammarHelper.class, String.class));
        s_tagLibrary = tagLibrary;
    }

    /**
     * Throws on errors and fatal errors, so that a malformed file stops the
     * parse.  Warnings go through {@link Main#warn(String)}.
     */
    private final static ErrorHandler s_errorHandler = new ErrorHandler ()
    {
        @Override
        public void warning (SAXParseException ex)
        {
            if (Main.isCollectingMessages ())
            {
                Main.warn ("input", "xml", null, ex.getMessage (), Math.max (ex.getLineNumber (), 0));
            }
            else
            {
                Main.warn (ex.getMessage ());
            }
        }

        @Override
        public void error (SAXParseException ex) throws SAXException
        {
            throw ex;
        }

        @Override
        public void fatalError (SAXParseException ex) throws SAXException
        {
            throw ex;
        }
    };

    /**
     * Parses a .xcc file.
     *
     * @param   file
     *          the .xcc file.
     * @return  the document described by the file.
     * @throws  FatalErrorException
     *          if the file cannot be read or is not well-formed XML.  For a syntax error, the
     *          message starts with the file name, line and column.
     */
    public static Document parse (File file)
    {
        try
        {
            CookXml cookXml = new CookXml (null, s_tagLibrary, (Object)null);
            // Stop at the first tag or attribute that CookCC does not know,
            // instead of silently skipping it.
            cookXml.setExceptionHandler (new DecodeErrorHandler (file));
            LineNumberDOMParser parser = new LineNumberDOMParser ();
            // Report syntax errors only through the exception that parse throws,
            // not also on System.err.
            parser.setErrorHandler (s_errorHandler);
            // Pass the bytes, not a Reader, so that the XML parser picks the
            // encoding from the byte order mark or the encoding declaration
            // (UTF-8 if neither is present), not from the platform default.
            InputStream is = new FileInputStream (file);
            try
            {
                InputSource source = new InputSource (is);
                source.setSystemId (file.toURI ().toString ());
                parser.parse (source);
            }
            finally
            {
                is.close ();
            }
            TagChecker.check (file, parser.getDocument ().getDocumentElement ());
            return (Document)cookXml.xmlDecode (parser.getDocument ());
        }
        catch (SAXParseException ex)
        {
            // The user's input is wrong, not CookCC, so the message is enough.
            // The cause keeps the line and column, for -lang xtx.
            throw new FatalErrorException (getLocation (file, ex) + ex.getMessage (), ex);
        }
        catch (FileNotFoundException ex)
        {
            // Also the user's input; the message names the file.
            throw new FatalErrorException (ex.getMessage ());
        }
        catch (FatalErrorException ex)
        {
            throw ex;
        }
        catch (Exception ex)
        {
            String msg = ex.getMessage ();
            if (msg == null)
            {
                msg = ex.toString ();
            }
            throw new FatalErrorException (msg, ex);
        }
    }

    /**
     * Formats the location of a syntax error as {@code file:line:column: }, leaving
     * out the parts that the XML parser does not know.
     */
    private static String getLocation (File file, SAXParseException ex)
    {
        StringBuilder builder = new StringBuilder (file.getPath ());
        if (ex.getLineNumber () > 0)
        {
            builder.append (':').append (ex.getLineNumber ());
            if (ex.getColumnNumber () > 0)
            {
                builder.append (':').append (ex.getColumnNumber ());
            }
        }
        return builder.append (": ").toString ();
    }
}
