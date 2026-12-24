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
 * A parser, whose rules can have the name of a token.
 *
 * @author  Heng Yuan
 */
@CookCCOption (tokenClass = "Token")
public class Letters extends Lexer
{
    @Lex (pattern = ".|\\n")
    int scanChar ()
    {
        return yyText ().charAt (0);
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEOF ()
    {
    }

    @Rule (lhs = "letter", rhs = "'a'")
    void parseLetter ()
    {
    }
}
