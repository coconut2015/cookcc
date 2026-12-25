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
 * Prints the time in microseconds from the start of main () to the tree of the
 * first short statement: loading the classes and tables, and the first tokens.
 */
public class Startup
{
    public static void main (String[] args) throws Exception
    {
        long start = System.nanoTime ();
        Parsers.create (args[0]).text (Inputs.SMALL);
        long time = System.nanoTime () - start;
        System.out.println (Tree.s_last == null ? "no tree" : String.valueOf (time / 1000));
    }
}
