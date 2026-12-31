/*
 * Copyright (c) 2008-2026, Heng Yuan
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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * @author  Heng Yuan
 */
class NFA implements Comparable<NFA>
{
    public final static int EPSILON = -1;
    public final static int ISCCL = -2;
    public final static int EMPTY = -4;

    public final static int TRAIL_MASK = 0x03;
    public final static int TRAIL_NONE = 0;
    public final static int TRAIL_FIXHEAD = 0x01;
    public final static int TRAIL_FIXTAIL = 0x02;
    public final static int TRAIL_VAR = 0x03;

    private NFAFactory m_factory;

    int thisChar;
    boolean[] charSet;
    int trailContext;
    int caseValue;
    NFA next;
    NFA next2;
    boolean mark;
    int precedence = Integer.MAX_VALUE;
    long lineNumber = Long.MAX_VALUE;
    boolean nocase;
    /** true between two bytes of a UTF-8 character */
    boolean partial;

    final int id;

    // the end of the next chain, once last () has found it.  The chain does
    // not change after the NFA is built.
    private NFA m_last;

    NFA (NFAFactory factory)
    {
        id = factory.incNFACounter ();
        m_factory = factory;
        init ();
    }

    void init ()
    {
        thisChar = EPSILON;
        charSet = null;
        trailContext = 0;
        caseValue = 0;
        next = null;
        next2 = null;
        mark = false;
        nocase = false;
        precedence = Integer.MAX_VALUE;
        lineNumber = Long.MAX_VALUE;
    }

    void copyStates (NFA nfa)
    {
        precedence = nfa.precedence;
        lineNumber = nfa.lineNumber;
        caseValue = nfa.caseValue;
        trailContext = nfa.trailContext;
        nocase = nfa.nocase;
    }

    public boolean isAccept ()
    {
        return next == null;
    }

    /**
     * Gets the end of the chain of {@code next} states.  The result is kept
     * in each state on the way, so that walking a long pattern from each of
     * its states takes linear time rather than quadratic.
     *
     * @return  the last state.
     */
    public NFA last ()
    {
        NFA n = this;
        while (n.next != null && n.m_last == null)
        {
            n = n.next;
        }
        NFA end = n.m_last != null ? n.m_last : n;
        for (NFA p = this; p != n; p = p.next)
        {
            p.m_last = end;
        }
        return end;
    }

    /**
     * Checks if any text that this NFA matches can have the character.
     *
     * @param   ch
     *          the character to look for.
     * @return  true if a state that can be reached from this one takes the character.
     */
    boolean canMatch (char ch)
    {
        IdentityHashMap<NFA, NFA> visited = new IdentityHashMap<NFA, NFA> ();
        ArrayDeque<NFA> todo = new ArrayDeque<NFA> ();
        todo.push (this);
        while (!todo.isEmpty ())
        {
            NFA nfa = todo.pop ();
            if (visited.put (nfa, nfa) != null)
            {
                continue;
            }
            if (nfa.thisChar == ch || (nfa.thisChar == ISCCL && nfa.charSet[ch]))
            {
                return true;
            }
            if (nfa.next != null)
            {
                todo.push (nfa.next);
            }
            if (nfa.next2 != null)
            {
                todo.push (nfa.next2);
            }
        }
        return false;
    }

    /**
     * Checks if a text that this NFA matches can go on after a '\n', counting
     * the trailing context.  In line mode such a text cannot match, since
     * the lexer stops at the end of each line.
     *
     * @return  true if this NFA can take a character after a '\n' and then
     *          reach its accept state.
     */
    boolean spansLines ()
    {
        // phase 0: no '\n' yet; 1: right after a '\n'; 2: a character after it
        List<ArrayDeque<NFA>> todo = new ArrayList<ArrayDeque<NFA>> ();
        for (int phase = 0; phase < 3; ++phase)
        {
            todo.add (new ArrayDeque<NFA> ());
        }
        todo.get (0).push (this);
        for (int phase = 0; phase < 3; ++phase)
        {
            IdentityHashMap<NFA, NFA> visited = new IdentityHashMap<NFA, NFA> ();
            ArrayDeque<NFA> current = todo.get (phase);
            while (!current.isEmpty ())
            {
                NFA nfa = current.pop ();
                if (visited.put (nfa, nfa) != null)
                {
                    continue;
                }
                if (nfa.thisChar == EPSILON)
                {
                    if (phase == 2 && nfa.isAccept ())
                    {
                        return true;
                    }
                    if (nfa.next != null)
                    {
                        current.push (nfa.next);
                    }
                    if (nfa.next2 != null)
                    {
                        current.push (nfa.next2);
                    }
                }
                else if (nfa.next != null && (nfa.thisChar >= 0 || (nfa.thisChar == ISCCL && hasChar (nfa.charSet, -1))))
                {
                    if (phase > 0)
                    {
                        todo.get (2).push (nfa.next);
                    }
                    else
                    {
                        if (nfa.thisChar == '\n' || (nfa.thisChar == ISCCL && nfa.charSet['\n']))
                        {
                            todo.get (1).push (nfa.next);
                        }
                        if (nfa.thisChar == ISCCL ? hasChar (nfa.charSet, '\n') : nfa.thisChar != '\n')
                        {
                            current.push (nfa.next);
                        }
                    }
                }
            }
        }
        return false;
    }

    // whether the set has a character other than the one given
    private static boolean hasChar (boolean[] charSet, int except)
    {
        for (int i = 0; i < charSet.length; ++i)
        {
            if (charSet[i] && i != except)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Collects the states that can be reached from this one.  It uses a loop,
     * since a large pattern has more states than the stack has room for.
     *
     * @return  the states, including this one.
     */
    private Collection<NFA> getReachableStates ()
    {
        IdentityHashMap<NFA, NFA> visited = new IdentityHashMap<NFA, NFA> ();
        ArrayDeque<NFA> todo = new ArrayDeque<NFA> ();
        todo.push (this);
        while (!todo.isEmpty ())
        {
            NFA nfa = todo.pop ();
            if (visited.containsKey (nfa))
            {
                continue;
            }
            visited.put (nfa, nfa);
            if (nfa.next != null)
            {
                todo.push (nfa.next);
            }
            if (nfa.next2 != null)
            {
                todo.push (nfa.next2);
            }
        }
        return visited.keySet ();
    }

    /**
     * Debugging function.  Print only this NFA to the buffer.
     *
     * @param   buffer
     *          the output string buffer.
     */
    void toString (StringBuffer buffer)
    {
        buffer.append ('[').append (id).append ("]: ");

        String cclStr = charSet == null ? null : m_factory.getCCL ().toString (charSet);

        if (thisChar == m_factory.getCCL ().EOF)
            buffer.append ("EOF ");
        else if (thisChar >= 0)
        {
            String str = CCL.toString (thisChar);
            if (str.length () == 1)
                buffer.append ('\'').append (str).append ("' ");
            else
                buffer.append (str).append ("  ");
        }
        else if (thisChar == ISCCL)
        {
            if (cclStr.length () <= 3)
                buffer.append (cclStr).append ("    ".substring (cclStr.length ()));
            else
                buffer.append ("CCL ");
        }
        else
            buffer.append ("--- ");

        if (next != null)
            buffer.append ("next = ").append (next.id);
        else
            buffer.append ("accept state ").append (isAccept ());

        if (next2 != null)
            buffer.append ("\tnext2 = ").append (next2.id);
        else
            buffer.append ("\t\t");

        if (cclStr != null && cclStr.length () > 3)
            buffer.append ("\tCCL = ").append (m_factory.getCCL ().toString (charSet));
        buffer.append ('\n');
    }

    @Override
    public String toString ()
    {
        StringBuffer buffer = new StringBuffer ();

        // this state comes first, then the others in the order of their ids
        toString (buffer);
        Collection<NFA> set = getSortedSet ();
        set.addAll (getReachableStates ());
        set.remove (this);

        for (NFA n : set)
            n.toString (buffer);

        return buffer.toString ();
    }

    public static int getTrailContext (int distance, boolean fixhead, boolean fixtail)
    {
        distance <<= 2;
        if (fixhead)
            return distance | TRAIL_FIXHEAD;
        else if (fixtail)
            return distance | TRAIL_FIXTAIL;
        else
            return distance | TRAIL_VAR;
    }

    public static Set<NFA> getSortedSet ()
    {
        return new TreeSet<NFA> ();
    }

    public int compareTo (NFA o)
    {
        return id - o.id;
    }
}
