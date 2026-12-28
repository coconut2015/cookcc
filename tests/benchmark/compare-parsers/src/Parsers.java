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

public class Parsers
{
    public final static String[] NAMES =
    {
        "cookcc-ecs", "cookcc-compressed", "cookcc-annotations-ecs", "cookcc-annotations-compressed", "cup", "bison",
        "byacc", "antlr", "javacc", "handwritten"
    };

    public static BenchParser create (String name)
    {
        switch (name)
        {
            case "cookcc-ecs":
                return new CookCCEcs ();
            case "cookcc-compressed":
                return new CookCCCompressed ();
            case "cookcc-annotations-ecs":
                return new CookCCAnnotationsEcs ();
            case "cookcc-annotations-compressed":
                return new CookCCAnnotationsCompressed ();
            case "cup":
                return new Cup ();
            case "bison":
                return new Bison ();
            case "byacc":
                return new Byacc ();
            case "antlr":
                return new Antlr ();
            case "javacc":
                return new JavaCC ();
            case "handwritten":
                return new Handwritten ();
            default:
                throw new IllegalArgumentException (name);
        }
    }

    public static void main (String[] args)
    {
        System.out.println (String.join (",", NAMES));
    }
}
