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
package org.yuanheng.cookcc.lexer;

import java.util.*;

/**
 * The UTF-8 bytes of a set of characters, as a graph.  A node is the place
 * between two bytes of a character: each of its sets of bytes leads to
 * another node, or to the end of the character.  Characters whose last bytes
 * are the same share the nodes for them, so that even the set of all
 * characters has only a few nodes.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class Utf8Node
{
    /** The number of values of a byte that is not the first one of a character. */
    private final static int NEXT_COUNT = 64;
    /** The first byte that is not the first one of a character. */
    private final static int NEXT_BYTE = 0x80;

    /** The sets of bytes that lead out of this node. */
    final List<boolean[]> bytes = new ArrayList<boolean[]> ();
    /** Where each set of bytes leads; null is the end of the character. */
    final List<Utf8Node> next = new ArrayList<Utf8Node> ();

    private Utf8Node ()
    {
    }

    /**
     * Builds the graph of a set of characters.
     *
     * @param   chars
     *          the characters.  Halves of surrogate pairs are left out.
     * @return  the node before the first byte.  It has no sets of bytes if
     *          there are no characters.
     */
    static Utf8Node build (BitSet chars)
    {
        Map<Map<Utf8Node, BitSet>, Utf8Node> nodes = new HashMap<Map<Utf8Node, BitSet>, Utf8Node> ();
        Map<Utf8Node, BitSet> first = new LinkedHashMap<Utf8Node, BitSet> ();
        // one byte
        addRange (first, chars, 0, CCL.UTF8_SINGLE);
        // two to four bytes: the first byte, how many characters each first
        // byte has, and the end of the characters
        addFirst (nodes, first, chars, 0xc0, NEXT_COUNT, CCL.UTF8_DOUBLE);
        addFirst (nodes, first, chars, 0xe0, NEXT_COUNT * NEXT_COUNT, Character.MIN_SUPPLEMENTARY_CODE_POINT);
        addFirst (nodes, first, chars, 0xf0, NEXT_COUNT * NEXT_COUNT * NEXT_COUNT, Character.MAX_CODE_POINT + 1);
        return getNode (nodes, first);
    }

    private static void addRange (Map<Utf8Node, BitSet> node, BitSet chars, int start, int count)
    {
        BitSet bytes = chars.get (start, start + count);
        if (!bytes.isEmpty ())
        {
            node.put (null, bytes);
        }
    }

    private static void addFirst (Map<Map<Utf8Node, BitSet>, Utf8Node> nodes, Map<Utf8Node, BitSet> first,
                                  BitSet chars, int firstByte, int count, int end)
    {
        // the characters with fewer bytes are not written with more
        int min = count == NEXT_COUNT ? CCL.UTF8_SINGLE :
                  count == NEXT_COUNT * NEXT_COUNT ? CCL.UTF8_DOUBLE : Character.MIN_SUPPLEMENTARY_CODE_POINT;
        for (int ch = chars.nextSetBit (min); ch >= 0 && ch < end;)
        {
            int value = ch / count;
            Utf8Node node = getNext (nodes, chars, value * count, count, min);
            if (node != null)
            {
                addByte (first, firstByte + value, node);
            }
            ch = chars.nextSetBit ((value + 1) * count);
        }
    }

    /**
     * Gets the node for the rest of the characters that start with the same bytes.
     *
     * @param   nodes
     *          the nodes by what they lead to.
     * @param   chars
     *          the characters.
     * @param   start
     *          the first character that starts with these bytes.
     * @param   count
     *          the number of these characters.
     * @param   min
     *          the first character with this number of bytes.
     * @return  the node, or null if none of these characters are in the set.
     */
    private static Utf8Node getNext (Map<Map<Utf8Node, BitSet>, Utf8Node> nodes, BitSet chars, int start, int count, int min)
    {
        Map<Utf8Node, BitSet> node = new LinkedHashMap<Utf8Node, BitSet> ();
        int step = count / NEXT_COUNT;
        for (int i = 0; i < NEXT_COUNT; ++i)
        {
            int ch = start + i * step;
            if (ch < min || CCL.isSurrogate (ch))
            {
                // written with fewer bytes, or not characters in UTF-8
                continue;
            }
            if (step == 1)
            {
                if (chars.get (ch))
                {
                    addByte (node, NEXT_BYTE + i, null);
                }
                continue;
            }
            int found = chars.nextSetBit (ch);
            if (found < 0 || found >= ch + step)
            {
                continue;
            }
            Utf8Node next = getNext (nodes, chars, ch, step, min);
            if (next != null)
            {
                addByte (node, NEXT_BYTE + i, next);
            }
        }
        return node.isEmpty () ? null : getNode (nodes, node);
    }

    private static void addByte (Map<Utf8Node, BitSet> node, int value, Utf8Node next)
    {
        BitSet bytes = node.get (next);
        if (bytes == null)
        {
            bytes = new BitSet ();
            node.put (next, bytes);
        }
        bytes.set (value);
    }

    /**
     * Gets the one node that leads to the same places by the same bytes.
     */
    private static Utf8Node getNode (Map<Map<Utf8Node, BitSet>, Utf8Node> nodes, Map<Utf8Node, BitSet> map)
    {
        Utf8Node node = nodes.get (map);
        if (node == null)
        {
            node = new Utf8Node ();
            for (Map.Entry<Utf8Node, BitSet> entry : map.entrySet ())
            {
                boolean[] set = new boolean[Utf8CCL.s_instance.MAX_SYMBOL + 1];
                BitSet bytes = entry.getValue ();
                for (int i = bytes.nextSetBit (0); i >= 0; i = bytes.nextSetBit (i + 1))
                {
                    set[i] = true;
                }
                node.bytes.add (set);
                node.next.add (entry.getKey ());
            }
            nodes.put (map, node);
        }
        return node;
    }
}
