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

import java.util.List;

/** The functions that all of the parsers call to build a tree. */
public class Tree
{
    public final static int QUERY = 1;
    public final static int UNION = 2;
    public final static int ALL = 3;
    public final static int SELECT = 4;
    public final static int DISTINCT = 5;
    public final static int STAR = 6;
    public final static int ITEM = 7;
    public final static int ID = 8;
    public final static int JOIN = 9;
    public final static int INNER = 10;
    public final static int LEFT = 11;
    public final static int RIGHT = 12;
    public final static int TABLE = 13;
    public final static int SUBQUERY = 14;
    public final static int ASC = 15;
    public final static int DESC = 16;
    public final static int LIMIT = 17;
    public final static int INSERT = 18;
    public final static int UPDATE = 19;
    public final static int ASSIGN = 20;
    public final static int DELETE = 21;
    public final static int CREATE = 22;
    public final static int COLUMN = 23;
    public final static int TYPE = 24;
    public final static int UNIQUE = 25;
    public final static int PRIMARY = 26;
    public final static int DEFAULT = 27;
    public final static int REFERENCES = 28;
    public final static int OR = 29;
    public final static int AND = 30;
    public final static int NOT = 31;
    public final static int EQ = 32;
    public final static int NE = 33;
    public final static int LT = 34;
    public final static int GT = 35;
    public final static int LE = 36;
    public final static int GE = 37;
    public final static int LIKE = 38;
    public final static int BETWEEN = 39;
    public final static int IN = 40;
    public final static int IS_NULL = 41;
    public final static int EXISTS = 42;
    public final static int PLUS = 43;
    public final static int MINUS = 44;
    public final static int CONCAT = 45;
    public final static int TIMES = 46;
    public final static int DIVIDE = 47;
    public final static int MODULO = 48;
    public final static int NEGATE = 49;
    public final static int INT = 50;
    public final static int DEC = 51;
    public final static int STR = 52;
    public final static int NULL = 53;
    public final static int TRUE = 54;
    public final static int FALSE = 55;
    public final static int FIELD = 56;
    public final static int CALL = 57;
    public final static int COUNT = 58;
    public final static int CASE = 59;
    public final static int CAST = 60;
    public final static int WHEN = 61;

    /** The last statement, so that the JIT compiler cannot leave out the tree. */
    public static Node s_last;
    /** All of the statements, for Verify.  Normally null. */
    static List<Node> s_all;

    public static Node statement (Node statement)
    {
        s_last = statement;
        if (s_all != null)
        {
            s_all.add (statement);
        }
        return null;
    }

    public static Node node (int kind, String text, Node... children)
    {
        return new Node (kind, text, children);
    }

    public static Node not (Node node)
    {
        return new Node (NOT, null, new Node[] { node });
    }

    public static Node list (Node first)
    {
        NodeList list = new NodeList ();
        list.nodes.add (first);
        return list;
    }

    /** Adds a node to a list, or to a new one if the list is null. */
    public static Node add (Node list, Node node)
    {
        if (list == null)
        {
            return list (node);
        }
        ((NodeList)list).nodes.add (node);
        return list;
    }
}
