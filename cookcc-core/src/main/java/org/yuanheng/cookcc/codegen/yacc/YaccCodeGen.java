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
package org.yuanheng.cookcc.codegen.yacc;

import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import freemarker.template.Template;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.TemplateCoverage;
import org.yuanheng.cookcc.codegen.TemplatedCodeGen;
import org.yuanheng.cookcc.codegen.options.OutputOption;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.GrammarDoc;
import org.yuanheng.cookcc.doc.IgnoreDoc;
import org.yuanheng.cookcc.doc.ParserDoc;
import org.yuanheng.cookcc.doc.RhsDoc;
import org.yuanheng.cookcc.doc.TokensDoc;
import org.yuanheng.cookcc.doc.TypeDoc;
import org.yuanheng.cookcc.interfaces.CodeGen;
import org.yuanheng.cookcc.parser.Parser;

/**
 * @author  Heng Yuan
 */
public class YaccCodeGen extends TemplatedCodeGen implements CodeGen
{
    public final static String TEMPLATE_URI = "templates/yacc/yacc.ftl";

    private final static Pattern CAST_FORMAT_PATTERN = Pattern.compile ("^\\(\\(([^)]+)\\)\\{0\\}\\)$");

    private static class Resources
    {
        private static Template template;

        static
        {
            template = getTemplate (TEMPLATE_URI);
        }
    }

    /**
     * Template view model for one grammar rule.
     *
     * @author  Heng Yuan
     */
    public static class GrammarView
    {
        private final String m_rule;
        private final List<RhsView> m_rhs;

        public GrammarView (String rule, List<RhsView> rhs)
        {
            m_rule = rule;
            m_rhs = rhs;
        }

        public String getRule ()
        {
            return m_rule;
        }

        public List<RhsView> getRhs ()
        {
            return m_rhs;
        }
    }

    /**
     * Template view model for one right-hand side of a grammar rule.
     *
     * @author  Heng Yuan
     */
    public static class RhsView
    {
        private final String m_terms;
        private final String m_precedence;
        private final String m_action;

        public RhsView (String terms, String precedence, String action)
        {
            m_terms = terms;
            m_precedence = precedence;
            m_action = action;
        }

        public String getTerms ()
        {
            return m_terms;
        }

        public String getPrecedence ()
        {
            return m_precedence;
        }

        public String getAction ()
        {
            return m_action;
        }
    }

    private final OutputOption m_outputOption = new OutputOption ();

    private final OptionMap m_options = new OptionMap ();

    {
        m_options.registerOptionHandler (m_outputOption);
    }

    @Override
    public void generateOutput (Document doc) throws Exception
    {
        if (doc.getParser () == null)
        {
            return;
        }

        Parser.getParser (doc, getOptions ());

        Writer writer;
        boolean bufferFirst;
        if (m_outputOption.getOutput () == null)
        {
            writer = new OutputStreamWriter (System.out);
            bufferFirst = false;
        }
        else
        {
            bufferFirst = true;
            writer = new StringWriter ();
        }
        Map<String, Object> map = buildModel (doc);
        TemplateCoverage.process (Resources.template, map, writer);
        writer.close ();
        if (bufferFirst)
        {
            Writer fw = new OutputStreamWriter (new FileOutputStream (m_outputOption.getOutput ()), "UTF-8");
            try
            {
                fw.write (writer.toString ());
            }
            finally
            {
                fw.close ();
            }
        }
    }

    private static Map<String, Object> buildModel (Document doc)
    {
        ParserDoc parserDoc = doc.getParser ();
        Map<String, String> renameMap = buildRenameMap (doc, parserDoc);

        Map<String, Object> map = new HashMap<String, Object> ();
        map.put ("code", doc.getCode ());
        map.put ("tokenLines", buildTokenLines (doc.getTokens ()));
        map.put ("typeLines", buildTypeLines (parserDoc.getTypes (), renameMap));

        IgnoreDoc ignoreDoc = parserDoc.getIgnore ();
        if (ignoreDoc != null)
        {
            String[] ignoreList = ignoreDoc.getList ();
            if (ignoreList != null && ignoreList.length > 0)
            {
                map.put ("ignoreLine", joinDirective ("%ignore", ignoreList));
            }
            String[] captureList = ignoreDoc.getCapture ();
            if (captureList != null && captureList.length > 0)
            {
                map.put ("captureLine", joinDirective ("%capture", captureList));
            }
        }

        String start = parserDoc.getStart ();
        if (start != null && start.length () > 0)
        {
            map.put ("start", renameSymbol (start, renameMap));
        }

        map.put ("grammars", buildGrammars (parserDoc.getGrammars (), renameMap));
        return map;
    }

    private static Map<String, String> buildRenameMap (Document doc, ParserDoc parserDoc)
    {
        Set<String> usedNames = new HashSet<String> ();
        GrammarDoc[] grammars = parserDoc.getGrammars ();
        for (GrammarDoc grammar : grammars)
        {
            usedNames.add (grammar.getRule ());
        }
        TokensDoc[] tokensDocs = doc.getTokens ();
        if (tokensDocs != null)
        {
            for (TokensDoc tokensDoc : tokensDocs)
            {
                String[] tokens = tokensDoc.getTokens ();
                if (tokens != null)
                {
                    for (String token : tokens)
                    {
                        usedNames.add (token);
                    }
                }
            }
        }

        Map<String, String> renameMap = new HashMap<String, String> ();
        for (GrammarDoc grammar : grammars)
        {
            String rule = grammar.getRule ();
            if (grammar.getType () != 'n' && rule.startsWith ("@"))
            {
                String candidate = "cc_ebnf_" + rule.substring (1);
                while (usedNames.contains (candidate))
                {
                    candidate = candidate + "_";
                }
                usedNames.add (candidate);
                renameMap.put (rule, candidate);
            }
        }
        return renameMap;
    }

    private static String renameSymbol (String symbol, Map<String, String> renameMap)
    {
        String mapped = renameMap.get (symbol);
        return mapped != null ? mapped : symbol;
    }

    private static String renameTerms (String terms, Map<String, String> renameMap)
    {
        if (terms == null || terms.length () == 0 || renameMap.isEmpty ())
        {
            return terms;
        }
        StringBuilder sb = new StringBuilder (terms.length ());
        int len = terms.length ();
        int i = 0;
        while (i < len)
        {
            char ch = terms.charAt (i);
            if (ch == '\'')
            {
                // preserve character literals such as '@' or '\''
                sb.append (ch);
                ++i;
                while (i < len)
                {
                    char c = terms.charAt (i);
                    sb.append (c);
                    ++i;
                    if (c == '\\' && i < len)
                    {
                        sb.append (terms.charAt (i));
                        ++i;
                    }
                    else if (c == '\'')
                    {
                        break;
                    }
                }
            }
            else if (ch == '@')
            {
                int start = i;
                ++i;
                while (i < len && !Character.isWhitespace (terms.charAt (i)) && terms.charAt (i) != '\'')
                {
                    ++i;
                }
                String token = terms.substring (start, i);
                sb.append (renameSymbol (token, renameMap));
            }
            else
            {
                sb.append (ch);
                ++i;
            }
        }
        return sb.toString ();
    }

    private static List<String> buildTokenLines (TokensDoc[] tokensDocs)
    {
        List<String> lines = new ArrayList<String> ();
        if (tokensDocs == null)
        {
            return lines;
        }
        for (int i = 0; i < tokensDocs.length; ++i)
        {
            TokensDoc tokensDoc = tokensDocs[i];
            String[] tokens = tokensDoc.getTokens ();
            if (tokens == null || tokens.length == 0)
            {
                continue;
            }
            String type = tokensDoc.getType ();
            String directive;
            if (type != null && type.length () > 0)
            {
                directive = "%" + type;
            }
            else if (i == 0)
            {
                directive = "%token";
            }
            else
            {
                directive = "%nonassoc";
            }
            lines.add (joinDirective (directive, tokens));
        }
        return lines;
    }

    private static String joinDirective (String directive, String[] tokens)
    {
        StringBuilder sb = new StringBuilder (directive);
        for (String token : tokens)
        {
            sb.append (' ').append (token);
        }
        return sb.toString ();
    }

    private static List<String> buildTypeLines (TypeDoc[] typeDocs, Map<String, String> renameMap)
    {
        List<String> lines = new ArrayList<String> ();
        if (typeDocs == null)
        {
            return lines;
        }
        for (TypeDoc typeDoc : typeDocs)
        {
            MessageFormat format = typeDoc.getFormat ();
            String[] symbols = typeDoc.getSymbols ();
            if (format == null || symbols == null || symbols.length == 0)
            {
                continue;
            }
            String pattern = format.toPattern ();
            StringBuilder symBuf = new StringBuilder ();
            for (int i = 0; i < symbols.length; ++i)
            {
                if (i > 0)
                {
                    symBuf.append (' ');
                }
                symBuf.append (renameSymbol (symbols[i], renameMap));
            }
            Matcher matcher = CAST_FORMAT_PATTERN.matcher (pattern);
            if (matcher.matches ())
            {
                lines.add ("%type <" + matcher.group (1) + "> " + symBuf.toString ());
            }
            else
            {
                lines.add ("/* type format \"" + pattern + "\": " + symBuf.toString () + " */");
            }
        }
        return lines;
    }

    private static List<GrammarView> buildGrammars (GrammarDoc[] grammars, Map<String, String> renameMap)
    {
        List<GrammarView> list = new ArrayList<GrammarView> (grammars.length);
        for (GrammarDoc grammar : grammars)
        {
            String ruleName = renameSymbol (grammar.getRule (), renameMap);
            RhsDoc[] rhsDocs = grammar.getRhs ();
            List<RhsView> rhsList = new ArrayList<RhsView> (rhsDocs.length);
            for (int i = 0; i < rhsDocs.length; ++i)
            {
                RhsDoc rhs = rhsDocs[i];
                String rawTerms = rhs.getTranslatedTerms () != null ? rhs.getTranslatedTerms () : rhs.getTerms ();
                String terms = renameTerms (rawTerms, renameMap);
                String action = grammar.getType () == 'n' ? rhs.getAction () : buildInternalAction (grammar, rhs, i);
                rhsList.add (new RhsView (terms, rhs.getPrecedence (), action));
            }
            list.add (new GrammarView (ruleName, rhsList));
        }
        return list;
    }

    private static String buildAstNodeAction (GrammarDoc grammar, RhsDoc rhs)
    {
        StringBuilder sb = new StringBuilder ();
        sb.append ("org.yuanheng.cookcc.ASTNode ast = new org.yuanheng.cookcc.ASTNode (")
            .append (grammar.getSymbol ())
            .append (", \"")
            .append (grammar.getRule ())
            .append ("\", ")
            .append (rhs.getCaseValue ())
            .append (");");
        int n = rhs.getTermCount ();
        for (int i = 1; i <= n; ++i)
        {
            sb.append (" ast.add ($").append (i).append (");");
        }
        sb.append (" $$ = ast;");
        return sb.toString ();
    }

    private static String buildAstListAppendAction (RhsDoc rhs)
    {
        StringBuilder sb = new StringBuilder ();
        sb.append ("org.yuanheng.cookcc.ASTListNode ast = (org.yuanheng.cookcc.ASTListNode)$1;");
        int n = rhs.getTermCount ();
        for (int i = 2; i <= n; ++i)
        {
            sb.append (" ast.add ($").append (i).append (");");
        }
        sb.append (" $$ = ast;");
        return sb.toString ();
    }

    private static String buildInternalAction (GrammarDoc grammar, RhsDoc rhs, int rhsIndex)
    {
        char type = grammar.getType ();
        int n = rhs.getTermCount ();
        switch (type)
        {
            case 'g':
                return buildAstNodeAction (grammar, rhs);
            case '?':
                if (rhsIndex == 0)
                {
                    return "$$ = null;";
                }
                if (n == 1)
                {
                    return "$$ = $1;";
                }
                return buildAstNodeAction (grammar, rhs);
            case '*':
                if (rhsIndex == 0)
                {
                    return "$$ = new org.yuanheng.cookcc.ASTListNode ("
                        + grammar.getSymbol () + ", \"" + grammar.getRule () + "\", "
                        + rhs.getCaseValue () + ");";
                }
                return buildAstListAppendAction (rhs);
            case '+':
                if (rhsIndex == 0)
                {
                    StringBuilder sb = new StringBuilder ();
                    sb.append ("org.yuanheng.cookcc.ASTListNode ast = new org.yuanheng.cookcc.ASTListNode (")
                        .append (grammar.getSymbol ())
                        .append (", \"")
                        .append (grammar.getRule ())
                        .append ("\", ")
                        .append (rhs.getCaseValue ())
                        .append (");");
                    for (int i = 1; i <= n; ++i)
                    {
                        sb.append (" ast.add ($").append (i).append (");");
                    }
                    sb.append (" $$ = ast;");
                    return sb.toString ();
                }
                return buildAstListAppendAction (rhs);
            case '|':
                if (n == 1)
                {
                    return "$$ = $1;";
                }
                return buildAstNodeAction (grammar, rhs);
            default:
                return rhs.getAction ();
        }
    }

    @Override
    public OptionMap getOptions ()
    {
        return m_options;
    }
}
