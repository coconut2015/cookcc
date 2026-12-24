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

import java.util.ArrayList;

/** A list of nodes, such as the columns of a select. */
public class NodeList extends Node
{
    private final static Node[] NONE = new Node[0];

    public final ArrayList<Node> nodes = new ArrayList<Node> (4);

    public NodeList ()
    {
        super (0, null, NONE);
    }

    @Override
    void print (StringBuilder builder)
    {
        builder.append ('[');
        for (Node node : nodes)
        {
            node.print (builder);
        }
        builder.append (']');
    }
}
