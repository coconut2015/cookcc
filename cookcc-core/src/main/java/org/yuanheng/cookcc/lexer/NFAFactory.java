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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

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

    public void setNFA (NFA nfa, int ch, boolean[] ccl)
    {
        if (nfa.nocase && ch >= 0 && ch < m_ccl.MAX_SYMBOL)
        {
            int[] partners = getFoldGroups ().get (getFoldKey (ch));
            if (partners != null)
            {
                // match the character and its case partners as a set
                ccl = m_ccl.EMPTY.clone ();
                for (int partner : partners)
                {
                    ccl[partner] = true;
                }
                ch = NFA.ISCCL;
            }
        }
        else if (nfa.nocase && ch == NFA.ISCCL)
        {
            ccl = foldCase (ccl);
        }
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
     * @param   ch  the character.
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
        for (int i = 0; i < m_ccl.MAX_SYMBOL; ++i)
        {
            Integer key = Integer.valueOf (getFoldKey (i));
            ArrayList<Integer> group = groups.get (key);
            if (group == null)
            {
                group = new ArrayList<Integer> (2);
                groups.put (key, group);
            }
            group.add (Integer.valueOf (i));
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
     * @param   ccl the character set.  It is not changed, since it can be
     *              shared with other patterns.
     * @return  a new character set with the case partners added.
     */
    private boolean[] foldCase (boolean[] ccl)
    {
        Map<Integer, int[]> foldGroups = getFoldGroups ();
        boolean[] folded = ccl.clone ();
        for (int i = 0; i < m_ccl.MAX_SYMBOL; ++i)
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
