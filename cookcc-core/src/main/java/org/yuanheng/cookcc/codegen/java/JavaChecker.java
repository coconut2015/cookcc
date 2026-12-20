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
package org.yuanheng.cookcc.codegen.java;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.lang.model.SourceVersion;

import org.yuanheng.cookcc.doc.*;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.parser.Production;

/**
 * Checks the parts of a grammar that only matter for Java code, which the
 * generated class would not compile with.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class JavaChecker
{
    /** the values that {@link freemarker.core.ActionCodeBI} replaces; only a number is a group */
    private final static Pattern s_valuePattern = Pattern.compile ("[$]0*([0-9]+)|[$][$]");

    private final Document m_doc;

    /**
     * Creates a checker.
     *
     * @param   doc
     *          the grammar, after its lexer and parser were built.
     */
    JavaChecker (Document doc)
    {
        m_doc = doc;
    }

    /**
     * Checks the grammar.
     *
     * @throws  ParserException
     *          for the first error.
     */
    void check ()
    {
        checkNames ();
        if (m_doc.getParser () != null)
        {
            for (GrammarDoc grammar : m_doc.getParser ().getGrammars ())
            {
                for (RhsDoc rhs : grammar.getRhs ())
                {
                    checkValues (grammar, rhs);
                }
            }
        }
    }

    /**
     * Checks the tokens and lexer states, which become constants of the
     * generated class.
     */
    private void checkNames ()
    {
        Set<String> tokens = new HashSet<String> ();
        for (TokensDoc tokensDoc : m_doc.getTokens ())
        {
            if (tokensDoc.getTokens () == null)
            {
                continue;
            }
            for (String token : tokensDoc.getTokens ())
            {
                // a character has no constant
                if (token.startsWith ("'"))
                {
                    continue;
                }
                if (SourceVersion.isKeyword (token))
                {
                    throw new ParserException (tokensDoc.getLineNumber (), "The token " + token + " is a Java keyword");
                }
                tokens.add (token);
            }
        }
        if (m_doc.getLexer () == null)
        {
            return;
        }
        for (LexerStateDoc state : m_doc.getLexer ().getLexerStates ())
        {
            String name = state.getName ();
            if (!SourceVersion.isIdentifier (name) || SourceVersion.isKeyword (name))
            {
                throw new ParserException (0, "The lexer state " + name + " is not a valid Java name");
            }
            if (tokens.contains (name))
            {
                throw new ParserException (0, name + " is both a token and a lexer state");
            }
        }
    }

    /**
     * Checks that each value in an action, such as $2, is that of a symbol in
     * the rule.
     */
    private static void checkValues (GrammarDoc grammar, RhsDoc rhs)
    {
        Production production = (Production)rhs.getProperty ("Production");
        if (rhs.getAction () == null || production == null)
        {
            return;
        }
        int count = production.getProduction ().length;
        Matcher matcher = s_valuePattern.matcher (rhs.getAction ());
        while (matcher.find ())
        {
            String number = matcher.group (1);
            if (number == null)
            {
                continue;
            }
            // more digits than an int can have are too many too
            int value = number.length () > 9 ? Integer.MAX_VALUE : Integer.parseInt (number);
            if (value < 1 || value > count)
            {
                String symbols = count == 0 ? "no symbols" : count == 1 ? "only $1" : "only $1 to $" + count;
                throw new ParserException (rhs.getLineNumber (), "$" + number + " is used in the action of a rule of " +
                                           grammar.getRule () + " that has " + symbols);
            }
        }
    }
}
