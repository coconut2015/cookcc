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

/** A node of the tree that all of the parsers build. */
public class Node
{
    public final int kind;
    public final String text;
    public final Node[] children;

    public Node (int kind, String text, Node[] children)
    {
        this.kind = kind;
        this.text = text;
        this.children = children;
    }

    void print (StringBuilder builder)
    {
        builder.append ('(').append (kind);
        if (text != null)
        {
            builder.append (' ').append (text);
        }
        for (Node child : children)
        {
            builder.append (' ');
            if (child == null)
            {
                builder.append ('-');
            }
            else
            {
                child.print (builder);
            }
        }
        builder.append (')');
    }

    @Override
    public String toString ()
    {
        StringBuilder builder = new StringBuilder ();
        print (builder);
        return builder.toString ();
    }
}
