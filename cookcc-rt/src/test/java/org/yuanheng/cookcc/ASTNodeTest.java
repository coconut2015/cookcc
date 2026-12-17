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
package org.yuanheng.cookcc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests the AST classes that generated parsers build for tree rules.  A node
 * starts without a child list and creates it on the first add, so each
 * collection method is checked both before and after that.
 *
 * @author  Heng Yuan
 */
public class ASTNodeTest
{
    private static List<Object> list (Object... values)
    {
        return new ArrayList<Object> (Arrays.asList (values));
    }

    @Test
    public void testSymbolAndRule ()
    {
        ASTNode node = new ASTNode (5, "expr", 3);
        Assertions.assertEquals (5, node.getSymbol ());
        Assertions.assertEquals ("expr", node.getSymbolName ());
        Assertions.assertEquals (3, node.getRule ());

        // AST is abstract; its toString is the symbol name.
        AST leaf = new AST (7, "ID")
        {
        };
        Assertions.assertEquals (7, leaf.getSymbol ());
        Assertions.assertEquals ("ID", leaf.toString ());
    }

    @Test
    public void testEmptyNode ()
    {
        ASTNode node = new ASTNode (1, "list", 0);
        Assertions.assertEquals (0, node.size ());
        Assertions.assertTrue (node.isEmpty ());
        Assertions.assertNull (node.get (0));
        Assertions.assertFalse (node.contains ("a"));
        Assertions.assertFalse (node.iterator ().hasNext ());
        Assertions.assertEquals (0, node.toArray ().length);
        Assertions.assertEquals (0, node.toArray (new String[0]).length);
        Assertions.assertFalse (node.remove ("a"));
        Assertions.assertFalse (node.removeAll (list ("a")));
        Assertions.assertFalse (node.retainAll (list ("a")));
        Assertions.assertTrue (node.containsAll (Collections.emptyList ()));
        Assertions.assertFalse (node.containsAll (list ("a")));
        node.clear ();
        Assertions.assertEquals ("list : ", node.toString ());
    }

    @Test
    public void testAddAndRead ()
    {
        ASTNode node = new ASTNode (1, "expr", 0);
        Assertions.assertTrue (node.add ("a"));
        Assertions.assertTrue (node.add ("b"));
        Assertions.assertEquals (2, node.size ());
        Assertions.assertFalse (node.isEmpty ());
        Assertions.assertEquals ("a", node.get (0));
        Assertions.assertEquals ("b", node.get (1));
        Assertions.assertTrue (node.contains ("b"));
        Assertions.assertTrue (node.containsAll (list ("a", "b")));
        Assertions.assertArrayEquals (new Object[] { "a", "b" }, node.toArray ());
        Assertions.assertArrayEquals (new String[] { "a", "b" }, node.toArray (new String[0]));

        Iterator<Object> iter = node.iterator ();
        Assertions.assertEquals ("a", iter.next ());
        Assertions.assertEquals ("b", iter.next ());
        Assertions.assertFalse (iter.hasNext ());

        Assertions.assertEquals ("expr : [a, b]", node.toString ());
    }

    @Test
    public void testAddAllToEmptyNode ()
    {
        ASTNode node = new ASTNode (1, "expr", 0);
        Assertions.assertTrue (node.addAll (list ("a", "b")));
        Assertions.assertEquals (2, node.size ());
        Assertions.assertEquals ("b", node.get (1));
    }

    @Test
    public void testRemove ()
    {
        ASTNode node = new ASTNode (1, "expr", 0);
        node.addAll (list ("a", "b", "c", "d"));
        Assertions.assertTrue (node.remove ("a"));
        Assertions.assertFalse (node.remove ("x"));
        Assertions.assertTrue (node.removeAll (list ("b")));
        Assertions.assertTrue (node.retainAll (list ("c")));
        Assertions.assertEquals (list ("c"), list (node.toArray ()));
        node.clear ();
        Assertions.assertTrue (node.isEmpty ());
    }

    @Test
    public void testPosition ()
    {
        ASTNode node = new ASTNode (1, "expr", 0);
        Assertions.assertNull (node.getInputName ());
        Assertions.assertEquals (0, node.getLine ());
        Assertions.assertEquals (0, node.getColumn ());
        Assertions.assertEquals (0, node.getOffset ());
        Assertions.assertEquals (0, node.getEndLine ());
        Assertions.assertEquals (0, node.getEndColumn ());
        Assertions.assertEquals (0, node.getEndOffset ());

        node.setPosition ("test.txt", 2, 3, 10, 4, 5, 20);
        Assertions.assertEquals ("test.txt", node.getInputName ());
        Assertions.assertEquals (2, node.getLine ());
        Assertions.assertEquals (3, node.getColumn ());
        Assertions.assertEquals (10, node.getOffset ());
        Assertions.assertEquals (4, node.getEndLine ());
        Assertions.assertEquals (5, node.getEndColumn ());
        Assertions.assertEquals (20, node.getEndOffset ());
    }

    @Test
    public void testListNodeToString ()
    {
        ASTListNode node = new ASTListNode (2, "items", 4);
        Assertions.assertEquals ("items : []", node.toString ());
        node.add ("x");
        Assertions.assertEquals ("items : [x]", node.toString ());
        Assertions.assertEquals (4, node.getRule ());
    }
}
