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
import java.io.ByteArrayInputStream;

import org.yuanheng.cookcc.*;

/**
 * A grammar with type parameters.  The generated class calls the methods of the
 * raw type, so an array with several bounds works.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Raw<T extends Number & Comparable<T>> extends Parser
{
    @Lex (pattern = "a")
    int scan ()
    {
        return 'a';
    }

    @Lex (pattern = ".|\\n")
    void scanOther ()
    {
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEof ()
    {
    }

    @Rule (lhs = "start", rhs = "values", args = "1 1")
    <U extends Number & Comparable<U>> void parseStart (T[] first, U[] second)
    {
        System.out.println (first.length + " " + second[1]);
    }

    @Rule (lhs = "values", rhs = "'a'")
    Integer[] parseValues ()
    {
        return new Integer[] { 1, 2 };
    }

    public static void main (String[] args) throws Exception
    {
        Raw<Integer> parser = new Raw<Integer> ();
        parser.setInput (new ByteArrayInputStream ("a".getBytes ("US-ASCII")));
        parser.yyParse ();
    }
}
