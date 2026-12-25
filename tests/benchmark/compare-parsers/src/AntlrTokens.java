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
package bench;

import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.misc.Pair;

/** Gives the tokens of an array to the parser of ANTLR. */
class AntlrTokens implements TokenSource
{
    // the error recovery of the parser needs it
    private final Pair<TokenSource, CharStream> m_source = new Pair<TokenSource, CharStream> (this, null);
    private final int[] m_types;
    private final String[] m_values;
    private int m_pos;

    AntlrTokens (int[] types, String[] values)
    {
        m_types = types;
        m_values = values;
    }

    @Override
    public Token nextToken ()
    {
        int pos = m_pos++;
        CommonToken token = new CommonToken (m_source, m_types[pos], Token.DEFAULT_CHANNEL, 0, 0);
        token.setText (m_values[pos]);
        return token;
    }

    @Override
    public int getLine ()
    {
        return 0;
    }

    @Override
    public int getCharPositionInLine ()
    {
        return 0;
    }

    @Override
    public CharStream getInputStream ()
    {
        return null;
    }

    @Override
    public String getSourceName ()
    {
        return "tokens";
    }

    @Override
    public void setTokenFactory (TokenFactory<?> factory)
    {
    }

    @Override
    public TokenFactory<?> getTokenFactory ()
    {
        return CommonTokenFactory.DEFAULT;
    }
}
