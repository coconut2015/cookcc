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

import java.util.*;

import org.w3c.dom.Element;

import org.yuanheng.cookcc.dfa.LexerDFAInfo;
import org.yuanheng.cookcc.dfa.ParserDFAInfo;
import org.yuanheng.cookcc.doc.*;

/**
 * Sends the tables of a code generator through XTX: it writes them as XTX,
 * reads that back, and gives the code generator what it read instead of the
 * tables.  The generated code must not change.  Tests turn it on with the
 * <code>cookcc.viaxtx</code> system property, so that every test also checks
 * that XTX holds everything a code generator needs.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class XtxRoundTrip
{
    /** The system property that turns the round trip on. */
    public final static String PROP_VIAXTX = "cookcc.viaxtx";

    private XtxRoundTrip ()
    {
    }

    /**
     * Checks if the round trip is on.
     *
     * @return  true if the code generators read their tables through XTX.
     */
    public static boolean isOn ()
    {
        return "true".equals (System.getProperty (PROP_VIAXTX));
    }

    /**
     * Replaces the lexer and the parser in the data of a code generator with
     * what XTX holds of them.
     *
     * @param   map
     *          the data of the code generator.
     * @param   doc
     *          the grammar.
     * @throws  Exception
     *          if the XTX cannot be read.
     */
    public static void apply (Map<String, Object> map, Document doc) throws Exception
    {
        LexerDFAInfo lexer = (LexerDFAInfo)map.get ("lexer");
        ParserDFAInfo parser = (ParserDFAInfo)map.get ("parser");
        boolean unicode = ((Boolean)map.get ("unicode")).booleanValue ();

        // Give every pattern and production a unique id, the way a code
        // generator for another language finds its code again.
        Map<String, PatternDoc> patterns = new HashMap<String, PatternDoc> ();
        Map<String, RhsDoc> productions = new HashMap<String, RhsDoc> ();
        Map<TreeDoc, String> saved = new HashMap<TreeDoc, String> ();
        if (lexer != null)
        {
            for (RuleDoc rule : lexer.getCases ())
            {
                if (!rule.getInternal ())
                {
                    for (PatternDoc pattern : rule.getPatterns ())
                    {
                        String id = "p" + patterns.size ();
                        saved.put (pattern, pattern.getCallerId ());
                        pattern.setCallerId (id);
                        patterns.put (id, pattern);
                    }
                }
            }
        }
        if (parser != null)
        {
            for (GrammarDoc grammar : parser.getCases ())
            {
                if (grammar.getType () == 'n')
                {
                    for (RhsDoc rhs : grammar.getRhs ())
                    {
                        String id = "r" + productions.size ();
                        saved.put (rhs, rhs.getCallerId ());
                        rhs.setCallerId (id);
                        productions.put (id, rhs);
                    }
                }
            }
        }

        String xtx;
        try
        {
            xtx = XtxWriter.write (doc, lexer, parser, unicode, new ArrayList<XtxMessage> (), false, "roundtrip");
        }
        finally
        {
            for (Map.Entry<TreeDoc, String> entry : saved.entrySet ())
            {
                entry.getKey ().setCallerId (entry.getValue ());
            }
        }

        Element root = XtxReader.parse (xtx);
        if (lexer != null)
        {
            map.put ("lexer", new XtxLexerInfo (root, doc, patterns, unicode));
        }
        if (parser != null)
        {
            map.put ("parser", new XtxParserInfo (root, doc, productions));
        }
    }
}
