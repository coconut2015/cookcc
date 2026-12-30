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

import org.yuanheng.cookcc.doc.*;

/**
 * @author  Heng Yuan
 */
class XmlParserOutput
{
    private void printRhs (RhsDoc rhs, PrintWriter p)
    {
        p.println ("\t\t\t<rhs" + Utils.id (rhs.getCallerId ()) + Utils.attribute ("precedence", Utils.symbols (rhs.getPrecedence ())) + ">" + Utils.translate (Utils.symbols (rhs.getTerms ())) + "</rhs>");
        String action = rhs.getAction ();
        if (action != null && action.length () > 0)
            p.println ("\t\t\t<action>" + Utils.translate (rhs.getAction ()) + "</action>");
    }

    /**
     * Prints the productions in the order of the input, which decides
     * reduce/reduce conflicts.  A rule that is continued after other rules
     * has several grammar elements.
     */
    private void printGrammars (ParserDoc doc, PrintWriter p)
    {
        GrammarDoc last = null;
        for (RhsDoc rhs : doc.getRhsList ())
        {
            GrammarDoc grammar = rhs.getGrammar ();
            if (grammar != last)
            {
                if (last != null)
                {
                    p.println ("\t\t</grammar>");
                }
                p.println ("\t\t<grammar rule=\"" + Utils.attr (grammar.getRule ()) + "\">");
                last = grammar;
            }
            printRhs (rhs, p);
        }
        if (last != null)
        {
            p.println ("\t\t</grammar>");
        }
        for (GrammarDoc grammar : doc.getGrammars ())
        {
            if (grammar.getRhs ().length == 0)
            {
                p.println ("\t\t<grammar rule=\"" + Utils.attr (grammar.getRule ()) + "\">");
                p.println ("\t\t</grammar>");
            }
        }
    }

    private void printType (TypeDoc type, PrintWriter p)
    {
        p.print ("\t\t<type format=\"" + Utils.attr (Utils.spaces (type.getFormat ().toPattern ())) + "\"" + Utils.id (type.getCallerId ()) + "><![CDATA[");
        for (String t : type.getSymbols ())
            p.print (" " + Utils.symbols (t));
        p.println (" ]]></type>");
    }

    public void printParserDoc (ParserDoc doc, PrintWriter p)
    {
        if (doc == null)
            return;
        p.println ("\t<parser" +
            (doc.getStart () == null ? "" : (" start=\"" + Utils.attr (doc.getStart ()) + "\"")) +
            Utils.attribute ("table", doc.getProperty (ParserDoc.PROP_TABLE_TYPE)) +
            Utils.flag ("defaultreduce", doc.getDefaultReduce ()) +
            (doc.getParseError () == true ? "" : " parseerror=\"false\"") +
            (doc.getRecovery () == true ? "" : " recovery=\"false\"") +
            ">");

        IgnoreDoc ignore = doc.getIgnore ();
        if (ignore != null)
        {
            p.println ("\t\t<ignore" + Utils.attribute ("list", Utils.symbols (String.join (" ", ignore.getList ()))) +
                (ignore.getCapture () == null ? "" : Utils.attribute ("capture", Utils.symbols (String.join (" ", ignore.getCapture ())))) + "/>");
        }

        for (TypeDoc type : doc.getTypes ())
            printType (type, p);

        printGrammars (doc, p);

        p.println ("\t</parser>");
    }
}
