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

/** Gives the tokens of a text to the handwritten parser that builds the tree. */
class HandText extends handtree.Sql
{
    private final HandLexer m_lexer;

    HandText (String text)
    {
        m_lexer = new HandLexer (text);
    }

    @Override
    protected void next ()
    {
        m_type = m_lexer.next ();
        m_value = m_lexer.value (m_type);
    }
}
