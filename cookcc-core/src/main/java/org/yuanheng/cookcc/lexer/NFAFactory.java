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

/**
 * @author Heng Yuan
 */
class NFAFactory
{
	private final CCL m_ccl;
	/* for computing equivalent classes */
	private final ECS m_ecs;

	private int m_nfaCounter = 0;

	NFAFactory (CCL ccl)
	{
		m_ccl = ccl;
		m_ecs = new ECS (ccl.MAX_SYMBOL);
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
		if (nfa.nocase && ch > 0)
			ch = Character.toLowerCase (ch);
		nfa.thisChar = ch;
		nfa.charSet = ccl;
		if (ch >= 0)
			m_ecs.add (ch, nfa.nocase);
		else if (ch == NFA.ISCCL)
			m_ecs.add (ccl, nfa.nocase);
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
