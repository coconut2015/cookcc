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

import org.yuanheng.cookcc.*;

/**
 * A lexer that uses the name of a token.
 *
 * @author  Heng Yuan
 */
@CookCCOption (tokenClass = "Token")
public class Names extends Lexer
{
    @Lex (pattern = "[a-z]+", token = "WORD")
    void scanWord ()
    {
    }

    @Lex (pattern = ".|\\n")
    void scanIgnore ()
    {
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEOF ()
    {
    }
}
