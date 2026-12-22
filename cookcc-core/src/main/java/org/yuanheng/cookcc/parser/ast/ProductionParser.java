/*
 * Copyright (c) 2017-2026, Heng Yuan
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
package org.yuanheng.cookcc.parser.ast;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;

import org.yuanheng.cookcc.*;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.lexer.CCL;
import org.yuanheng.cookcc.util.TerminalUtils;

/**
 * This class scans a production and generates any internal generated
 * rules if necessary.
 *
 * @author	Heng Yuan
 */
// unicode: the scanner reads the rule's characters, not platform-encoded bytes
@CookCCOption (unicode = true)
public class ProductionParser extends ProductionScanner
{
	@CookCCToken
	static enum Token
	{
		SYMBOL,
		LPAREN,
		RPAREN,
		@TokenGroup (type = TokenType.LEFT)
		OR,
		@TokenGroup (type = TokenType.LEFT)
		QUESTION,
		STAR,
		PLUS
	}

	private SymbolLibrary m_lib;
	private long m_lineNumber;
	private String m_text;
	private ArrayList<Symbol> m_rule;
	private boolean m_parentheses;

	public ArrayList<Symbol> parse (SymbolLibrary lib, long lineNumber, String rule) throws IOException
	{
		m_rule = null;
		m_parentheses = false;
		reset ();

		m_lib = lib;
		m_lineNumber = lineNumber;
		m_text = rule;

		setInput (new StringReader (rule));
		yyParse ();

		return m_rule;
	}

	/**
	 * Check if the last rule that was parsed has parentheses.  Its text is
	 * then not the same as the names of its symbols.
	 *
	 * @return	true if the rule has parentheses
	 */
	public boolean hasParentheses ()
	{
		return m_parentheses;
	}

	////////////////////////////////////////////////////////////////////////
	//
	// Lexer section
	//
	////////////////////////////////////////////////////////////////////////

	@Lexs (patterns = {
		@Lex (pattern = "'|'", token = "OR"),
		@Lex (pattern = "'('", token = "LPAREN"),
		@Lex (pattern = "')'", token = "RPAREN"),
		@Lex (pattern = "'?'", token = "QUESTION"),
		@Lex (pattern = "'*'", token = "STAR"),
		@Lex (pattern = "'+'", token = "PLUS")
	})
	void scanOperator ()
	{
	}

	@Lex (pattern = "[a-zA-Z_][a-zA-Z_0-9]*", token = "SYMBOL")
	Symbol scanSymbol ()
	{
		return m_lib.getSymbol (yyText ());
	}

	@Lexs (patterns = {
		@Lex (pattern = "['][^'\\\\\\r\\n][']", token = "SYMBOL"),
		@Lex (pattern = "[']\\\\.[']", token = "SYMBOL"),
		@Lex (pattern = "[']\\\\x([0-9a-fA-F]{1,2})[']", token = "SYMBOL"),
		@Lex (pattern = "[']\\\\u([0-9a-fA-F]{4})[']", token = "SYMBOL"),
		@Lex (pattern = "[']\\\\([0-9]{1,3})[']", token = "SYMBOL")
	})
	Symbol scanTerminal () throws ParserException
	{
		String terminal = yyText ();
		String str = terminal.substring (1, terminal.length () - 1);
		char ch;
		// only a single character
		if (str.length () == 1)
		{
			ch = str.charAt (0);
		}
		else
		{
			if (str.charAt (0) != '\\')
			{
				throw new ParserException (m_lineNumber, "unknown terminal: " + terminal);
			}
			try
			{
				int[] pos = new int[1];
				ch = CCL.esc (str, pos);
				if (pos[0] != str.length ())
				{
					// such as \18, since 8 is not an octal digit
					throw new IllegalArgumentException ();
				}
			}
			catch (Exception ex)
			{
				throw new ParserException (m_lineNumber, "invalid escape sequence in " + terminal);
			}
		}
		TerminalUtils.checkCharacter (m_lineNumber, terminal, ch);
		return m_lib.getSymbol (ch);
	}

	@Lex (pattern = "[ \\t\\f]+")
	void ignoreWhiteSpace ()
	{
	}

	@Lex (pattern = "\\n|\\r\\n")
	void scanNewLine ()
	{
		// 0 is an unknown line
		if (m_lineNumber > 0)
		{
			++m_lineNumber;
		}
	}

	// a character above U+FFFF is two chars; the message needs both
	@Lex (pattern = "[\\ud800-\\udbff][\\udc00-\\udfff]|.")
	void scanError () throws ParserException
	{
		throw new ParserException (m_lineNumber, "Unexpected character: " + yyText ());
	}

	@Lex (pattern = "<<EOF>>")
	int scanEof () throws ParserException
	{
		return 0;
	}

	////////////////////////////////////////////////////////////////////////
	//
	// Parser section
	//
	////////////////////////////////////////////////////////////////////////

	/**
	 * Report a syntax error in the rule.  There is no error recovery, so this
	 * is always the first error.
	 *
	 * @param	terminal
	 *			the terminal that is not expected, or 0 at the end of the rule
	 * @return	never returns
	 */
	@Override
	protected boolean yyParseError (int terminal)
	{
		// show a rule on several lines as one line
		String rule = m_text.trim ().replaceAll ("[ \\t\\f\\r]*\\n[ \\t\\f\\r\\n]*", " ");
		if (terminal == 0)
		{
			throw new ParserException (m_lineNumber, "Unexpected end of the rule: " + rule);
		}
		throw new ParserException (m_lineNumber, "Unexpected " + yyText () + " in the rule: " + rule);
	}

	@Rule (lhs = "start", rhs = "")
	void parseStart ()
	{
		m_rule = new ArrayList<Symbol> ();
	}

	@Rule (lhs = "start", rhs = "rule")
	void parseStart (ArrayList<Symbol> symbols)
	{
		m_rule = symbols;
	}

	@Rule (lhs = "start", rhs = "orRule")
	void parseStart (OrSymbol symbol)
	{
		m_rule = new ArrayList<Symbol> ();
		m_rule.add (symbol);
	}

	@Rule (lhs = "rule", rhs = "symbol")
	ArrayList<Symbol> parseRule (Symbol symbol)
	{
		ArrayList<Symbol> symbols = new ArrayList<Symbol> ();
		symbols.add (symbol);
		return symbols;
	}

	@Rule (lhs = "rule", rhs = "parenRule")
	ArrayList<Symbol> parseRule (ArrayList<Symbol> symbols)
	{
		return symbols;
	}

	@Rule (lhs = "rule", rhs = "rule symbol")
	ArrayList<Symbol> parseRule (ArrayList<Symbol> symbols, Symbol symbol)
	{
		symbols.add (symbol);
		return symbols;
	}

	@Rule (lhs = "rule", rhs = "rule parenRule")
	ArrayList<Symbol> parseRule (ArrayList<Symbol> s1, ArrayList<Symbol> s2)
	{
		// parentheses without an operator change nothing
		s1.addAll (s2);
		return s1;
	}

	@Rule (lhs = "orRule", rhs = "rule OR rule", args = "1 3")
	OrSymbol parseOr (ArrayList<Symbol> s1, ArrayList<Symbol> s2)
	{
		OrSymbol symbol = new OrSymbol (m_lib.createInternalSymbol ());
		symbol.addRule (s1.toArray (new Symbol[s1.size ()]));
		symbol.addRule (s2.toArray (new Symbol[s2.size ()]));
		return symbol;
	}

	@Rule (lhs = "orRule", rhs = "orRule OR rule", args = "1 3")
	OrSymbol parseOr (OrSymbol orSymbol, ArrayList<Symbol> s2)
	{
		orSymbol.addRule (s2.toArray (new Symbol[s2.size ()]));
		return orSymbol;
	}

	@Rule (lhs = "parenRule", rhs = "LPAREN rule RPAREN", args = "2")
	ArrayList<Symbol> parseParenRule (ArrayList<Symbol> symbols)
	{
		m_parentheses = true;
		return symbols;
	}

	@Rule (lhs = "parenRule", rhs = "LPAREN orRule RPAREN", args = "2")
	ArrayList<Symbol> parseParenRule (Symbol orSymbol)
	{
		m_parentheses = true;
		ArrayList<Symbol> symbols = new ArrayList<Symbol> ();
		symbols.add (orSymbol);
		return symbols;
	}

	@Rule (lhs = "symbol", rhs = "SYMBOL")
	Symbol parseSymbol (Symbol symbol)
	{
		return symbol;
	}

	@Rule (lhs = "symbol", rhs = "SYMBOL PLUS", args = "1")
	Symbol parsePlus (Symbol symbol)
	{
		return new PlusSymbol (m_lib.createInternalSymbol (), new Symbol[]{ symbol });
	}

	@Rule (lhs = "symbol", rhs = "parenRule PLUS", args = "1")
	Symbol parsePlus (ArrayList<Symbol> symbols)
	{
		return new PlusSymbol (m_lib.createInternalSymbol (), symbols.toArray (new Symbol[symbols.size ()]));
	}

	@Rule (lhs = "symbol", rhs = "SYMBOL STAR", args = "1")
	Symbol parseStar (Symbol symbol)
	{
		return new StarSymbol (m_lib.createInternalSymbol (), new Symbol[]{ symbol });
	}

	@Rule (lhs = "symbol", rhs = "parenRule STAR", args = "1")
	Symbol parseStar (ArrayList<Symbol> symbols)
	{
		return new StarSymbol (m_lib.createInternalSymbol (), symbols.toArray (new Symbol[symbols.size ()]));
	}

	@Rule (lhs = "symbol", rhs = "SYMBOL QUESTION", args = "1")
	Symbol parseQuestion (Symbol symbol)
	{
		return new QSymbol (m_lib.createInternalSymbol (), new Symbol[]{ symbol });
	}

	@Rule (lhs = "symbol", rhs = "parenRule QUESTION", args = "1")
	Symbol parseQuestion (ArrayList<Symbol> symbols)
	{
		return new QSymbol (m_lib.createInternalSymbol (), symbols.toArray (new Symbol[symbols.size ()]));
	}
}
