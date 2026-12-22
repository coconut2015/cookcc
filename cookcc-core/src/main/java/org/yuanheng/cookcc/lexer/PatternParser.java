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
import java.util.ArrayList;

import org.yuanheng.cookcc.*;
import org.yuanheng.cookcc.doc.ShortcutDoc;
import org.yuanheng.cookcc.exception.EscapeSequenceException;
import org.yuanheng.cookcc.exception.LexerException;
import org.yuanheng.cookcc.exception.UnknownNameException;

/**
 * @author Heng Yuan
 */
@CookCCOption (start = "Start", unicode = true)
class PatternParser extends PatternScanner
{
	@CookCCToken
	static enum Token
	{
		@TokenGroup (type = TokenType.LEFT)
		SLASH,

		@TokenGroup (type = TokenType.LEFT)
		OR,

		@TokenGroup (type = TokenType.LEFT)
		LQUOTE,
		RQUOTE,
		LPAREN,
		LGROUP,
		LFLAGS,
		RPAREN,
		DOT,

		@TokenGroup (type = TokenType.LEFT)
		CCADD,
		CCMINUS,

		@TokenGroup
		DOLLAR,
		CHARCLASS,
		CHAR,
		EOF,

		@TokenGroup
		STAR,
		PLUS,
		QUESTION,
		REPEAT
	}

	private final Lexer m_lexer;
	private final CCL m_ccl;
	private final CCLParser m_cclParser;

	private long m_lineNumber;
	private String m_input;

	private StringBuffer m_cclBuffer;
	private boolean m_bol;
	/** Whether . matches \n too. */
	private boolean m_dotAll;
	/** Whether the pattern ignores case here. */
	private boolean m_nocase;
	/** The values of m_dotAll and m_nocase outside each open parenthesis. */
	private final ArrayList<boolean[]> m_flagStack = new ArrayList<boolean[]> ();
	private LexerPattern m_pattern;

	/** Names of the shortcuts being expanded, one per pushed input. */
	private final ArrayList<String> m_shortcuts = new ArrayList<String> ();
	/** The most shortcuts that are expanded for one pattern. */
	private final static int MAX_EXPANSIONS = 10000;
	/** The number of shortcuts that were expanded for this pattern. */
	private int m_expansions;

	/**
	 * Where the current token starts in the pattern, in chars.  For a token
	 * in the text of a shortcut, it is where the pattern names the shortcut.
	 */
	private int m_tokenStart;
	/** Where the current token ends in the pattern, in chars. */
	private int m_tokenEnd;
	/** Where the character class being read starts in the pattern. */
	private int m_cclStart;
	/** Where the outermost shortcut being expanded is named in the pattern. */
	private int m_shortcutStart;
	/** The number of chars left to read in the text of shortcuts. */
	private int m_shortcutLeft;

	public PatternParser (Lexer lexer, CCL ccl)
	{
		m_lexer = lexer;
		m_ccl = ccl;
		m_cclParser = new CCLParser (ccl);
	}

	/**
	 * Checks that a character fits in the lexer's character set.
	 *
	 * @param	ch
	 * 			the character
	 * @param	text
	 * 			the text the character came from, for the error message
	 * @return	the character
	 * @throws	LexerException
	 * 			if the character is outside the character set
	 */
	private Integer checkChar (int ch, String text)
	{
		if (ch >= m_ccl.CHAR_COUNT)
		{
			throw new LexerException (m_lineNumber, m_input, "Character " + text + " is out of range");
		}
		return ch;
	}

	/**
	 * Parses a count in {n}, {n,}, {,m} or {n,m}.
	 *
	 * @param	text
	 *			the digits, which can have white space around them
	 * @return	the count
	 */
	private int parseCount (String text)
	{
		try
		{
			return Integer.parseInt (text.trim ());
		}
		catch (NumberFormatException ex)
		{
			throw new LexerException (m_lineNumber, m_input, "the count " + text.trim () + " is too large");
		}
	}

	private void validateLexerPattern (ChainPattern pattern, ChainPattern trailPattern)
	{
		if (trailPattern != null)
		{
			if (trailPattern.hasSubExpression ())
			{
				throw new LexerException (m_lineNumber, m_input, "named groups cannot be used in the trailing context");
			}
		}
	}

	/**
	 * Notes where the token just matched is in the pattern.  Each lexer
	 * action calls it first.  The text of a shortcut being expanded is not
	 * part of the pattern, so it is not counted.  The input stack does not
	 * tell where that text ends: the scanner can leave it while it matches
	 * the last token.
	 */
	private void mark ()
	{
		int length = yyLength ();
		m_tokenStart = m_shortcutLeft > 0 ? m_shortcutStart : m_tokenEnd;
		// a token can start in a shortcut and end in the pattern, such as
		// the text of a character class that the shortcut does not close
		int inShortcut = Math.min (m_shortcutLeft, length);
		m_shortcutLeft -= inShortcut;
		m_tokenEnd += length - inShortcut;
	}

	/**
	 * Gets where in the pattern the last error was found, for messages that
	 * point at it: the start of the token at which it was found.  An error in
	 * a character class is at its <code>[</code>, and one in the text of a
	 * shortcut is where the pattern names the shortcut.
	 *
	 * @return	the offset in chars from the start of the pattern.
	 */
	int getErrorOffset ()
	{
		if (m_cclBuffer != null && m_cclBuffer.length () > 0)
		{
			return m_cclStart;
		}
		return m_tokenStart;
	}

	/**
	 * Parses a pattern that does not ignore case.
	 *
	 * @param   precedence
	 *          the precedence of the lexer pattern
	 * @param   lineNumber
	 *          the line number of the pattern
	 * @param   text
	 *          the text form of the regular expression
	 * @return  The lexer pattern
	 */
	public LexerPattern parse (int precedence, long lineNumber, String text) throws IOException
	{
		return parse (precedence, lineNumber, text, false);
	}

	/**
	 * This is the main function to generate LexerPattern from the
	 * text form of a regular expression.
	 *
	 * @param   precedence
	 *          the precedence of the lexer pattern
	 * @param   lineNumber
	 *          the line number in which this regular expression was at.  It is used in error
	 *          reports.
	 * @param   text
	 *          the text form of the regular expression
	 * @param   nocase
	 *          whether the pattern ignores case
	 * @return  The lexer pattern which is the parse tree format of the
	 *          regular expression.  It can be used to construct the
	 *          NFA.
	 */
	public LexerPattern parse (int precedence, long lineNumber, String text, boolean nocase) throws IOException
	{
		// an error in the last pattern can leave something behind
		reset ();

		m_lineNumber = lineNumber;
		m_input = text;
		m_nocase = nocase;
		m_shortcuts.clear ();
		m_expansions = 0;
		m_tokenStart = 0;
		m_tokenEnd = 0;
		m_shortcutLeft = 0;
		if (m_cclBuffer != null)
		{
			m_cclBuffer.setLength (0);
		}
		if (text == null || text.length () == 0)
		{
			throw new LexerException (lineNumber, "", "the pattern is empty");
		}
		setInput (new StringReader (text));
		if (yyParse () != 0)
		{
			throw new LexerException (lineNumber, text, "parse error");
		}
		// later errors are about the whole pattern
		m_tokenStart = -1;
		LexerPattern p = m_pattern;
		p.setPrecedence (precedence);
		p.setGroups (new GroupLocator (m_ccl, lineNumber, text, nocase).locate (p.getPattern ()));
		reset ();
		return p;
	}

	@Override
	public void reset ()
	{
		super.reset ();
		m_pattern = null;
		m_bol = false;
		m_dotAll = false;
		m_nocase = false;
		m_flagStack.clear ();
	}

	/**
	 * Prints nothing: CookCC reports a syntax error in a pattern itself.
	 *
	 * @param	terminal
	 *			the terminal that is not expected
	 * @return	true if the terminal is not one that the grammar uses
	 */
	@Override
	protected boolean yyParseError (int terminal)
	{
		return isUnhandledTerminal (terminal);
	}

	////////////////////////////////////////////////////////////////////////
	//
	// Lexer section
	//
	////////////////////////////////////////////////////////////////////////

	@Shortcuts (shortcuts = {
		@Shortcut (name = "nonws", pattern = "[^ \\t\\n]"),
		@Shortcut (name = "ws", pattern = "[ \\t]")
	})
	@Lex (pattern = "^'^'")
	void scanBOL ()
	{
		mark ();
		m_bol = true;
	}

	@Lexs (patterns = {
		@Lex (pattern = "'*'", token = "STAR"),
		@Lex (pattern = "'+'", token = "PLUS"),
		@Lex (pattern = "'|'", token = "OR"),
		@Lex (pattern = "'?'", token = "QUESTION"),
		@Lex (pattern = "'$'", token = "DOLLAR"),
		@Lex (pattern = "'/'", token = "SLASH"),
		@Lex (pattern = "'{+}'", token = "CCADD"),
		@Lex (pattern = "'{-}'", token = "CCMINUS"),
		@Lex (pattern = "'<<EOF>>'", token = "EOF")
	})
	void scanSymbol ()
	{
		mark ();
	}

	@Lex (pattern = "'.'", token = "DOT")
	boolean[] scanDot ()
	{
		mark ();
		return m_dotAll ? m_ccl.ALL : m_ccl.ANY;
	}

	@Lex (pattern = "'('", token = "LPAREN")
	void scanLeftParen ()
	{
		mark ();
		m_flagStack.add (new boolean[]{ m_dotAll, m_nocase });
	}

	@Lex (pattern = "')'", token = "RPAREN")
	void scanRightParen ()
	{
		mark ();
		if (!m_flagStack.isEmpty ())
		{
			boolean[] flags = m_flagStack.remove (m_flagStack.size () - 1);
			m_dotAll = flags[0];
			m_nocase = flags[1];
		}
	}

	/**
	 * The start of a group with flags, such as (?i:, (?s-i: or just (?:.
	 *
	 * @return	whether the group ignores case, or null if it is the same as
	 *			outside the group.
	 */
	@Lex (pattern = "'(?'[is]*('-'[is]*)?':'", token = "LFLAGS")
	Boolean scanFlagsStart ()
	{
		mark ();
		m_flagStack.add (new boolean[]{ m_dotAll, m_nocase });

		Boolean nocase = null;
		Boolean on = Boolean.TRUE;
		for (char ch : yyText ().toCharArray ())
		{
			if (ch == '-')
			{
				on = Boolean.FALSE;
			}
			else if (ch == 'i')
			{
				nocase = on;
				m_nocase = on;
			}
			else if (ch == 's')
			{
				m_dotAll = on;
			}
		}
		return nocase;
	}

	@Lex (pattern = "'(?#'([^)]|[\\ud800-\\udfff])*')'")
	void scanComment ()
	{
		mark ();
		// a ^ after the comment still means the beginning of a line
		setBOL (isBOL ());
	}

	@Lex (pattern = "'(?<'[a-zA-Z][a-zA-Z0-9]*'>'", token = "LGROUP")
	String scanGroupStart ()
	{
		mark ();
		m_flagStack.add (new boolean[]{ m_dotAll, m_nocase });
		String text = yyText ();
		return text.substring (3, text.length () - 1);    // remove (?< and >
	}

	@Lex (pattern = "'(?<'[a-zA-Z0-9_$][^>]*'>'")
	void scanBadGroupName ()
	{
		mark ();
		String text = yyText ();
		throw new LexerException (m_lineNumber, m_input, "invalid group name " + text.substring (3, text.length () - 1)
								  + ".  A name is a letter followed by letters and digits");
	}

	// Other groups that start with (?.  A DFA cannot match most of them.
	@Lexs (patterns = {
		@Lex (pattern = "'(?'"),
		@Lex (pattern = "'(?'(.|\\n)"),
		// . does not match half of a character above U+FFFF
		@Lex (pattern = "'(?'[\\ud800-\\udfff]"),
		@Lex (pattern = "'(?<'[=!]"),
		@Lex (pattern = "'(?P<'"),
		@Lex (pattern = "'(?'[a-zA-Z\\-]+[:)]")
	})
	void scanUnsupportedGroup ()
	{
		mark ();
		String text = yyText ();
		String msg = text + " is not supported";
		if (text.startsWith ("(?#"))
		{
			msg = "the comment (?# has no closing )";
		}
		else if (text.equals ("(?="))
		{
			msg = "lookahead, (?=r), is not supported.  Use trailing context, r/s, at the end of the pattern";
		}
		else if (text.equals ("(?!"))
		{
			msg = "negative lookahead, (?!r), is not supported";
		}
		else if (text.equals ("(?<=") || text.equals ("(?<!"))
		{
			msg = "lookbehind, " + text + "r), is not supported";
		}
		else if (text.equals ("(?>"))
		{
			msg = "atomic groups, (?>r), are not supported";
		}
		else if (text.equals ("(?("))
		{
			msg = "conditional patterns, (?(...)r|s), are not supported";
		}
		else if (text.equals ("(?R)"))
		{
			msg = "recursion, (?R), is not supported";
		}
		else if (text.equals ("(?<") || text.equals ("(?P<"))
		{
			msg = "invalid named group.  Write (?<name>r), where the name is a letter followed by letters and digits";
		}
		else if (text.matches ("[(][?][is-]+[)]"))
		{
			msg = text + " is not supported.  Write " + text.substring (0, text.length () - 1) + ":r) to set flags for r";
		}
		else if (text.endsWith (":"))
		{
			msg = "unknown flag in " + text + "r).  The flags are i and s";
		}
		throw new LexerException (m_lineNumber, m_input, msg);
	}

	@Lex (pattern = "'['")
	void scanCCLStart ()
	{
		mark ();
		begin ("CCLSTATE");
		m_cclStart = m_tokenStart;
		if (m_cclBuffer == null)
			m_cclBuffer = new StringBuffer ();
		else
			m_cclBuffer.setLength (0);
		m_cclBuffer.append ('[');
	}

	@Lex (pattern = "'\\\\'([0-9]{1,3})", token = "CHAR", state = "INITIAL, SQUOTE, DQUOTE")
	Integer scanOct ()
	{
		mark ();
		return checkChar (CCL.parseOct (yyText (), m_lineNumber, m_input), yyText ());
	}

	@Lex (pattern = "'\\\\x'[a-fA-F0-9]{1,2}", token = "CHAR", state = "INITIAL, SQUOTE, DQUOTE")
	Integer scanHex ()
	{
		mark ();
		return Integer.parseInt (yyText ().substring (2), 16);
	}

	@Lex (pattern = "'\\\\u'[a-fA-F0-9]{4}", token = "CHAR", state = "INITIAL, SQUOTE, DQUOTE")
	Integer scanUnicode ()
	{
		mark ();
		return checkChar (Integer.parseInt (yyText ().substring (2), 16), yyText ());
	}

	// a surrogate pair as two escapes is one character
	@Lex (pattern = "'\\\\u'[dD][89abAB][a-fA-F0-9]{2}'\\\\u'[dD][c-fC-F][a-fA-F0-9]{2}", token = "CHAR", state = "INITIAL, SQUOTE, DQUOTE")
	Integer scanUnicodePair ()
	{
		mark ();
		String text = yyText ();
		char high = (char)Integer.parseInt (text.substring (2, 6), 16);
		char low = (char)Integer.parseInt (text.substring (8), 16);
		return checkChar (Character.toCodePoint (high, low), text);
	}

	@Lex (pattern = "'\\\\u{'[a-fA-F0-9]{1,6}'}'", token = "CHAR", state = "INITIAL, SQUOTE, DQUOTE")
	Integer scanCodePoint ()
	{
		mark ();
		String text = yyText ();
		return checkChar (Integer.parseInt (text.substring (3, text.length () - 1), 16), text);
	}

	// A character above U+FFFF, or half of one, which . does not match.  It can
	// have a backslash before it.
	@Lex (pattern = "'\\\\'?([\\ud800-\\udbff][\\udc00-\\udfff]|[\\ud800-\\udfff])", token = "CHAR", state = "INITIAL, SQUOTE, DQUOTE")
	Integer scanSupplementary ()
	{
		mark ();
		String text = yyText ();
		return checkChar (text.codePointBefore (text.length ()), text);
	}

	// Invalid cases for escape characters
	@Lexs (patterns = {
		@Lex (pattern = "'\\\\x'", state = "INITIAL, SQUOTE, DQUOTE", token = "error"),
		@Lex (pattern = "'\\\\u'", state = "INITIAL, SQUOTE, DQUOTE", token = "error")
	})
	void scanEscapeError ()
	{
		mark ();
		throw new LexerException (m_lineNumber, m_input, "invalid escape sequence " + yyText ());
	}

	// not in quotes, where every token is a single character
	@Lex (pattern = "'\\\\'[dDsSwW]", token = "CHARCLASS")
	boolean[] scanEscapeClass ()
	{
		mark ();
		return m_ccl.getEscapeClass (yyText (), m_nocase);
	}

	@Lex (pattern = "'\\\\'.", token = "CHAR", state = "INITIAL, SQUOTE, DQUOTE")
	Integer scanEscape ()
	{
		mark ();
		CCL.checkEscape (yyText (), m_lineNumber, m_input);
		return checkChar (CCL.esc (yyText (), new int[1]), yyText ());
	}

	// This is the case where escape character is the last character in the pattern
	@Lex (pattern = "'\\\\'", state = "INITIAL, SQUOTE, DQUOTE", token = "error")
	void scanEscapeError2 ()
	{
		mark ();
		throw new LexerException (m_lineNumber, m_input, "invalid escape sequence " + yyText ());
	}

	@Lex (pattern = "'{'[a-zA-Z_][a-zA-Z0-9_]*'}'")
	void scanShortCut ()
	{
		mark ();
		String name = yyText ();
		name = name.substring (1, name.length () - 1);
		ShortcutDoc shortcut = m_lexer.getDocument ().getLexer ().getShortcut (name);
		if (shortcut == null)
		{
			throw new UnknownNameException (m_lineNumber, name);
		}
		// Drop the shortcuts whose text has been fully read.
		while (m_shortcuts.size () > yyInputStackSize ())
		{
			m_shortcuts.remove (m_shortcuts.size () - 1);
		}
		if (m_shortcuts.contains (name))
		{
			throw new LexerException (m_lineNumber, m_input, "Shortcut " + name + " refers to itself");
		}
		// Shortcuts that use others many times can make a pattern endless in
		// practice.
		if (++m_expansions > MAX_EXPANSIONS)
		{
			throw new LexerException (m_lineNumber, m_input, "Shortcut " + name + " refers to itself, or is used too many times");
		}
		m_shortcuts.add (name);
		m_shortcutStart = m_tokenStart;
		String text = "(" + shortcut.getPattern () + ")";
		m_shortcutLeft += text.length ();
		yyPushInput (new StringReader (text));
	}

	@Lex (pattern = "'{'{ws}*([0-9]+){ws}*'}'", token = "REPEAT")
	Repeat scanRepeat ()
	{
		mark ();
		String text = yyText ();
		int count = parseCount (text.substring (1, text.length () - 1));
		return new Repeat (count, count);
	}

	@Lex (pattern = "'{'{ws}*,{ws}*([0-9]+){ws}*'}'", token = "REPEAT")
	Repeat scanRepeat2 ()
	{
		mark ();
		String text = yyText ();
		text = text.substring (1, text.length () - 1).trim ();    // remove { }
		text = text.substring (1);    // remove ,
		int count = parseCount (text);
		return new Repeat (0, count);
	}

	@Lex (pattern = "'{'{ws}*([0-9]+){ws}*','{ws}*'}'", token = "REPEAT")
	Repeat scanRepeat3 ()
	{
		mark ();
		String text = yyText ();
		text = text.substring (1, text.length () - 1).trim ();    // remove { }
		text = text.substring (0, text.length () - 1);    // remove ,
		int count = parseCount (text);
		return new Repeat (count, Integer.MAX_VALUE);
	}

	@Lex (pattern = "'{'{ws}*([0-9]+){ws}*','{ws}*([0-9]+){ws}*'}'", token = "REPEAT")
	Repeat scanRepeat4 ()
	{
		mark ();
		String text = yyText ();
		text = text.substring (1, text.length () - 1).trim ();    // remove { }
		String[] texts = text.split (",");
		int min = parseCount (texts[0]);
		int max = parseCount (texts[1]);
		if (min > max)
		{
			throw new LexerException (m_lineNumber, m_input, yyText () + " has a minimum above its maximum");
		}
		return new Repeat (min, max);
	}

	@Lex (pattern = "'{'", token = "error")
	void scanRepeatError ()
	{
		mark ();
		throw new LexerException (m_lineNumber, m_input, "Unexpected { character");
	}

	@Lex (pattern = "[\']", token = "LQUOTE")
	void scanSQStringStart ()
	{
		mark ();
		begin ("SQUOTE");
	}

	@Lex (pattern = "[\"]", token = "LQUOTE")
	void scanDQStringStart ()
	{
		mark ();
		begin ("DQUOTE");
	}

	@Lex (pattern = ".|\\n", token = "CHAR")
	Integer scanChar ()
	{
		mark ();
		// a ^ after a new line in the pattern is a character
		setBOL (false);
		return checkChar (yyText ().charAt (0), yyText ());
	}

	@Lex (pattern = "<<EOF>>")
	int scanEof ()
	{
		mark ();
		return 0;
	}

	////////////////////////////////////////////////////////////////////////
	// CCL
	////////////////////////////////////////////////////////////////////////
	@Lex (pattern = "']'", state = "CCLSTATE", token = "CHARCLASS")
	boolean[] scanCCLEnd () throws IOException
	{
		mark ();
		begin ("INITIAL");
		m_cclBuffer.append (']');
		boolean[] cclSet = m_cclParser.parse (m_cclBuffer.toString (), m_lineNumber, m_nocase);
		m_cclBuffer.setLength (0);
		return cclSet;
	}

	@Lex (pattern = "'['", state = "CCLSTATE")
	void scanCCLError ()
	{
		mark ();
		throw new LexerException (m_lineNumber, m_input, "Unexpected [ character");
	}

	@Lexs (patterns = {
		@Lex (pattern = "\\\\.", state = "CCLSTATE"),
		@Lex (pattern = "[^\\\\\\r\\n\\[\\]]+", state = "CCLSTATE"),
		// . and [^...] do not match half of a character above U+FFFF
		@Lex (pattern = "'\\\\'?[\\ud800-\\udfff]", state = "CCLSTATE"),
		@Lex (pattern = "'[:'('^'?)([a-zA-Z]+)':]'", state = "CCLSTATE")
	})
	void scanCCLText ()
	{
		mark ();
		m_cclBuffer.append (yyText ());
	}

	@Lex (pattern = ".|\\n", state = "CCLSTATE")
	void scanInvalidCCLText ()
	{
		mark ();
		String str = yyText ();
		if (str.equals ("\n") || str.equals ("\r"))
			str = "new line";
		throw new LexerException (m_lineNumber, m_input, "Unexpected " + str + " in CCL");
	}

	////////////////////////////////////////////////////////////////////////
	// QUOTE
	////////////////////////////////////////////////////////////////////////

	@Lexs (patterns = {
		@Lex (pattern = "[']", state = "SQUOTE", token = "RQUOTE"),
		@Lex (pattern = "[\"]", state = "DQUOTE", token = "RQUOTE")
	})
	void scanQuoteEnd ()
	{
		mark ();
		begin ("INITIAL");
	}

	@Lex (pattern = ".|\\n", state = "SQUOTE, DQUOTE", token = "CHAR")
	Integer scanQuoteChar ()
	{
		mark ();
		return checkChar (yyText ().charAt (0), yyText ());
	}

	@Lex (pattern = "<<EOF>>", state = "CCLSTATE, SQUOTE, DQUOTE", token = "error")
	void scanEofError () throws IOException
	{
		mark ();
		throw new LexerException (m_lineNumber, m_input, "Unexpected end of input");
	}

	////////////////////////////////////////////////////////////////////////
	//
	// Parser section
	//
	////////////////////////////////////////////////////////////////////////

	@Rule (lhs = "Start", rhs = "LexerPattern", args = "1")
	int parseStart (LexerPattern lexerPattern)
	{
		m_pattern = lexerPattern;
		return 0;
	}

	@Rule (lhs = "LexerPattern", rhs = "Patterns", args = "1")
	LexerPattern parseLexerPattern (ChainPattern pattern)
	{
		return new LexerPattern (pattern, null, m_bol, false);
	}

	@Rule (lhs = "LexerPattern", rhs = "Patterns DOLLAR", args = "1")
	LexerPattern parseLexerPatternEol (ChainPattern pattern)
	{
		return new LexerPattern (pattern, null, m_bol, true);
	}

	@Rule (lhs = "LexerPattern", rhs = "Patterns SLASH Patterns", args = "1 3")
	LexerPattern parseLexerPattern (ChainPattern pattern, ChainPattern trailPattern)
	{
		validateLexerPattern (pattern, trailPattern);
		return new LexerPattern (pattern, trailPattern, m_bol, false);
	}

	@Rule (lhs = "LexerPattern", rhs = "Patterns SLASH Patterns DOLLAR", args = "1 3")
	LexerPattern parseLexerPatternEol (ChainPattern pattern, ChainPattern trailPattern)
	{
		validateLexerPattern (pattern, trailPattern);
		return new LexerPattern (pattern, trailPattern, m_bol, true);
	}

	@Rule (lhs = "LexerPattern", rhs = "EOF")
	LexerPattern parseEOFLexerPattern ()
	{
		ChainPattern pattern = new ChainPattern (new EOFPattern ());
		return new LexerPattern (pattern, null, m_bol, false);
	}

	@Rule (lhs = "LexerPattern", rhs = "Patterns EOF", args = "1")
	LexerPattern parseEOFLexerPattern (ChainPattern pattern)
	{
		pattern.addPattern (new EOFPattern ());
		return new LexerPattern (pattern, null, m_bol, false);
	}

	@Rule (lhs = "LexerPattern", rhs = "Patterns SLASH EOF", args = "1")
	LexerPattern parseEOFTrailLexerPattern (ChainPattern pattern)
	{
		ChainPattern trailPattern = new ChainPattern (new EOFPattern ());
		return new LexerPattern (pattern, trailPattern, m_bol, false);
	}

	@Rule (lhs = "Patterns", rhs = "Pattern", args = "1")
	ChainPattern parsePatterns (Pattern pattern)
	{
		return new ChainPattern (pattern);
	}

	@Rule (lhs = "Patterns", rhs = "Patterns Pattern", args = "1 2")
	ChainPattern parsePatterns (ChainPattern patterns, Pattern pattern)
	{
		patterns.addPattern (pattern);
		return patterns;
	}

	@Rule (lhs = "Patterns", rhs = "Patterns OR Patterns", args = "1 3")
	ChainPattern parseOrPattern (ChainPattern p1, ChainPattern p2)
	{
		return OrPattern.getOrPattern (m_ccl, p1, p2);
	}

	@Rule (lhs = "Pattern", rhs = "LPAREN Patterns RPAREN", args = "2")
	ChainPattern parseParenPattern (ChainPattern pattern)
	{
		return pattern;
	}

	@Rule (lhs = "Pattern", rhs = "LGROUP Patterns RPAREN", args = "1 2")
	Pattern parseGroupPattern (String name, ChainPattern pattern)
	{
		return new GroupPattern (name, pattern);
	}

	@Rule (lhs = "Pattern", rhs = "LFLAGS Patterns RPAREN", args = "1 2")
	Pattern parseFlagsPattern (Boolean nocase, ChainPattern pattern)
	{
		return nocase == null ? pattern : new NocasePattern (pattern, nocase);
	}

	@Rule (lhs = "Pattern", rhs = "LQUOTE Patterns RQUOTE", args = "2")
	ChainPattern parseQuotePattern (Pattern pattern)
	{
		return new ChainPattern (pattern);
	}

	@Rule (lhs = "Pattern", rhs = "CHAR", args = "1")
	Pattern parseCharPattern (Integer ch)
	{
		return new CharPattern (ch);
	}

	@Rule (lhs = "Pattern", rhs = "DOT", args = "1")
	Pattern parseDotPattern (boolean[] ccl)
	{
		return new CCLPattern (ccl);
	}

	@Rule (lhs = "Pattern", rhs = "Pattern STAR", args = "1")
	Pattern parseStarPattern (Pattern pattern)
	{
		return new StarPattern (pattern);
	}

	@Rule (lhs = "Pattern", rhs = "Pattern PLUS", args = "1")
	Pattern parsePlusPattern (Pattern pattern)
	{
		return new PlusPattern (pattern);
	}

	@Rule (lhs = "Pattern", rhs = "Pattern QUESTION", args = "1")
	Pattern parseQuestionPattern (Pattern pattern)
	{
		return new QuestionPattern (pattern);
	}

	@Rule (lhs = "Pattern", rhs = "Pattern REPEAT", args = "1 2")
	Pattern parseRepeatPattern (Pattern pattern, Repeat repeat)
	{
		return new RepeatPattern (pattern, repeat);
	}

	@Rule (lhs = "Pattern", rhs = "CharGroup", args = "1")
	Pattern parseCCLPattern (boolean[] charGroup)
	{
		return new CCLPattern (charGroup);
	}

	@Rule (lhs = "CharGroup", rhs = "CHARCLASS", args = "1")
	boolean[] parseCharGroup (boolean[] ccl)
	{
		return ccl;
	}

	@Rule (lhs = "CharGroup", rhs = "CharGroup CCMINUS CharGroup", args = "1 3")
	boolean[] parseCharGroupMinus (boolean[] ccl1, boolean[] ccl2)
	{
		return CCL.subtract (ccl1, ccl2);
	}

	@Rule (lhs = "CharGroup", rhs = "CharGroup CCADD CharGroup", args = "1 3")
	boolean[] parseCharGroupMerge (boolean[] ccl1, boolean[] ccl2)
	{
		return CCL.merge (ccl1, ccl2);
	}
}
