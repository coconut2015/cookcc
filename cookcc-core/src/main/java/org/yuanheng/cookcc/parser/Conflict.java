/*
 * Copyright (c) 2026-2027, Heng Yuan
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
package org.yuanheng.cookcc.parser;

import java.util.*;

/**
 * Conflicts between the same rules.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class Conflict
{
    final Collection<Production> m_reduces;
    final String m_outcome;
    final Set<Integer> m_tokens = new LinkedHashSet<Integer> ();
    final Set<Item> m_shifts = new TreeSet<Item> (Item.getClosureComparator ());
    final List<ConflictPlace> m_places = new ArrayList<ConflictPlace> ();
    /** the lines with the example and the hint, or null before the example is searched */
    List<String> m_details;

    Conflict (Collection<Production> reduces, String outcome)
    {
        m_reduces = reduces;
        m_outcome = outcome;
    }
}
