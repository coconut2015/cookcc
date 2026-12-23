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

import java.io.StringWriter;
import java.text.MessageFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.TemplateCoverage;
import org.yuanheng.cookcc.codegen.TemplatedCodeGen;
import org.yuanheng.cookcc.codegen.options.OutputOption;
import org.yuanheng.cookcc.doc.*;
import org.yuanheng.cookcc.interfaces.CodeGen;
import org.yuanheng.cookcc.parser.Parser;
import org.yuanheng.cookcc.util.TokenNames;

/**
 * @author  Heng Yuan
 */
public class YaccCodeGen extends TemplatedCodeGen implements CodeGen
{
    public final static String TEMPLATE_URI = "templates/yacc/yacc.ftl";

    private final static Pattern CAST_FORMAT_PATTERN = Pattern.compile ("^\\(\\(([^)]+)\\)\\{0\\}\\)$");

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

        Parser parser = Parser.getParser (doc, getOptions ());

        StringWriter writer = new StringWriter ();
        Map<String, Object> map = buildModel (doc, parser.getReduceConflict () > 0);
        TemplateCoverage.process (YaccResources.template, map, writer);
        m_outputOption.write (writer.toString ());
    }

    private static Map<String, Object> buildModel (Document doc, boolean ruleOrder)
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
                map.put ("ignoreLine", joinDirective ("%ignore", convertTerms (ignoreList)));
            }
            String[] captureList = ignoreDoc.getCapture ();
            if (captureList != null && captureList.length > 0)
            {
                map.put ("captureLine", joinDirective ("%capture", convertTerms (captureList)));
            }
        }

        String start = parserDoc.getStart ();
        if (start != null && start.length () > 0)
        {
            map.put ("start", renameSymbol (start, renameMap));
        }

        map.put ("grammars", buildGrammars (parserDoc.getGrammars (), renameMap, ruleOrder));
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

    private static String[] convertTerms (String[] terms)
    {
        String[] converted = new String[terms.length];
        for (int i = 0; i < terms.length; ++i)
        {
            converted[i] = renameTerms (terms[i], Collections.<String, String>emptyMap ());
        }
        return converted;
    }

    /**
     * Converts terms to yacc: gives the helper rules their new names, and
     * writes a space as ' ', since yacc does not know '\s'.
     *
     * @param   terms
     *          the terms of a right-hand side, or a single symbol.
     * @param   renameMap
     *          the new names of the helper rules.
     * @return  the terms for yacc.
     */
    private static String renameTerms (String terms, Map<String, String> renameMap)
    {
        if (terms == null || terms.length () == 0)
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
                    if (c == '\\' && i + 1 < len && (terms.charAt (i + 1) == 's' || terms.charAt (i + 1) == 'S'))
                    {
                        // yacc has no escape for a space
                        sb.append (' ');
                        i += 2;
                        continue;
                    }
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
            lines.add (joinDirective (directive, addNames (tokensDoc, tokens)));
        }
        return lines;
    }

    /**
     * Adds the readable names to the tokens, as bison strings.
     */
    private static String[] addNames (TokensDoc tokensDoc, String[] tokens)
    {
        String[] converted = convertTerms (tokens);
        String[] named = new String[tokens.length];
        for (int i = 0; i < tokens.length; ++i)
        {
            String name = tokensDoc.getName (tokens[i]);
            named[i] = name == null ? converted[i] : converted[i] + " " + TokenNames.quote (name);
        }
        return named;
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
                symBuf.append (renameTerms (symbols[i], renameMap));
            }
            Matcher matcher = CAST_FORMAT_PATTERN.matcher (pattern);
            if (matcher.matches ())
            {
                lines.add ("%type <" + matcher.group (1) + "> " + symBuf.toString ());
            }
            else
            {
                lines.add ("/* type format \"" + pattern.replace ("*/", "* /") + "\": " + symBuf.toString () + " */");
            }
        }
        return lines;
    }

    /**
     * Builds the rules for the template.
     *
     * @param   grammars
     *          the grammar rules, with the helper rules at the end.
     * @param   renameMap
     *          the new names of the helper rules.
     * @param   ruleOrder
     *          true to keep the order of the productions, even if a rule is
     *          then written in several parts.  The order decides which rule
     *          is used in a reduce/reduce conflict.
     * @return  the rules.
     */
    private static List<GrammarView> buildGrammars (GrammarDoc[] grammars, Map<String, String> renameMap, boolean ruleOrder)
    {
        // the name of the rule of each production, and the production, by its number
        TreeMap<Integer, String> names = new TreeMap<Integer, String> ();
        Map<Integer, RhsView> views = new HashMap<Integer, RhsView> ();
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
                if (action != null && action.substring (action.lastIndexOf ('\n') + 1).contains ("//"))
                {
                    // the } after the action must not be in the comment
                    action = action + "\n";
                }
                RhsView view = new RhsView (terms, renameTerms (rhs.getPrecedence (), renameMap), action);
                rhsList.add (view);
                names.put (rhs.getCaseValue (), ruleName);
                views.put (rhs.getCaseValue (), view);
            }
            list.add (new GrammarView (ruleName, rhsList));
        }
        if (!ruleOrder)
        {
            return list;
        }

        list.clear ();
        String last = null;
        List<RhsView> rhsList = null;
        for (Map.Entry<Integer, String> entry : names.entrySet ())
        {
            if (!entry.getValue ().equals (last))
            {
                last = entry.getValue ();
                rhsList = new ArrayList<RhsView> ();
                list.add (new GrammarView (last, rhsList));
            }
            rhsList.add (views.get (entry.getKey ()));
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
