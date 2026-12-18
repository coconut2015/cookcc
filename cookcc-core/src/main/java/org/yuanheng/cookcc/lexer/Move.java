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

import java.util.BitSet;

/**
 * A move of an NFA on a set of characters, used by {@link TrailSplitter}.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class Move
{
    /** the characters */
    final BitSet chars;
    /** the number of the state to move to */
    final int to;

    Move (BitSet chars, int to)
    {
        this.chars = chars;
        this.to = to;
    }
}
