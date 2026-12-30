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
package org.yuanheng.cookcc.input.yacc;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CoderResult;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import org.yuanheng.cookcc.*;
import org.yuanheng.cookcc.doc.*;
import org.yuanheng.cookcc.exception.FatalErrorException;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.util.TokenNames;

/**
 * @author Heng Yuan
 */
// unicode: the lexer reads characters, decoded as UTF-8, not platform-encoded bytes
@CookCCOption (lexerTable = "ecs", parserTable = "ecs", unicode = true)
public class YaccParser extends YaccLexer
{
	@CookCCToken
	static enum Token
	{
		TOKENTYPE, TYPE, TYPEINFO, TOKEN, START, IGNORE, CAPTURE, SEPARATOR, PREC, PARTIAL_ACTION, ACTION_CODE
	}

	private final Document m_doc = new Document ();
	private final ParserDoc m_parser = new ParserDoc ();
	private final TokensDoc m_plainTokens = new TokensDoc ();

	private int m_lineNum = 1;        // starts with line number 1

	private int m_braceLevel = 0;

	private StringBuffer m_currentBuffer;

	private StringBuffer m_section3Code;

	// the last token in a token declaration, or null outside of one or before
	// the first token
	private String m_lastToken;
	private boolean m_inDeclaration;
	// the readable names in the current token declaration, by token
	private final Map<String, String> m_names = new LinkedHashMap<String, String> ();

	private String m_ignoreList;
	private long m_ignoreLineNum;
	private String m_captureList;
	private long m_captureLineNum;
	// the line of the last type tag such as <Integer>, for the type declaration
	// that uses it.  A tag is on one line, and the rule that uses it is reduced
	// before the next tag is read.
	private long m_typeLineNum;

	private YaccParser ()
	{
		m_doc.setParser (m_parser);
		m_doc.addTokens (m_plainTokens);
	}

	////////////////////////////////////////////////////////////////
	//
	// Lexer
	//
	////////////////////////////////////////////////////////////////

	@Shortcuts (shortcuts = {
		@Shortcut (name = "WS", pattern = "[ \\t\\f\\v]+"),
		@Shortcut (name = "OPTWS", pattern = "[ \\t\\f\\v]*"),
		@Shortcut (name = "NL", pattern = "\\r?\\n"),
		@Shortcut (name = "NAME", pattern = "[a-zA-Z_][a-zA-Z_0-9]*"),
		@Shortcut (name = "ESC", pattern = "[\\\\](.|(u[a-fA-F0-9]{4})|([0-9]{1,3})|(x[a-fA-F0-9]{1,2}))")
	})

	@Lex (pattern = "{WS}", state = "INITIAL, UNKNOWN, SECTION2")
	void ignoreWhiteSpace ()
	{
	}

	@Lex (pattern = "'//'.*", state = "INITIAL, UNKNOWN, UNKNOWNBRACE, SECTION2, ACTION")
	void lineComment ()
	{
		if (m_currentBuffer != null)
			m_currentBuffer.append (yyText ());
	}

	@Lex (pattern = "{NL}", state = "INITIAL, UNKNOWN, UNKNOWNBRACE, SECTION2, BLOCKCOMMENT, CODEINCLUDE, ACTION, TYPETAG, TYPETAGNESTED")
	void newLine ()
	{
		if (m_currentBuffer != null)
			m_currentBuffer.append (yyText ());
		++m_lineNum;
	}

	////////////// block comment //////////////////////////////////////////////////

	@Lex (pattern = "'/*'", state = "INITIAL, UNKNOWN, UNKNOWNBRACE, SECTION2, ACTION")
	void blockCommentStart ()
	{
		if (m_currentBuffer != null)
			m_currentBuffer.append (yyText ());
		yyPushLexerState ("BLOCKCOMMENT");
	}

	@Lex (pattern = "'*/'", state = "BLOCKCOMMENT")
	void blockCommentEnd ()
	{
		if (m_currentBuffer != null)
			m_currentBuffer.append (yyText ());
		yyPopLexerState ();
	}

	@Lexs (patterns = {
		@Lex (pattern = "[^*/\\n]+", state = "BLOCKCOMMENT"),
		@Lex (pattern = ".", state = "BLOCKCOMMENT")
	})
	void blockCommentContent ()
	{
		if (m_currentBuffer != null)
			m_currentBuffer.append (yyText ());
	}

	@Lex (pattern = "<<EOF>>", state = "BLOCKCOMMENT")
	void blockCommentEof ()
	{
		error ("unclosed block comment");
	}

	////////////// code include //////////////////////////////////////////////////

	@Lex (pattern = "'%{'", state = "INITIAL")
	void codeIncludeStart ()
	{
		m_currentBuffer = new StringBuffer ();
		begin ("CODEINCLUDE");
	}

	@Lex (pattern = "'%}'", state = "CODEINCLUDE")
	void codeIncludeEnd ()
	{
		String str = m_doc.getCode ().get ("fileheader");
		if (str == null)
			str = m_currentBuffer.toString ();
		else
			str += m_currentBuffer.toString ();
		m_doc.getCode ().put ("fileheader", str);
		m_currentBuffer = null;
		begin ("INITIAL");
	}

	@Lexs (patterns = {
		@Lex (pattern = "[^%{\\n]+", state = "CODEINCLUDE"),
		@Lex (pattern = ".", state = "CODEINCLUDE")
	})
	void codeIncludeContent ()
	{
		if (m_currentBuffer != null)
			m_currentBuffer.append (yyText ());
	}

	@Lex (pattern = "<<EOF>>", state = "CODEINCLUDE")
	void codeIncludeEof ()
	{
		error ("unclosed code include.");
	}

	@Lex (pattern = "'{'", state = "SECTION2, ACTION")
	void actionLB ()
	{
		++m_braceLevel;
		if (m_braceLevel == 1)
		{
			m_currentBuffer = new StringBuffer ();
			begin ("ACTION");
		}
		else
			m_currentBuffer.append (yyText ());
	}

	/**
	 * This is a slightly complicated situation.  Since CookCC only allows
	 * a single type (either turn a value or do not return a value) for a
	 * lexer function, we will just have to use a hack.
	 * <p>
	 * We will just directly return the value (since our code does not need
	 * to be compiled to pass through the annotation processor correctly).
	 *
	 * @return token
	 */
	@Lex (pattern = "'}'", state = "ACTION")
	int actionRB ()
	{
		--m_braceLevel;
		if (m_braceLevel == 0)
		{
			begin ("SECTION2");
			String action = m_currentBuffer.toString ();
			m_currentBuffer = null;
			yySetValue (action);
			return ACTION_CODE;
		}
		else
		{
			m_currentBuffer.append (yyText ());
			return PARTIAL_ACTION;
		}
	}

	/**
	 * String and character literals in an action are copied as they are,
	 * so that a brace or a comment marker inside one does not end the
	 * action or start a comment.  A literal that is not closed on the same
	 * line is left to the patterns below, one character at a time.  So is a
	 * text block that is not closed.
	 */
	@Lexs (patterns = {
		@Lex (pattern = "[\"]([^\"\\\\\\n]|[\\\\].)*[\"]", state = "ACTION"),
		@Lex (pattern = "[']([^'\\\\\\n]|[\\\\].)*[']", state = "ACTION"),
		@Lex (pattern = "[^\"'/*{}\\n]+", state = "ACTION"),
		@Lex (pattern = ".", state = "ACTION")
	})
	void actionContent ()
	{
		m_currentBuffer.append (yyText ());
	}

	/**
	 * A text block of Java 15, which can have new lines and quotes.
	 */
	@Lex (pattern = "[\"]{3}[ \\t\\f]*\\r?\\n([\"]{0,2}([^\"\\\\]|[\\\\](.|\\n)))*[\"]{3}", state = "ACTION")
	void actionTextBlock ()
	{
		String text = yyText ();
		for (int i = text.indexOf ('\n'); i >= 0; i = text.indexOf ('\n', i + 1))
		{
			++m_lineNum;
		}
		m_currentBuffer.append (text);
	}

	@Lex (pattern = "<<EOF>>", state = "ACTION")
	void actionEof ()
	{
		error ("unclosed action code.");
	}

	////////////// INITIAL STATE //////////////////////////////////////////////////

	@Lex (pattern = "'%%'", token = "SEPARATOR", state = "INITIAL")
	void startSection2 ()
	{
		begin ("SECTION2");
	}

	@Lexs (patterns = {
		@Lex (pattern = "{OPTWS}%token", token = "TOKENTYPE", state = "INITIAL"),
		@Lex (pattern = "{OPTWS}%left", token = "TOKENTYPE", state = "INITIAL"),
		@Lex (pattern = "{OPTWS}%right", token = "TOKENTYPE", state = "INITIAL"),
		@Lex (pattern = "{OPTWS}%nonassoc", token = "TOKENTYPE", state = "INITIAL")
	})
	String scanTokenDirective () throws IOException
	{
		m_inDeclaration = true;
		m_lastToken = null;
		String text = yyText ();
		return text.substring (text.indexOf ('%'));
	}

	@Lexs (patterns = {
		@Lex (pattern = "{OPTWS}%start", token = "START", state = "INITIAL"),
		@Lex (pattern = "{OPTWS}%type", token = "TYPE", state = "INITIAL"),
		@Lex (pattern = "{OPTWS}%ignore", token = "IGNORE", state = "INITIAL"),
		@Lex (pattern = "{OPTWS}%capture", token = "CAPTURE", state = "INITIAL")
	})
	Integer scanDirective ()
	{
		m_inDeclaration = false;
		return m_lineNum;
	}

	@Lex (pattern = "[\"]([^\"\\\\\\n]|\\\\.)*[\"]", state = "INITIAL")
	void scanTokenName ()
	{
		String text = yyText ();
		if (!m_inDeclaration)
		{
			error ("token name " + text + " is only allowed in %token, %left, %right and %nonassoc.");
		}
		if (m_lastToken == null)
		{
			error ("no token before token name " + text + ".");
		}
		if (m_names.containsKey (m_lastToken))
		{
			error ("token " + m_lastToken + " has two names.");
		}
		try
		{
			m_names.put (m_lastToken, TokenNames.unquote (text));
		}
		catch (IllegalArgumentException ex)
		{
			error (ex.getMessage () + ".");
		}
	}

	@Lex (pattern = "[\"]([^\"\\\\\\n]|\\\\.)*", state = "INITIAL")
	void unclosedTokenName ()
	{
		error ("missing \" at the end of token name " + yyText ());
	}

	////////////// type info //////////////////////////////////////////////////

	/**
	 * Starts a type such as {@code <java.util.List<String>>}.  The type may
	 * hold nested angle brackets: the TYPETAG state is the outermost level,
	 * and each nested level pushes a TYPETAGNESTED state, so the type ends at
	 * the {@code >} that matches the first {@code <}.
	 */
	@Lex (pattern = "[<]", state = "INITIAL")
	void typeInfoStart ()
	{
		m_currentBuffer = new StringBuffer ();
		begin ("TYPETAG");
	}

	@Lex (pattern = "[<]", state = "TYPETAG, TYPETAGNESTED")
	void typeInfoNestedStart ()
	{
		m_currentBuffer.append (yyText ());
		yyPushLexerState ("TYPETAGNESTED");
	}

	@Lex (pattern = "[>]", state = "TYPETAGNESTED")
	void typeInfoNestedEnd ()
	{
		m_currentBuffer.append (yyText ());
		yyPopLexerState ();
	}

	@Lex (pattern = "[>]", token = "TYPEINFO", state = "TYPETAG")
	String typeInfoEnd ()
	{
		String type = m_currentBuffer.toString ();
		m_currentBuffer = null;
		m_typeLineNum = m_lineNum;
		begin ("INITIAL");
		return type;
	}

	@Lex (pattern = "[^<>\\n]+", state = "TYPETAG, TYPETAGNESTED")
	void typeInfoContent ()
	{
		m_currentBuffer.append (yyText ());
	}

	@Lex (pattern = "<<EOF>>", state = "TYPETAG, TYPETAGNESTED")
	void typeInfoEof ()
	{
		error ("unclosed type.");
	}

	// bison has names such as %token-table
	@Lex (pattern = "^{OPTWS}%{NAME}(-{NAME})*")
	void unknownDirective ()
	{
		warn ("unknown directive: " + yyText ().trim ());
		m_inDeclaration = false;
		begin ("UNKNOWN");
	}

	/**
	 * A % inside braces is an operator, not the start of a directive.
	 */
	@Lex (pattern = "[{]", state = "UNKNOWN, UNKNOWNBRACE")
	void ignoreBraceStart ()
	{
		yyPushLexerState ("UNKNOWNBRACE");
	}

	@Lex (pattern = "[}]", state = "UNKNOWNBRACE")
	void ignoreBraceEnd ()
	{
		yyPopLexerState ();
	}

	@Lex (pattern = "<<EOF>>", state = "UNKNOWNBRACE")
	void ignoreBraceEof ()
	{
		error ("unclosed { in the arguments of an unknown directive.");
	}

	/**
	 * The arguments of an unknown directive are ignored too.  They would be
	 * read as the tokens of the directive before it.
	 */
	@Lexs (patterns = {
		@Lex (pattern = "[\"]([^\"\\\\\\n]|\\\\.)*[\"]", state = "UNKNOWN, UNKNOWNBRACE"),
		@Lex (pattern = "[']([^'\\\\\\n]|\\\\.)*[']", state = "UNKNOWN, UNKNOWNBRACE"),
		@Lex (pattern = "[^ \\t\\r\\n\"'/%{}]+", state = "UNKNOWN, UNKNOWNBRACE"),
		@Lex (pattern = ".", state = "UNKNOWN, UNKNOWNBRACE")
	})
	void ignoreArguments ()
	{
	}

	@Lex (pattern = "{OPTWS}%[a-zA-Z_{%]", state = "UNKNOWN")
	void endArguments ()
	{
		yyLess (0);
		begin ("INITIAL");
	}

	@Lex (pattern = "{OPTWS}%{NAME}(-{NAME})*")
	void unknownDirectiveInLine ()
	{
		error ("unknown directive: " + yyText ().trim ());
	}

	@Lex (pattern = "<<EOF>>", state = "INITIAL, UNKNOWN")
	void earlyEof ()
	{
		error ("grammar section not found.");
	}

	////////////// SECTION 2 //////////////////////////////////////////////////

	@Lexs (patterns = {
		@Lex (pattern = "{NAME}", token = "TOKEN", state = "INITIAL, SECTION2"),
		@Lex (pattern = "[']([^\\\\']|{ESC})[']", token = "TOKEN", state = "INITIAL, SECTION2")
	})
	String parseToken ()
	{
		m_lastToken = yyText ();
		return m_lastToken;
	}

	@Lex (pattern = "{OPTWS}%prec", token = "PREC", state = "SECTION2")
	void scanPrec ()
	{
	}

	// after %prec, since the first one wins if both match
	@Lex (pattern = "{OPTWS}%{NAME}", state = "SECTION2")
	void unknownDirectiveInRule ()
	{
		error ("unknown directive: " + yyText ().trim ());
	}

	@Lex (pattern = "[:|;]", state = "SECTION2")
	int scanSymbol ()
	{
		yySetValue (m_lineNum);
		return yyText ().charAt (0);
	}

	@Lex (pattern = "'%%'", state = "SECTION2")
	void startSection3 ()
	{
		begin ("SECTION3");
		m_section3Code = new StringBuffer ();
	}

	@Lex (pattern = "<<EOF>>", state = "SECTION2")
	int eof ()
	{
		return 0;
	}

	////////////// SECTION 3 //////////////////////////////////////////////////

	@Lex (pattern = "(.|\\n)*", state = "SECTION3")
	void dumpSection3Code ()
	{
		m_section3Code.append (yyText ());
	}

	@Lex (pattern = "<<EOF>>", state = "SECTION3")
	int endSection3 ()
	{
		String code = m_section3Code.toString ();
		if (code.length () > 0)
			m_doc.addCode ("default", code);
		return 0;
	}

	////////////// MISC //////////////////////////////////////////////////

	@Lex (pattern = ".", state = "INITIAL, SECTION2")
	void invalidChar ()
	{
		error ("invalid character: " + yyText ());
	}

	////////////////////////////////////////////////////////////////
	//
	// Parser
	//
	////////////////////////////////////////////////////////////////

	@Rules (rules = {
		@Rule (lhs = "yacc", rhs = "section1Header section2"),
		@Rule (lhs = "section1", rhs = "section1 precedence"),
		@Rule (lhs = "section1", rhs = "section1 start"),
		@Rule (lhs = "section1", rhs = "section1 type"),
		@Rule (lhs = "section1", rhs = "section1 ignore"),
		@Rule (lhs = "section1", rhs = "section1 capture"),
		@Rule (lhs = "section1", rhs = ""),
		@Rule (lhs = "optTypeInfo", rhs = ""),
		@Rule (lhs = "section2", rhs = "rules")
	})
	void parseYacc ()
	{
	}

	@Rule (lhs = "section1Header", rhs = "section1 SEPARATOR")
	void parseSection1End () throws IOException
	{
		if (m_ignoreList != null)
		{
			IgnoreDoc ignoreDoc = new IgnoreDoc ();
			ignoreDoc.setLineNumber (m_ignoreLineNum);
			ignoreDoc.setList (m_ignoreList);
			if (m_captureList != null)
			{
				ignoreDoc.setCapture (m_captureList);
			}
			m_parser.add (ignoreDoc);
		}
		else if (m_captureList != null)
		{
			throw new ParserException (m_captureLineNum, "%capture needs an %ignore list");
		}
	}

	@Rule (lhs = "precedence", rhs = "TOKENTYPE optTypeInfo tokenList", args = "1 2 3")
	void parsePrecedence (String type, String dataType, String tokenList) throws IOException
	{
		if (tokenList == null)
			return;
		TokensDoc tokensDoc;
		if ("%token".equals (type))
			tokensDoc = m_plainTokens;
		else
		{
			tokensDoc = new TokensDoc ();
			if ("%left".equals (type))
				tokensDoc.setType ("left");
			else if ("%right".equals (type))
				tokensDoc.setType ("right");
			m_doc.addTokens (tokensDoc);
		}
		tokensDoc.addTokens (tokenList);
		for (Map.Entry<String, String> entry : m_names.entrySet ())
		{
			tokensDoc.setName (entry.getKey (), entry.getValue ());
		}
		m_names.clear ();
		if (dataType != null)
		{
			TypeDoc typeDoc = new TypeDoc ();
			typeDoc.setFormat ("((" + dataType + "){0})");
			typeDoc.setSymbols (tokenList);
			typeDoc.setLineNumber (m_typeLineNum);
			m_parser.addType (typeDoc);
		}
	}

	@Rule (lhs = "optTypeInfo", rhs = "TYPEINFO", args = "1")
	String parseTypeInfo (String type)
	{
		return type;
	}

	@Rule (lhs = "type", rhs = "TYPE TYPEINFO tokenList", args = "2 3")
	void parseType (String dataType, String list) throws IOException
	{
		TypeDoc typeDoc = new TypeDoc ();
		typeDoc.setFormat ("((" + dataType + "){0})");
		typeDoc.setSymbols (list);
		typeDoc.setLineNumber (m_typeLineNum);
		m_parser.addType (typeDoc);
	}

	@Rule (lhs = "tokenList", rhs = "tokenList TOKEN", args = "1 2")
	String parseTokenList (String list, String token)
	{
		return list + " " + token;
	}

	@Rule (lhs = "tokenList", rhs = "TOKEN", args = "1")
	String parseTokenList (String token)
	{
		return token;
	}

	@Rule (lhs = "start", rhs = "START TOKEN", args = "1 2")
	void parseStart (Integer lineNumber, String start)
	{
		if (m_parser.getStart () != null)
		{
			throw new ParserException (lineNumber, "%start is given more than once");
		}
		m_parser.setStart (start);
	}

	@Rule (lhs = "ignore", rhs = "IGNORE tokenList", args = "1 2")
	void parseIgnore (Integer lineNumber, String tokenList)
	{
		if (m_ignoreList != null)
		{
			throw new ParserException (lineNumber, "multiple %ignore lines");
		}
		m_ignoreList = tokenList;
		m_ignoreLineNum = lineNumber;
	}

	@Rule (lhs = "capture", rhs = "CAPTURE tokenList", args = "1 2")
	void parseCapture (Integer lineNumber, String tokenList)
	{
		if (m_captureList != null)
		{
			throw new ParserException (lineNumber, "multiple %capture lines");
		}
		m_captureList = tokenList;
		m_captureLineNum = lineNumber;
	}

	@Rules (rules = {
		@Rule (lhs = "rules", rhs = "rules rule"),
		@Rule (lhs = "rules", rhs = "rule")
	})
	void parseRules ()
	{
	}

	@Rule (lhs = "rules", rhs = "rules error")
	void parseRuleError ()
	{
		error ("invalid grammar.");
	}

	@Rule (lhs = "rules", rhs = "error")
	void parseRulesError ()
	{
		error ("the first rule is missing or has a syntax error.");
	}

	@Rule (lhs = "rule", rhs = "TOKEN rhsList ';'", args = "1 2")
	void parseRule (String lhs, ArrayList<RhsDoc> rhsDocs)
	{
		GrammarDoc grammar = m_parser.getGrammar (lhs);
		for (RhsDoc rhs : rhsDocs)
			grammar.addRhs (rhs);
	}

	@Rule (lhs = "rhs", rhs = "terms prec action", args = "1 2 3")
	RhsDoc parseRhsList (String terms, String precedence, String action)
	{
		RhsDoc rhs = new RhsDoc ();
		rhs.setTerms (terms);
		rhs.setAction (action);
		rhs.setPrecedence (precedence);
		return rhs;
	}

	@Rule (lhs = "rhsList", rhs = "rhsList '|' rhs", args = "1 2 3")
	ArrayList<RhsDoc> parseRhsList (ArrayList<RhsDoc> list, Integer lineNumber, RhsDoc rhs)
	{
		rhs.setLineNumber (lineNumber);
		list.add (rhs);
		return list;
	}

	@Rule (lhs = "rhsList", rhs = "':' rhs", args = "1 2")
	ArrayList<RhsDoc> parseRhsList (Integer lineNumber, RhsDoc rhs)
	{
		rhs.setLineNumber (lineNumber);
		ArrayList<RhsDoc> list = new ArrayList<RhsDoc> ();
		list.add (rhs);
		return list;
	}

	@Rule (lhs = "terms", rhs = "terms TOKEN", args = "1 2")
	String parseRHS (String terms, String token)
	{
		if (terms.length () == 0)
			return token;
		return terms + " " + token;
	}

	@Rule (lhs = "terms", rhs = "")
	String parseTerms ()
	{
		return "";
	}

	@Rule (lhs = "action", rhs = "complete_action ACTION_CODE", args = "2")
	String parseAction (String action)
	{
		return action;
	}

	@Rules (rules = {
		@Rule (lhs = "action", rhs = ""),
		@Rule (lhs = "complete_action", rhs = "complete_action PARTIAL_ACTION"),
		@Rule (lhs = "complete_action", rhs = "")
	})
	String parseAction ()
	{
		return null;
	}

	@Rule (lhs = "prec", rhs = "PREC TOKEN", args = "2")
	String parsePrec (String prec)
	{
		return prec;
	}

	@Rule (lhs = "prec", rhs = "")
	String parsePrec ()
	{
		return null;
	}

	void warn (String msg)
	{
		Main.warn ("[" + m_lineNum + "]: " + msg);
	}

	void error (String msg)
	{
		Main.error ("[" + m_lineNum + "]: " + msg);
	}

	/**
	 * Prints nothing: CookCC reports a syntax error in the file itself.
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

	/**
	 * Reads a file as UTF-8 text.  A byte order mark at the start of the file
	 * is dropped.
	 *
	 * @param   file
	 *          the file to read.
	 * @return  the content of the file.
	 * @throws  IOException
	 *          if the file cannot be read.
	 * @throws  FatalErrorException
	 *          if the file does not exist or is not valid UTF-8.
	 */
	static String readUTF8 (File file) throws IOException
	{
		byte[] bytes;
		try
		{
			bytes = Files.readAllBytes (file.toPath ());
		}
		catch (NoSuchFileException ex)
		{
			// The user's input is wrong, not CookCC, so naming the file is enough.
			throw new FatalErrorException (file.getPath () + " (No such file or directory)");
		}
		CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder ()
			.onMalformedInput (CodingErrorAction.REPORT)
			.onUnmappableCharacter (CodingErrorAction.REPORT);
		ByteBuffer in = ByteBuffer.wrap (bytes);
		CharBuffer out = CharBuffer.allocate (bytes.length);
		CoderResult result = decoder.decode (in, out, true);
		if (result.isUnderflow ())
		{
			result = decoder.flush (out);
		}
		out.flip ();
		if (result.isError ())
		{
			// report the line of the first bad byte
			int lineNum = 1;
			for (int i = 0; i < out.limit (); ++i)
			{
				if (out.get (i) == '\n')
				{
					++lineNum;
				}
			}
			throw new FatalErrorException (file.getPath () + ":" + lineNum + ": the file is not valid UTF-8.  Save it as UTF-8.");
		}
		String text = out.toString ();
		if (text.length () > 0 && text.charAt (0) == '\uFEFF')
		{
			// a byte order mark, which some Windows editors add
			text = text.substring (1);
		}
		return text;
	}

	public static Document parse (File file) throws IOException
	{
		YaccParser parser = new YaccParser ();
		int fileSize = (int)file.length ();
		if (fileSize > 4096)
		{
			parser.setBufferSize (fileSize);
		}
		parser.setInput (new StringReader (readUTF8 (file)));
		if (parser.yyParse () > 0)
		{
			Main.error ("errors in input");
		}
		return parser.m_doc;
	}
}
