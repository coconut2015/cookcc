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

import java.util.*;

/**
 * @author  Heng Yuan
 */
class NFAFactory
{
    private final CCL m_ccl;
    /* for computing equivalent classes */
    private final ECS m_ecs;

    private int m_nfaCounter = 0;
    /** characters with case partners, grouped by their case folding keys; built when first needed */
    private Map<Integer, int[]> m_foldGroups;

    NFAFactory (CCL ccl, boolean eob)
    {
        m_ccl = ccl;
        m_ecs = new ECS (ccl.MAX_SYMBOL);
        if (eob)
        {
            // \0 doubles as the end-of-buffer sentinel in the generated lexer,
            // so it gets an equivalence class of its own.
            m_ecs.add (0);
        }
    }

    int incNFACounter ()
    {
        return m_nfaCounter++;
    }

    public CCL getCCL ()
    {
        return m_ccl;
    }

    public int getTotalNFACount ()
    {
        return m_nfaCounter;
    }

    public NFA createNFA ()
    {
        return new NFA (this);
    }

    public NFA createNFA (NFA sample)
    {
        NFA nfa = createNFA ();
        nfa.copyStates (sample);
        return nfa;
    }

    /**
     * Adds the states that match a character.
     *
     * @param   start
     *          the state to start from.
     * @param   ch
     *          the character.
     * @return  the end state.
     */
    public NFA constructChar (NFA start, int ch)
    {
        boolean hasPartners = start.nocase && getFoldGroups ().containsKey (getFoldKey (ch));
        if (!hasPartners && ch < m_ccl.MAX_SYMBOL)
        {
            setNFA (start, ch, null);
            start.next = createNFA (start);
            return start.next;
        }
        boolean[] chars = m_ccl.EMPTY.clone ();
        chars[ch] = true;
        return constructSet (start, chars);
    }

    /**
     * Adds the states that match any character in a set.  The characters above
     * U+FFFF become surrogate pairs.
     *
     * @param   start
     *          the state to start from.
     * @param   chars
     *          the character set.  It is not changed, since it can be shared with other patterns.
     * @return  the end state.
     */
    public NFA constructSet (NFA start, boolean[] chars)
    {
        if (start.nocase)
        {
            chars = foldCase (chars);
        }

        // the characters that are one byte or char
        boolean[] single = new boolean[m_ccl.MAX_SYMBOL + 1];
        boolean hasSingle = false;
        for (int i = 0; i < m_ccl.MAX_SYMBOL; ++i)
        {
            single[i] = chars[i];
            hasSingle |= chars[i];
        }
        Map<BitSet, boolean[]> pairs = getPairs (chars);
        if (pairs.isEmpty ())
        {
            setNFA (start, NFA.ISCCL, single);
            start.next = createNFA (start);
            return start.next;
        }

        NFA end = createNFA (start);
        int branches = pairs.size () + (hasSingle ? 1 : 0);
        if (hasSingle)
        {
            start.next = createNFA (start);
            start.next2 = createNFA (start);
            setNFA (start.next, NFA.ISCCL, single);
            start.next.next = end;
            start = start.next2;
            --branches;
        }
        for (Map.Entry<BitSet, boolean[]> entry : pairs.entrySet ())
        {
            NFA high = start;
            if (--branches > 0)
            {
                start.next = createNFA (start);
                start.next2 = createNFA (start);
                high = start.next;
                start = start.next2;
            }
            boolean[] lowSet = new boolean[m_ccl.MAX_SYMBOL + 1];
            BitSet bits = entry.getKey ();
            for (int i = bits.nextSetBit (0); i >= 0; i = bits.nextSetBit (i + 1))
            {
                lowSet[Character.MIN_LOW_SURROGATE + i] = true;
            }
            NFA low = createNFA (high);
            setNFA (high, NFA.ISCCL, entry.getValue ());
            high.next = low;
            setNFA (low, NFA.ISCCL, lowSet);
            low.next = end;
        }
        return end;
    }

    /**
     * Gets the surrogate pairs of the characters above U+FFFF in a set.
     *
     * @param   chars
     *          the character set.
     * @return  the first halves that go with each set of second halves.  The
     *          second halves are numbered from 0.
     */
    private Map<BitSet, boolean[]> getPairs (boolean[] chars)
    {
        Map<BitSet, boolean[]> pairs = new LinkedHashMap<BitSet, boolean[]> ();
        int count = Character.MAX_LOW_SURROGATE - Character.MIN_LOW_SURROGATE + 1;
        for (int ch = Character.MIN_SUPPLEMENTARY_CODE_POINT; ch < m_ccl.CHAR_COUNT; ch += count)
        {
            BitSet bits = new BitSet ();
            for (int i = 0; i < count; ++i)
            {
                if (chars[ch + i])
                {
                    bits.set (i);
                }
            }
            if (bits.isEmpty ())
            {
                continue;
            }
            boolean[] highSet = pairs.get (bits);
            if (highSet == null)
            {
                highSet = new boolean[m_ccl.MAX_SYMBOL + 1];
                pairs.put (bits, highSet);
            }
            highSet[Character.toChars (ch)[0]] = true;
        }
        return pairs;
    }

    /**
     * Sets the bytes or <code>char</code>s that lead out of a state.
     *
     * @param   nfa
     *          the state.
     * @param   ch
     *          the byte or <code>char</code>, the end of the input, or {@link NFA#ISCCL} to use the
     *          set.
     * @param   ccl
     *          the set, or null.
     */
    public void setNFA (NFA nfa, int ch, boolean[] ccl)
    {
        nfa.thisChar = ch;
        nfa.charSet = ccl;
        if (ch >= 0)
        {
            m_ecs.add (ch);
        }
        else if (ch == NFA.ISCCL)
        {
            m_ecs.add (ccl);
        }
    }

    /**
     * Gets the case folding key of a character.  Two characters match each
     * other in a nocase pattern when their keys are the same.  This is the
     * rule that java.util.regex uses with UNICODE_CASE: for example,
     * <code>K</code>, <code>k</code> and the Kelvin sign U+212A all have the
     * key <code>k</code>, and <code>I</code>, <code>i</code> and U+0130 all
     * have the key <code>i</code>.
     *
     * @param   ch
     *          the character.
     * @return  the case folding key.
     */
    private static int getFoldKey (int ch)
    {
        return Character.toLowerCase (Character.toUpperCase (ch));
    }

    /**
     * Groups the characters in the character set by their case folding keys.
     * Only groups with more than one character are kept.  Case partners
     * outside the character set, such as U+0178 for \xff in byte mode, are
     * left out, like flex does.
     *
     * @return  the groups, mapped by their case folding keys.
     */
    private Map<Integer, int[]> getFoldGroups ()
    {
        if (m_foldGroups != null)
        {
            return m_foldGroups;
        }
        HashMap<Integer, ArrayList<Integer>> groups = new HashMap<Integer, ArrayList<Integer>> ();
        for (int i = 0; i < m_ccl.CHAR_COUNT; ++i)
        {
            int key = getFoldKey (i);
            if (key == i)
            {
                // it is added with its first partner
                continue;
            }
            ArrayList<Integer> group = groups.get (key);
            if (group == null)
            {
                group = new ArrayList<Integer> (2);
                groups.put (key, group);
                if (key < m_ccl.CHAR_COUNT && getFoldKey (key) == key)
                {
                    group.add (key);
                }
            }
            group.add (i);
        }
        m_foldGroups = new HashMap<Integer, int[]> ();
        for (Map.Entry<Integer, ArrayList<Integer>> entry : groups.entrySet ())
        {
            ArrayList<Integer> group = entry.getValue ();
            if (group.size () < 2)
            {
                continue;
            }
            int[] partners = new int[group.size ()];
            for (int i = 0; i < partners.length; ++i)
            {
                partners[i] = group.get (i).intValue ();
            }
            m_foldGroups.put (entry.getKey (), partners);
        }
        return m_foldGroups;
    }

    /**
     * Adds the case partners of every character in a set.
     *
     * @param   ccl
     *          the character set.  It is not changed, since it can be shared with other patterns.
     * @return  a new character set with the case partners added.
     */
    private boolean[] foldCase (boolean[] ccl)
    {
        Map<Integer, int[]> foldGroups = getFoldGroups ();
        boolean[] folded = ccl.clone ();
        for (int i = 0; i < m_ccl.CHAR_COUNT; ++i)
        {
            if (!ccl[i])
            {
                continue;
            }
            int[] partners = foldGroups.get (Integer.valueOf (getFoldKey (i)));
            if (partners == null)
            {
                continue;
            }
            for (int partner : partners)
            {
                folded[partner] = true;
            }
        }
        return folded;
    }

    public ECS getECS ()
    {
        return m_ecs;
    }

    @Override
    public String toString ()
    {
        return "total NFAs: " + m_nfaCounter;
    }
}
