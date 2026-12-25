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

/**
 * What all of the parsers have in common.  The methods throw an exception if
 * there is a syntax error.  Each JVM that measures loads only one subclass, so
 * that the JIT compiler can inline its methods.
 */
public abstract class BenchParser
{
    /** The numbers that the tool gives to the tokens, by the numbers in Tokens. */
    public abstract int[] numbers ();

    /**
     * Only checks the syntax.
     *
     * @param   types
     *          the tokens in the numbers of the tool, with the end of the input.
     * @param   values
     *          the text of the names, numbers and strings, and null for others.
     */
    public abstract void none (int[] types, String[] values) throws Exception;

    /** Also builds the tree. */
    public abstract void tree (int[] types, String[] values) throws Exception;

    /** Builds the tree from a text, with the lexer that goes with the tool. */
    public abstract void text (String text) throws Exception;

    static void check (boolean valid)
    {
        if (!valid)
        {
            throw new IllegalArgumentException ("syntax error");
        }
    }
}
