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

import java.io.IOException;
import java.io.StringReader;

import org.yuanheng.cookcc.CookCCOption;
import org.yuanheng.cookcc.Lex;
import org.yuanheng.cookcc.Lexs;
import org.yuanheng.cookcc.exception.InvalidPOSIXCharacterClassException;
import org.yuanheng.cookcc.exception.LexerException;

// unicode: the scanner reads the pattern's characters, not platform-encoded bytes
@CookCCOption (unicode = true)
class CCLParser extends CCLScanner
{
	private final CCL m_ccl;

	private long m_lineNumber;
	private String m_input;

	private boolean m_nocase;
	private boolean m_notCCL;
	private boolean[] m_cclSet;
	/** the last character if it can start a range, or -1 */
	private int m_rangeStart = -1;
	/** whether the last character is a - that is not the first one */
	private boolean m_hasRange;
	/** whether the set has no characters yet, so that a - is literal */
	private boolean m_first = true;

	public CCLParser (CCL ccl)
	{
		m_ccl = ccl;
	}

	/**
	 * Parses a character class.
	 *
	 * @param	input
	 *			the character class, from [ to ]
	 * @param	lineNumber
	 *			the line number of the pattern
	 * @param	nocase
	 *			whether the pattern ignores case there.  The set then has both
	 *			cases of each letter, or neither.
	 * @return	the characters that the class matches
	 */
	public boolean[] parse (String input, long lineNumber, boolean nocase) throws IOException
	{
		// an error in the last pattern can leave something behind
		reset ();

		m_nocase = nocase;
		m_lineNumber = lineNumber;
		m_input = input;

		m_cclSet = m_ccl.EMPTY.clone ();
		setInput (new StringReader (input));
		if (yyLex () != 0)
		{
			throw new LexerException (m_lineNumber, m_input, "invalid character class");
		}
		boolean[] cclSet = m_cclSet;
		if (nocase)
		{
			// before it is negated: [^a] must not match A
			cclSet = m_ccl.foldCase (cclSet);
		}
		if (m_notCCL)
		{
			cclSet = CCL.negate (cclSet);
		}
		reset ();
		return cclSet;
	}

	@Override
	public void reset ()
	{
		super.reset ();
		m_notCCL = false;
		m_cclSet = null;
		m_rangeStart = -1;
		m_hasRange = false;
		m_first = true;
	}

	/**
	 * Checks that a - followed by something other than the closing ] comes
	 * after a single character.  As in flex, it cannot follow a range or a
	 * class.
	 */
	private void checkRange (boolean valid)
	{
		if (!valid)
		{
			throw new LexerException (m_lineNumber, m_input, "a - must be between two characters, or the first or the last character");
		}
	}

	private void updateToChar (int ch)
	{
		if (ch >= m_ccl.CHAR_COUNT)
		{
			throw new LexerException (m_lineNumber, m_input, "Character " + yyText () + " is out of range");
		}
		if (m_hasRange)
		{
			checkRange (m_rangeStart >= 0);
			if (m_rangeStart > ch)
			{
				throw new LexerException (m_lineNumber, m_input, "the range that ends with " + yyText () + " is in the wrong order");
			}
			for (int i = m_rangeStart; i <= ch; ++i)
			{
				// a range of whole characters that goes above U+FFFF does not
				// have the halves of surrogate pairs
				if (ch <= Character.MAX_VALUE || !CCL.isSurrogate (i))
				{
					m_cclSet[i] = true;
				}
			}
			m_hasRange = false;
			m_rangeStart = -1;
		}
		else
		{
			m_cclSet[ch] = true;
			m_rangeStart = ch;
		}
		m_first = false;
	}

	/**
	 * Adds a class, such as [:alpha:] or \d, to the set.  It cannot be the end
	 * of a range.
	 */
	private void addClass (boolean[] ccl)
	{
		checkRange (!m_hasRange);
		CCL.merge (m_cclSet, ccl);
		m_rangeStart = -1;
		m_first = false;
	}

	@Lex (pattern = "^'['")
	void scanCCLStart ()
	{
		m_notCCL = false;
	}

	@Lex (pattern = "^'[^'")
	void scanNotCCLStart ()
	{
		m_notCCL = true;
	}

	@Lex (pattern = "']'")
	int scanCCLEnd ()
	{
		if (m_hasRange)
		{
			// the last character is a literal -
			m_cclSet['-'] = true;
		}
		return 0;
	}

	@Lex (pattern = "'\\\\'([0-9]{1,3})")
	void scanOct ()
	{
		int ch = CCL.parseOct (yyText (), m_lineNumber, m_input);
		updateToChar (ch);
	}

	@Lex (pattern = "'\\\\x'[a-fA-F0-9]{1,2}")
	void scanHex ()
	{
		int ch = Integer.parseInt (yyText ().substring (2), 16);
		updateToChar (ch);
	}

	@Lex (pattern = "'\\\\u'[a-fA-F0-9]{4}")
	void scanUnicode ()
	{
		int ch = Integer.parseInt (yyText ().substring (2), 16);
		updateToChar (ch);
	}

	@Lex (pattern = "'\\\\u{'[a-fA-F0-9]{1,6}'}'")
	void scanCodePoint ()
	{
		String text = yyText ();
		updateToChar (Integer.parseInt (text.substring (3, text.length () - 1), 16));
	}

	// A character above U+FFFF, or half of one, which . does not match.  It can
	// have a backslash before it.
	@Lex (pattern = "'\\\\'?([\\ud800-\\udbff][\\udc00-\\udfff]|[\\ud800-\\udfff])")
	void scanSupplementary ()
	{
		String text = yyText ();
		updateToChar (text.codePointBefore (text.length ()));
	}

	// Invalid cases for escape characters
	@Lexs (patterns = {
		@Lex (pattern = "'\\\\x'"),
		@Lex (pattern = "'\\\\u'")
	})
	void scanEscapeError ()
	{
		throw new LexerException (m_lineNumber, m_input, "invalid escape sequence " + yyText ());
	}

	@Lex (pattern = "'\\\\'[dDsSwW]")
	void scanEscapeClass ()
	{
		addClass (m_ccl.getEscapeClass (yyText (), m_nocase));
	}

	@Lex (pattern = "'\\\\'.")
	void scanEscape ()
	{
		CCL.checkEscape (yyText (), m_lineNumber, m_input);
		char ch = CCL.esc (yyText (), new int[1]);
		updateToChar (ch);
	}

	// This is the case where escape character is the last character in the pattern
	@Lex (pattern = "'\\\\'")
	void scanEscapeError2 ()
	{
		throw new LexerException (m_lineNumber, m_input, "invalid escape sequence " + yyText ());
	}

	@Lex (pattern = "'[:'('^'?)([a-zA-Z]+)':]'")
	void scanPosixCCL ()
	{
		boolean[] posixCCL = m_ccl.getPosixCCL (yyText (), m_nocase);
		if (posixCCL == null)
		{
			throw new InvalidPOSIXCharacterClassException (m_lineNumber, yyText ());
		}
		addClass (posixCCL);
	}

	@Lex (pattern = "'-'")
	void scanRange ()
	{
		if (m_first || m_hasRange)
		{
			// a literal -, or the end of a range such as +--
			updateToChar ('-');
		}
		else
		{
			m_hasRange = true;
		}
	}

	@Lex (pattern = ".|\\n")
	void scanChar ()
	{
		updateToChar (yyText ().charAt (0));
	}

	@Lex (pattern = "<<EOF>>")
	int scanEOF ()
	{
		return -1;
	}
}
