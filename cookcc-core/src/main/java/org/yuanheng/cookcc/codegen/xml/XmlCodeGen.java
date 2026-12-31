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
package org.yuanheng.cookcc.codegen.xml;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Locale;
import java.util.Map;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.options.OutputOption;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.TokensDoc;
import org.yuanheng.cookcc.interfaces.CodeGen;
import org.yuanheng.cookcc.util.TokenNames;

/**
 * @author  Heng Yuan
 */
public class XmlCodeGen implements CodeGen
{
    private final OutputOption m_outputOption = new OutputOption ();

    private final OptionMap m_options = new OptionMap ();

    {
        m_options.registerOptionHandler (m_outputOption);
    }

    private void printTokens (Document doc, PrintWriter p)
    {
        for (TokensDoc tokens : doc.getTokens ())
        {
            String[] ts = tokens.getTokens ();
            if (ts == null)
                continue;
            p.print ("\t<tokens" + (tokens.getType () == null ? "" : " type=\"" + Utils.attr (Utils.spaces (tokens.getType ())) + "\"") + Utils.id (tokens.getCallerId ()) + "><![CDATA[");
            for (int i = 0; i < ts.length; ++i)
            {
                if ((i % 5) > 0)
                    p.print (" ");
                else
                {
                    p.println ();
                    p.print ("\t\t");
                }
                p.print (Utils.symbols (ts[i]));
                String name = tokens.getName (ts[i]);
                if (name != null)
                {
                    // the list is in a CDATA section, which a name must not end
                    p.print (" " + TokenNames.quote (name).replace ("]]>", "]]]]><![CDATA[>"));
                }
            }
            p.println ();
            p.println ("\t]]></tokens>");
        }
    }

    private void printDocument (Document doc, PrintWriter p)
    {
        p.println ("<?xml version = \"1.0\" encoding=\"UTF-8\"?>");
        p.println ("<!DOCTYPE cookcc PUBLIC \"-//CookCC//1.0\" \"https://raw.githubusercontent.com/coconut2015/cookcc/master/cookcc-core/src/main/resources/cookcc.dtd\">");
        p.println ("<cookcc" + (doc.getMain () == null ? "" : " main=\"" + doc.getMain () + "\"") +
            Utils.flag ("unicode", doc.isUnicode ()) + Utils.flag ("utf8", doc.isUtf8 ()) + ">");

        Map<String, String> codeMap = doc.getCode ();

        for (String key : codeMap.keySet ())
        {
            String code = codeMap.get (key);
            if (code != null && code.length () > 0)
                p.println ("\t<code name=\"" + Utils.attr (key) + "\">" + Utils.translate (code) + "</code>");
        }

        printTokens (doc, p);
        new XmlLexerOutput ().printLexer (doc.getLexer (), p);
        new XmlParserOutput ().printParserDoc (doc.getParser (), p);
        p.println ("</cookcc>");
    }

    public void generateOutput (Document doc) throws Exception
    {
        StringWriter writer = new StringWriter ();
        PrintWriter p = new PrintWriter (writer);
        printDocument (doc, p);
        p.flush ();
        String text = writer.toString ();
        int invalid = Utils.findInvalid (text);
        if (invalid >= 0)
        {
            String line = text.substring (text.lastIndexOf ('\n', invalid) + 1, invalid).trim ();
            throw new IllegalArgumentException (String.format (Locale.ROOT, "XML cannot have the character U+%04X, which is after: %s", (int)text.charAt (invalid), line));
        }
        m_outputOption.write (text);
    }

    public OptionMap getOptions ()
    {
        return m_options;
    }
}
