/*
 * Copyright (c) 2027, Heng Yuan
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
 * A parameter with the class that CookCC generates, which does not exist yet
 * either.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Own extends Parser
{
    @CookCCToken
    static enum Token
    {
        NAME
    }

    @Lex (pattern = "[a-z]+", token = "NAME")
    String scanName ()
    {
        return yyText ();
    }

    @Lex (pattern = ".|\\n")
    void scanOther ()
    {
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEof ()
    {
    }

    @Rule (lhs = "start", rhs = "NAME")
    void parseStart (Parser parser)
    {
    }
}
