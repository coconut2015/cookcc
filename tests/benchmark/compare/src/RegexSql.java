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

import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A lexer with one regular expression that has a group for each kind of token.
 * Alternatives are tried in order, so the longer ones come first, and keywords
 * are looked up after the match.
 */
public class RegexSql
{
    // the groups in the order of the pattern, as offsets from ID
    private final static int[] TYPES = { 0, 5, 2, 1, 3, 4, 6, 7, 8, 9, 10, 11, 12 };

    private final static Pattern s_pattern = Pattern.compile (
        "\\G(?:([a-zA-Z_][a-zA-Z0-9_]*+)|([ \\t\\r\\n]++)|([0-9]++\\.[0-9]*+(?:[eE][+-]?[0-9]++)?)|([0-9]++)"
        + "|('[^'\\n]*+(?:''[^'\\n]*+)*')|(--[^\\n]*+)|(<=)|(>=)|(<>)|(!=)|(\\|\\|)|(::)|([^\\n]))");

    private final static HashMap<String, Integer> s_keywords = new HashMap<String, Integer> ();

    static
    {
        for (int i = 0; i < Keywords.WORDS.length; ++i)
        {
            s_keywords.put (Keywords.WORDS[i], i + 1);
        }
    }

    private final Matcher m_matcher;

    public RegexSql (String text)
    {
        m_matcher = s_pattern.matcher (text);
    }

    public int next ()
    {
        if (!m_matcher.find ())
        {
            return 0;
        }
        int group = 1;
        while (m_matcher.start (group) < 0)
        {
            ++group;
        }
        if (group == 1)
        {
            Integer keyword = s_keywords.get (m_matcher.group ());
            return keyword == null ? KeywordTable.ID : keyword;
        }
        return KeywordTable.ID + TYPES[group - 1];
    }

    public int length ()
    {
        return m_matcher.end () - m_matcher.start ();
    }

    public String text ()
    {
        return m_matcher.group ();
    }
}
