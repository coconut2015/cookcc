/*
 * Copyright (c) 2015-2026, Heng Yuan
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
package org.yuanheng.cookcc.util;

import java.util.ArrayList;
import java.util.Map;
import java.util.regex.Pattern;

import org.yuanheng.cookcc.doc.TokensDoc;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.lexer.CCL;
import org.yuanheng.cookcc.parser.Token;

/**
 * @author  Heng Yuan
 */
public class TerminalUtils
{
    private static Pattern s_tokenNamePattern = Pattern.compile ("[a-zA-Z_][a-zA-Z_0-9]*");

    public final static int INIT_MAX_TERMINALS = 255;

    /** the parser uses the values up to this one for tokens of its own, such as error */
    private final static int MAX_RESERVED = 4;

    /**
     * Checks that a character can be a token.
     *
     * @param   lineNumber
     *          the line number of the token.
     * @param   name
     *          the token as it is written in the grammar.
     * @param   ch
     *          the character.
     * @throws  ParserException
     *          if the character cannot be a token.
     */
    public static void checkCharacter (long lineNumber, String name, char ch)
    {
        // 0 is the end of the input, and values above 255 are the named tokens
        if (ch == 0 || ch > INIT_MAX_TERMINALS)
        {
            throw new ParserException (lineNumber, "terminal " + name + " is out of range");
        }
        // the parser would treat them as an error, an unknown token or an ignored one
        if (ch <= MAX_RESERVED)
        {
            throw new ParserException (lineNumber, "terminal " + name + " has a value that the parser uses itself");
        }
    }

    public static String checkTerminalName (long lineNumber, String name, int[] value, boolean noInternal, Map<Integer, String> symbolMap)
    {
        try
        {
            if (name.length () > 2 && name.startsWith ("'") && name.endsWith ("'"))
            {
                // without the quotes, since a short escape such as \x1 would read the closing one
                String str = name.substring (1, name.length () - 1);
                int[] pos = new int[1];
                char ch = CCL.esc (str, pos);
                if (str.length () == pos[0])
                {
                    checkCharacter (lineNumber, name, ch);
                    value[0] = ch;

                    if (symbolMap.get ((int)ch) == null)
                        symbolMap.put ((int)ch, name);
                    return String.valueOf ((int)ch);
                }
            }
            else if (s_tokenNamePattern.matcher (name).matches ())
            {
                if (noInternal && "error".equals (name))
                    throw new ParserException (0, "error token is built-in");
                return name;
            }
        }
        catch (ParserException ex)
        {
            throw ex;
        }
        catch (Exception ex)
        {
        }
        throw new ParserException (lineNumber, "Invalid token name: " + name);
    }

    public static int parseTerminals (  Map<String, Token>      terminals,
                                        Map<Integer, Token>     terminalMap,
                                        Map<Integer, String>    symbolMap,
                                        ArrayList<Token>        tokens,
                                        TokensDoc[]             tokensDocs)
    {
        int maxTerminalValue = INIT_MAX_TERMINALS;

        if (tokensDocs == null)
            return maxTerminalValue;

        int precedenceLevel = 0;
        int[] checkValue = new int[1];

        for (TokensDoc tokensDoc : tokensDocs)
        {
            // Level 0 means no precedence.  The first group has none unless it
            // is left or right associative: an untyped or nonassoc first group
            // holds plain tokens, like yacc's %token (a Java token enum starts
            // with a nonassoc @TokenGroup by default).  Every other group gets
            // a precedence, higher for each later group.
            ++precedenceLevel;
            int level = precedenceLevel;
            if (precedenceLevel == 1 && !"left".equals (tokensDoc.getType ()) && !"right".equals (tokensDoc.getType ()))
            {
                level = 0;
            }
            String[] names = tokensDoc.getTokens ();
            if (names == null)
                continue;
            for (String name : names)
            {
                if (terminals.containsKey (name))
                    throw new ParserException (tokensDoc.getLineNumber (), "Duplicate token " + name + " specified");

                checkValue[0] = 0;
                String readableName = tokensDoc.getName (name);
                name = checkTerminalName (tokensDoc.getLineNumber (), name, checkValue, true, symbolMap);
                int v = checkValue[0];
                // the same character can be written in several ways
                if (v != 0 && terminalMap.containsKey (v))
                {
                    throw new ParserException (tokensDoc.getLineNumber (), "Duplicate token " + symbolMap.get (v) + " specified");
                }
                if (v == 0)
                    v = ++maxTerminalValue;
                Token token = new Token (name, level, v, tokensDoc.getType (), readableName);
                terminals.put (name, token);
                terminalMap.put (v, token);

                if (symbolMap.get (v) == null)
                    symbolMap.put (v, name);
                if (checkValue[0] == 0)
                    tokens.add (token);
            }
        }
        return maxTerminalValue;
    }
}
