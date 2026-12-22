<#setting number_format=0>
<#macro array a><#list a as i><#if i_index &gt; 0>,</#if>${i}</#list></#macro>
<#macro longintarray a>${a?stringresource()}</#macro>
<#macro intarray a>${a?javastring()}</#macro>
<#macro type a b c d>${a?type(b,c,d)}</#macro>
<#--
  premul: the lexer stores each DFA state as its row offset (state * premulWidth)
  in one flat table, so that a transition is a single lookup.  Column 0 of each
  row holds the accept value.  Used for ecs and full.  Java code is never
  generated for a Unicode full table (65537 columns): JavaCodeGen rejects it.
-->
<#if lexer?has_content>
<#assign premul = lexer.table == "ecs" || lexer.table == "full">
<#else>
<#assign premul = false>
</#if>
<#if premul>
<#assign premulWidth = lexer.premulWidth>
<#assign premulType = (lexer.premulTable?size gt 65535)?then("int", "char")>
</#if>
<#-- state expression as stored in the lexer: the row offset for premul -->
<#macro cc_state e><#if premul><#if e?contains(" ")>(${e})<#else>${e}</#if> * ${premulWidth}<#else>${e}</#if></#macro>
<#-- state number of a stored state, for debug output -->
<#macro cc_stateNum e><#if premul>${e} / ${premulWidth}<#else>${e}</#if></#macro>
<#-- one end of a named group, as a distance from the start of the token -->
<#-- javac reads \u in comments too, so add a \ if what follows is not a code or is a line break -->
<#-- and a line break would end the comment -->
<#function cc_comment text><#return text?replace("\r\n?", "\n", "r")?replace("\n", "\\n")?replace("(?<!\\\\)((?:\\\\\\\\)*)\\\\(?=u+(?:000[aAdD]|(?!u|[0-9a-fA-F]{4})))", "$1\\\\\\\\", "r")></#function>
<#-- the terms of a rule for a comment, on one line -->
<#function cc_terms text><#return cc_comment (text?replace("\\s*[\r\n]\\s*", " ", "r"))></#function>
<#macro groupPosition p><#list p.scans?reverse as s><#if s.wholeChars>yyMoveChars (</#if>yyGroupScan (</#list><#if p.wholeChars>yyMoveChars (<#if p.fromEnd>_yyGroupLength, -<#else>0, </#if>${p.offset})<#else><#if p.fromEnd>_yyGroupLength - </#if>${p.offset}</#if><#list p.scans as s>, "${s.chars?j_string}")<#if s.wholeChars>, ${s.skip})<#elseif s.skip != 0> + ${s.skip}</#if></#list></#macro>
<#-- whether the parser keeps the position of each symbol, which it gets from the lexer -->
<#assign positions = (lexer?has_content && parser?has_content)?then(lexer.position, false)>
<#-- sets the position of the node "cc_ast" to that of the rule -->
<#macro cc_astPosition>
					cc_ast.setPosition (yyGetInputName (0), yyGetLine (0), yyGetColumn (0), yyGetOffset (0),
									 yyGetEndLine (0), yyGetEndColumn (0), yyGetEndOffset (0));
</#macro>
<#-- local variables for the parser tables -->
<#macro cc_parserTables>
<#if parser.table == "ecs">
		char[][] cc_next = cc_parser.next;
<#else>
		char[] cc_next = cc_parser.next;
		char[] cc_check = cc_parser.check;
		char[] cc_base = cc_parser.base;
	<#if parser.dfa.default?has_content>
		char[] cc_default = cc_parser.defaults;
	</#if>
	<#if parser.dfa.meta?has_content>
		char[] cc_meta = cc_parser.meta;
	</#if>
	<#if parser.dfa.gotoDefault?has_content>
		char[] cc_gotoDefault = cc_parser.gotoDefault;
	</#if>
</#if>
</#macro>
<#-- parser action from cc_fromState on cc_ch into cc_toState -->
<#macro cc_parserAction>
<#if parser.table == "ecs">
			cc_toState = (short)cc_next[cc_fromState][cc_ch];
<#else>
	<#if !parser.dfa.default?has_content>
			if (cc_check[cc_ch + cc_base[cc_fromState]] == cc_fromState)
				cc_toState = (short)cc_next[cc_ch + cc_base[cc_fromState]];
			else
				cc_toState = 0;
	<#elseif !parser.dfa.meta?has_content>
			int cc_symbol = cc_ch;
			cc_toState = cc_fromState;
			while (cc_check[cc_symbol + cc_base[cc_toState]] != cc_toState)
			{
				cc_toState = cc_default[cc_toState];
				if (cc_toState >= ${parser.dfa.size})
					cc_symbol = 0;
			}
			cc_toState = (short)cc_next[cc_symbol + cc_base[cc_toState]];
	<#else>
			int cc_symbol = cc_ch;
			cc_toState = cc_fromState;
			while (cc_check[cc_symbol + cc_base[cc_toState]] != cc_toState)
			{
				cc_toState = cc_default[cc_toState];
				if (cc_toState >= ${parser.dfa.size})
					cc_symbol = cc_meta[cc_symbol];
			}
			cc_toState = (short)cc_next[cc_symbol + cc_base[cc_toState]];
	</#if>
</#if>
</#macro>
<#-- parser transition from cc_fromState on the left side of cc_ruleState into cc_toState -->
<#macro cc_parserGoto>
<#if parser.table == "ecs">
				cc_toState = cc_next[cc_fromState][cc_lhs[cc_ruleState]];
<#else>
				cc_toState = cc_fromState + ${parser.dfa.baseAdd};
				int cc_tmpCh = cc_lhs[cc_ruleState] - ${parser.dfa.usedTerminalCount};
	<#if !parser.dfa.gotoDefault?has_content>
				if (cc_check[cc_tmpCh + cc_base[cc_toState]] == cc_toState)
					cc_toState = cc_next[cc_tmpCh + cc_base[cc_toState]];
				else
					cc_toState = 0;
	<#else>
				while (cc_check[cc_tmpCh + cc_base[cc_toState]] != cc_toState)
					cc_toState = cc_gotoDefault[cc_toState - ${parser.dfa.baseAdd}];
				cc_toState = cc_next[cc_tmpCh + cc_base[cc_toState]];
	</#if>
</#if>
</#macro>
<#-- lexer DFA transition from state on ch into cc_toState; mask applies & 0xff for byte input -->
<#macro cc_transition indent state ch mask>
<#if premul && lexer.table == "full">
${indent}cc_toState = cc_next[${state} + 1 + (${ch}<#if mask && !unicode> & 0xff</#if>)];
<#elseif premul>
${indent}cc_toState = cc_next[${state} + cc_ecs[${ch}<#if mask && !unicode> & 0xff</#if>]];
<#else>
${indent}cc_symbol = cc_ecs[${ch}<#if mask && !unicode> & 0xff</#if>];
	<#if !lexer.dfa.default?has_content>
${indent}if (cc_check[cc_symbol + cc_base[${state}]] == ${state})
${indent}	cc_toState = cc_next[cc_symbol + cc_base[${state}]];
${indent}else
${indent}	cc_toState = 0;
	<#elseif !lexer.dfa.meta?has_content>
${indent}cc_toState = ${state};
${indent}while (cc_check[cc_symbol + cc_base[cc_toState]] != cc_toState)
${indent}{
${indent}	cc_toState = cc_default[cc_toState];
${indent}	if (cc_toState >= ${lexer.dfa.size})
${indent}		cc_symbol = 0;
${indent}}
${indent}cc_toState = cc_next[cc_symbol + cc_base[cc_toState]];
	<#else>
${indent}cc_toState = ${state};
${indent}while (cc_check[cc_symbol + cc_base[cc_toState]] != cc_toState)
${indent}{
${indent}	cc_toState = cc_default[cc_toState];
${indent}	if (cc_toState >= ${lexer.dfa.size})
${indent}		cc_symbol = cc_meta[cc_symbol];
${indent}}
${indent}cc_toState = cc_next[cc_symbol + cc_base[cc_toState]];
	</#if>
</#if>
</#macro>
<#if code.fileheader?has_content>
${code.fileheader}
</#if>
<#if package?has_content>
package ${package};
</#if>

import java.io.IOException;
<#if unicode>
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
<#else>
import java.io.InputStream;
</#if>
import java.io.FileInputStream;

<#if parser?has_content>
import java.util.ArrayList;
import java.util.Collection;
</#if>
<#if lexer?has_content>
import java.util.Stack;
</#if>

<#if code.classheader?has_content>
${code.classheader}
</#if>
<#if generated?has_content>
${generated}
</#if>
<#if public?has_content && public?string == "true">public </#if><#if abstract?has_content && abstract?string == "true">abstract </#if>class ${ccclass}<#if extend?has_content> extends ${extend}</#if>
{
<#if generateddecl?has_content>
	/**
	 * Marks the code generated by CookCC, so that code coverage tools such as
	 * JaCoCo skip it.
	 */
	@java.lang.annotation.Retention (java.lang.annotation.RetentionPolicy.CLASS)
	@interface Generated
	{
	}

</#if>
<#if parser?has_content && parser.tokens?has_content>
	////////////////////////////////////////////////////////////////////////
	//
	// Terminal Definitions
	//
	////////////////////////////////////////////////////////////////////////
<#list parser.tokens as i>
	protected final static int ${i.name} = ${i.value};
</#list>
</#if>

<#if lexer?has_content>
<#if !parser?has_content && lexer.tokens?has_content>
	////////////////////////////////////////////////////////////////////////
	//
	// Terminal Definitions
	//
	////////////////////////////////////////////////////////////////////////
<#list lexer.tokens as i>
	protected final static int ${i.name} = ${i.value};
</#list>
</#if>

<#if lexer.states?size gt 0>
	////////////////////////////////////////////////////////////////////////
	//
	// Lexer States
	//
	////////////////////////////////////////////////////////////////////////
<#list lexer.states as i>
	protected final static int ${i} = ${lexer.begins[i_index]};
</#list>
</#if>

	// an internal class for lazy initiation
<#if generated?has_content>
	${generated}
</#if>
	private final static class cc_lexer
	{
<#if !premul>
<@longintarray lexer.accept/>
		private final static char[] accept = <@intarray lexer.accept/>;
</#if>
<#if lexer.eob>
<@longintarray lexer.nul/>
		// transitions on a \0 in the input, since in the DFA tables \0 leads
		// from every state to the end-of-buffer state
		private final static char[] nul = <@intarray lexer.nul/>;
</#if>
<#if premul && lexer.table == "ecs">
<@longintarray lexer.premulEcs/>
		private final static char[] ecs = <@intarray lexer.premulEcs/>;
<#elseif lexer.table == "compressed">
<@longintarray lexer.ecs/>
		private final static char[] ecs = <@intarray lexer.ecs/>;
</#if>
<#if premul>
<@longintarray lexer.premulTable/>
		// each row is ${premulWidth} wide: the accept value, then the transitions
		private final static ${premulType}[] next = premul (<@intarray lexer.premulTable/>);

		// multiply the states in the table by the row width, so that each state
		// is stored as its row offset
		private static ${premulType}[] premul (char[] table)
		{
			${premulType}[] next = new ${premulType}[table.length];
			for (int i = 0; i < table.length; ++i)
			{
				if (i % ${premulWidth} == 0)
				{
					next[i] = table[i];
				}
				else
				{
					next[i] = (${premulType})(table[i] * ${premulWidth});
				}
			}
			return next;
		}
</#if>
<#if lexer.table == "compressed">
<@longintarray lexer.dfa.base/>
<@longintarray lexer.dfa.next/>
<@longintarray lexer.dfa.check/>
		private final static char[] base = <@intarray lexer.dfa.base/>;
		private final static char[] next = <@intarray lexer.dfa.next/>;
		private final static char[] check = <@intarray lexer.dfa.check/>;
	<#if lexer.dfa.default?has_content>
<@longintarray lexer.dfa.default/>
		private final static char[] defaults = <@intarray lexer.dfa.default/>;
	</#if>
	<#if lexer.dfa.meta?has_content>
<@longintarray lexer.dfa.meta/>
		private final static char[] meta = <@intarray lexer.dfa.meta/>;
	</#if>
</#if>
	}
</#if>

<#if lexer?has_content && lexer.position>
	// a position in an input
<#if generated?has_content>
	${generated}
</#if>
	private final static class YYPosition
	{
		int line = 1;
		int column = 1;
		int offset;
		String name;	// the name of the input

		// for an input that starts within the buffered characters
		int distance;	// the number of characters before it, from the input before it
		YYPosition next;

		YYPosition (String name)
		{
			this.name = name;
		}
<#if positions>

		YYPosition copy ()
		{
			YYPosition position = new YYPosition (null);
			position.set (this);
			return position;
		}
</#if>

		void set (YYPosition position)
		{
			line = position.line;
			column = position.column;
			offset = position.offset;
			if (name != position.name)
			{
				// it rarely changes, and storing a reference is slower
				name = position.name;
			}
		}
	}

</#if>
<#if parser?has_content>
	// an internal class for lazy initiation
<#if generated?has_content>
	${generated}
</#if>
	private final static class cc_parser
	{
		private final static char[] rule = <@intarray parser.rules/>;
		private final static char[] ecs = <@intarray parser.ecs/>;
<#if parser.table == "ecs">
		private final static char[][] next = {<#list parser.dfa.table as i><#if i_index &gt; 0>,</#if><@intarray i/></#list>};
<#else>
		private final static char[] base = <@intarray parser.dfa.base/>;
		private final static char[] next = <@intarray parser.dfa.next/>;
		private final static char[] check = <@intarray parser.dfa.check/>;
		<#if parser.dfa.default?has_content>
		private final static char[] defaults = <@intarray parser.dfa.default/>;
		</#if>
		<#if parser.dfa.meta?has_content>
		private final static char[] meta = <@intarray parser.dfa.meta/>;
		</#if>
		<#if parser.dfa.gotoDefault?has_content>
		private final static char[] gotoDefault = <@intarray parser.dfa.gotoDefault/>;
		</#if>
</#if>
		private final static char[] lhs = <@intarray parser.lhs/>;
	}

<#if generated?has_content>
	${generated}
</#if>
	private final static class cc_parser_symbol
	{
		private final static String[] symbols =
		{
			<#list parser.symbols as s><#if s_index &gt; 0>,</#if>"${s}"</#list>
		};
	<#if debug>
		private final static char[] reverseECS = <@intarray parser.reverse/>;
	</#if>
	}

<#if generated?has_content>
	${generated}
</#if>
	private final static class YYParserState	// internal tracking tool
	{
		int token;			// the current token type
		Object value;		// the current value associated with token
		int state;			// the current scan state
<#if parser.captureList>
		ArrayList<Object[]>	captureList;	// for storing captured terminals
</#if>
<#if positions>
		// where the symbol starts and ends.  Both are the same object if the
		// symbol is a rule that matched nothing.
		YYPosition start;
		YYPosition end;
</#if>

		YYParserState ()	// EOF token construction
		{
			this (0, null, 0);
		}
		YYParserState (int token, Object value)
		{
			this (token, value, 0);
		}
		YYParserState (int token, Object value, int state)
		{
			this.token = token;
			this.value = value;
			this.state = state;
		}
<#if positions>

		// Makes the symbol, which starts and ends at the same place or before
		// the other one, cover the text of the other one too.
		void cover (YYParserState other, boolean before)
		{
			if (other.start == other.end)
			{
				return;
			}
			if (start == end)
			{
				start = other.start;
				end = other.end;
			}
			else if (before)
			{
				start = other.start;
			}
			else
			{
				end = other.end;
			}
		}
</#if>
	}

<#if parser.captureList>
	// for storing integer objects (so we do not create too many objects)
	private Integer[] _yySymbolArray;
</#if>
	// lookahead stack for the parser
	private final ArrayList<YYParserState> _yyLookaheadStack = new ArrayList<YYParserState> (512);
	// state stack for the parser
	private final ArrayList<YYParserState> _yyStateStack = new ArrayList<YYParserState> (512);

<#if parser.recovery>
	// flag that indicates error
	private boolean _yyInError;
	// the token that the last error token was shifted for, the smallest number of
	// states when that was done, and the states it was done in since then
	private YYParserState _yyFailedToken;
	private int _yyFailedSize;
	private final ArrayList<Integer> _yyFailedStates = new ArrayList<Integer> ();
<#if parser.parseError>
	// the last token that yyParseError () printed a message for
	private YYParserState _yyErrorToken;
</#if>
</#if>
	// internal track of the argument start
	private int _yyArgStart;
<#if positions>
	// where the rule being reduced starts and ends
	private YYPosition _yyRuleStart;
	private YYPosition _yyRuleEnd;
</#if>
</#if>
	// for passing value from lexer to parser
	private Object _yyValue;

<#if lexer?has_content>
<#if unicode>
	private Reader _yyIs = new InputStreamReader (System.in, Charset.forName ("UTF-8"));
	private char[] _yyBuffer;
<#else>
	private InputStream _yyIs = System.in;
	private byte[] _yyBuffer;
</#if>
<#if lexer.eob>
	// _yyBuffer has two elements more than _yyBufferSize.  The element at
	// _yyBufferEnd is always 0, the end-of-buffer sentinel, so the DFA
	// loop in yyLex () never has to compare against the buffer end.  The
	// element after it lets the DFA read one more character from the
	// end-of-buffer state, which has no transitions.
</#if>
	private int _yyBufferSize = 4096;
	private int _yyMatchStart;
	private int _yyBufferEnd;

	private int _yyBaseState;

	private int _yyTextStart;
	private int _yyLength;
<#if lexer.groups>
	// the pattern that matched the token, if it has named groups, or 0
	private int _yyGroupCase;
	// the token length when it was matched, which yyLess () does not change
	private int _yyGroupLength;
</#if>
<#if lexer.trailSplits>
	// the places where the text of a rule with variable trailing context can end
	private boolean[] _yyTrailEnds = new boolean[0];
</#if>

	private Stack<Integer> _yyLexerStack;
	private Stack<Object[]> _yyInputStack;
<#if lexer.position>

	// where the current token starts
	private final YYPosition _yyStart = new YYPosition (null);
	// where the current token ends, which is where the next one starts.  It
	// is out of date while _yyTokenOpen is true.
	private final YYPosition _yyEnd = new YYPosition (null);
	// the inputs that start within the buffered characters, or null
	private YYPosition _yyNextInput;
	// whether the action may still change the length of the current token
	private boolean _yyTokenOpen;
	// whether the pattern of the current token can match a '\n'
	private boolean _yyTokenNewLine;
</#if>

<#if lexer.bol>
	// we need to track beginning of line (BOL) status
	private boolean _yyIsNextBOL = true;
	private boolean _yyBOL = true;
	// whether setBOL () was called since the current token was matched
	private boolean _yyBOLSet;
	// whether setBOL () was called, so that a call from yyWrap () is noticed
	private boolean _yyBOLCalled;
	<#if lexer.yywrap>
	// the setBOL () calls in yyWrap (): the index in _yyBuffer of the first
	// character after the switch, which can come after characters that are still
	// to be matched, and the value for the token that starts there
	private final java.util.TreeMap<Integer, Boolean> _yyWrapBOLs = new java.util.TreeMap<Integer, Boolean> ();
	</#if>
</#if>
<#if lexer.lineMode>
	private int _yyLineNumber = 1;
	// the number of '\n' at the end of the current token, or dropped by
	// yyResetBuffer () after it.  They are counted when the next token starts.
	private int _yyNewLines;
</#if>
</#if>

<#if lexer?has_content>
<#if !parser?has_content>
	/**
	 * Return the object associate with the token.  This function is only generated
	 * when the parser is not specified.
	 *
	 * @return	the object assoicated with the token.
	 */
	public Object yyValue ()
	{
		return _yyValue;
	}
</#if>
<#if unicode>
	/**
	 * Set the current input.
	 *
	 * @param	reader
	 *			the new input.
	 */
	public void setInput (Reader reader)
	{
<#if lexer.position>
		setInput (reader, null);
	}

	/**
	 * Set the current input and its name.  Positions start at line 1, column 1
	 * again after the characters that are still in the buffer.
	 *
	 * @param	reader
	 *			the new input.
	 * @param	name
	 *			the name that yyInputName () returns, such as a file name, or null.
	 */
	public void setInput (Reader reader, String name)
	{
		yyEndToken ();
		yyAddInput (new YYPosition (name));
</#if>
		_yyIs = reader;
	}

	/**
	 * Obtain the current input.
	 *
	 * @return	the current input
	 */
	public Reader getInput ()
	{
		return _yyIs;
	}

	/**
	 * Switch the current input to the new input.  The old input and already
	 * buffered characters are pushed onto the stack.
	 *
	 * @param	is
	 * 			the new input
	 */
	public void yyPushInput (Reader is)
	{
<#if lexer.position>
		yyPushInput (is, null);
	}

	/**
	 * Switch the current input to the new input.  The old input and already
	 * buffered characters are pushed onto the stack.
	 * <p>
	 * Positions start at line 1, column 1 in the new input.  yyPopInput () goes
	 * back to the position in the old input.
	 *
	 * @param	is
	 * 			the new input
	 * @param	name
	 *			the name that yyInputName () returns, such as a file name, or null.
	 */
	public void yyPushInput (Reader is, String name)
	{
</#if>
<#if lexer.position>
		yyEndToken ();
</#if>
		int len = _yyBufferEnd - _yyMatchStart;
		char[] leftOver = new char[len];
		if (len > 0)
		{
			// nothing is buffered before the first yyLex ()
			System.arraycopy (_yyBuffer, _yyMatchStart, leftOver, 0, len);
		}

		Object[] states = new Object[4];
		states[0] = _yyIs;
		states[1] = leftOver;
<#if lexer.position>
		YYPosition position = new YYPosition (null);
		position.set (_yyEnd);
		position.next = _yyNextInput;
		states[2] = position;
		// _yyEnd stays the end of the current token; the next one starts in
		// the new input
		_yyNextInput = new YYPosition (name);
</#if>

<#if lexer.bol && lexer.yywrap>
		java.util.TreeMap<Integer, Boolean> wrapBOLs = yyCutWrapBOLs ();
		Boolean wrapBOL = _yyWrapBOLs.remove (0);
		if (wrapBOL != null)
		{
			// the new input comes before the place that was just reached
			wrapBOLs.put (0, wrapBOL);
		}
		states[3] = wrapBOLs;
</#if>

		if (_yyInputStack == null)
			_yyInputStack = new Stack<Object[]> ();
		_yyInputStack.push (states);

		_yyIs = is;
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
<#if lexer.eob>
		if (_yyBuffer != null)
		{
			_yyBuffer[0] = 0;
		}
</#if>
	}

	/**
	 * Switch the current input to the old input on stack.  The current input
	 * and its buffered characters are all switch to the old ones.
	 */
	public void yyPopInput ()
	{
		Object[] states = _yyInputStack.pop ();
<#if lexer.position>
		yyEndToken ();
		yyAddInput ((YYPosition)states[2]);
</#if>
		_yyIs = (Reader)states[0];
		char[] leftOver = (char[])states[1];

		if (_yyBuffer == null)
		{
			// the input was pushed before the first yyLex ()
			_yyBuffer = new char[_yyBufferSize<#if lexer.eob> + 2</#if>];
		}
		int curLen = _yyBufferEnd - _yyMatchStart;
<#if lexer.bol && lexer.yywrap>
		yyAddWrapBOLs (yyCutWrapBOLs (), 0);
		yyAddWrapBOLs ((java.util.TreeMap<?, ?>)states[3], curLen);
</#if>

<#if lexer.eob>
		// keep two elements for the end-of-buffer sentinels
		if ((leftOver.length + curLen) > _yyBuffer.length - 2)
<#else>
		if ((leftOver.length + curLen) > _yyBuffer.length)
</#if>
		{
			char[] newBuffer = new char[leftOver.length + curLen<#if lexer.eob> + 2</#if>];
			System.arraycopy (_yyBuffer, _yyMatchStart, newBuffer, 0, curLen);
			System.arraycopy (leftOver, 0, newBuffer, curLen, leftOver.length);
			_yyBuffer = newBuffer;
			_yyMatchStart = 0;
			_yyBufferEnd = leftOver.length + curLen;
		}
		else
		{
			int start = _yyMatchStart;
			int end = _yyBufferEnd;
			char[] buffer = _yyBuffer;

			for (int i = 0; start < end; ++i, ++start)
				buffer[i] = buffer[start];
			System.arraycopy (leftOver, 0, buffer, curLen, leftOver.length);
			_yyMatchStart = 0;
			_yyBufferEnd = leftOver.length + curLen;
		}
<#if lexer.eob>
		_yyBuffer[_yyBufferEnd] = 0;
</#if>
	}
<#else>
	/**
	 * Set the current input.
	 *
	 * @param	is
	 *			the new input.
	 */
	public void setInput (InputStream is)
	{
<#if lexer.position>
		setInput (is, null);
	}

	/**
	 * Set the current input and its name.  Positions start at line 1, column 1
	 * again after the characters that are still in the buffer.
	 *
	 * @param	is
	 *			the new input.
	 * @param	name
	 *			the name that yyInputName () returns, such as a file name, or null.
	 */
	public void setInput (InputStream is, String name)
	{
		yyEndToken ();
		yyAddInput (new YYPosition (name));
</#if>
		_yyIs = is;
	}

	/**
	 * Obtain the current input.
	 *
	 * @return	the current input
	 */
	public InputStream getInput ()
	{
		return _yyIs;
	}

	/**
	 * Switch the current input to the new input.  The old input and already
	 * buffered characters are pushed onto the stack.
	 *
	 * @param	is
	 * 			the new input
	 */
	public void yyPushInput (InputStream is)
	{
<#if lexer.position>
		yyPushInput (is, null);
	}

	/**
	 * Switch the current input to the new input.  The old input and already
	 * buffered characters are pushed onto the stack.
	 * <p>
	 * Positions start at line 1, column 1 in the new input.  yyPopInput () goes
	 * back to the position in the old input.
	 *
	 * @param	is
	 * 			the new input
	 * @param	name
	 *			the name that yyInputName () returns, such as a file name, or null.
	 */
	public void yyPushInput (InputStream is, String name)
	{
</#if>
<#if lexer.position>
		yyEndToken ();
</#if>
		int len = _yyBufferEnd - _yyMatchStart;
		byte[] leftOver = new byte[len];
		if (len > 0)
		{
			// nothing is buffered before the first yyLex ()
			System.arraycopy (_yyBuffer, _yyMatchStart, leftOver, 0, len);
		}

		Object[] states = new Object[4];
		states[0] = _yyIs;
		states[1] = leftOver;
<#if lexer.position>
		YYPosition position = new YYPosition (null);
		position.set (_yyEnd);
		position.next = _yyNextInput;
		states[2] = position;
		// _yyEnd stays the end of the current token; the next one starts in
		// the new input
		_yyNextInput = new YYPosition (name);
</#if>

<#if lexer.bol && lexer.yywrap>
		java.util.TreeMap<Integer, Boolean> wrapBOLs = yyCutWrapBOLs ();
		Boolean wrapBOL = _yyWrapBOLs.remove (0);
		if (wrapBOL != null)
		{
			// the new input comes before the place that was just reached
			wrapBOLs.put (0, wrapBOL);
		}
		states[3] = wrapBOLs;
</#if>

		if (_yyInputStack == null)
			_yyInputStack = new Stack<Object[]> ();
		_yyInputStack.push (states);

		_yyIs = is;
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
<#if lexer.eob>
		if (_yyBuffer != null)
		{
			_yyBuffer[0] = 0;
		}
</#if>
	}

	/**
	 * Switch the current input to the old input on stack.  The currently
	 * buffered characters are inserted infront of the old buffered characters.
	 */
	public void yyPopInput ()
	{
		Object[] states = _yyInputStack.pop ();
<#if lexer.position>
		yyEndToken ();
		yyAddInput ((YYPosition)states[2]);
</#if>

		_yyIs = (InputStream)states[0];
		byte[] leftOver = (byte[])states[1];

		if (_yyBuffer == null)
		{
			// the input was pushed before the first yyLex ()
			_yyBuffer = new byte[_yyBufferSize<#if lexer.eob> + 2</#if>];
		}
		int curLen = _yyBufferEnd - _yyMatchStart;
<#if lexer.bol && lexer.yywrap>
		yyAddWrapBOLs (yyCutWrapBOLs (), 0);
		yyAddWrapBOLs ((java.util.TreeMap<?, ?>)states[3], curLen);
</#if>

<#if lexer.eob>
		// keep two elements for the end-of-buffer sentinels
		if ((leftOver.length + curLen) > _yyBuffer.length - 2)
<#else>
		if ((leftOver.length + curLen) > _yyBuffer.length)
</#if>
		{
			byte[] newBuffer = new byte[leftOver.length + curLen<#if lexer.eob> + 2</#if>];
			System.arraycopy (_yyBuffer, _yyMatchStart, newBuffer, 0, curLen);
			System.arraycopy (leftOver, 0, newBuffer, curLen, leftOver.length);
			_yyBuffer = newBuffer;
			_yyMatchStart = 0;
			_yyBufferEnd = leftOver.length + curLen;
		}
		else
		{
			int start = _yyMatchStart;
			int end = _yyBufferEnd;
			byte[] buffer = _yyBuffer;

			for (int i = 0; start < end; ++i, ++start)
				buffer[i] = buffer[start];
			System.arraycopy (leftOver, 0, buffer, curLen, leftOver.length);
			_yyMatchStart = 0;
			_yyBufferEnd = leftOver.length + curLen;
		}
<#if lexer.eob>
		_yyBuffer[_yyBufferEnd] = 0;
</#if>
	}
</#if>

	/**
	 * Obtain the number of input objects on the stack.
	 *
	 * @return	the number of input objects on the stack.
	 */
	public int yyInputStackSize ()
	{
		return _yyInputStack == null ? 0 : _yyInputStack.size ();
	}
<#if lexer.position>

	/**
	 * Obtain the line that the current token starts on.  The first line of each
	 * input is 1.
	 *
	 * @return	the line of the first character of the current token.
	 */
	public int yyLine ()
	{
		return _yyStart.line;
	}

	/**
	 * Obtain the column that the current token starts at.  The first column of
	 * each line is 1, and each <#if unicode>char<#else>byte</#if>, including a tab, is one column.
	 *
	 * @return	the column of the first character of the current token.
	 */
	public int yyColumn ()
	{
		return _yyStart.column;
	}

	/**
	 * Obtain the offset of the current token: the number of <#if unicode>chars<#else>bytes</#if> before it
	 * in its input.
	 *
	 * @return	the offset of the first character of the current token.
	 */
	public int yyOffset ()
	{
		return _yyStart.offset;
	}

	/**
	 * Obtain the line right after the last character of the current token.
	 *
	 * @return	the line on which the current token ends.
	 */
	public int yyEndLine ()
	{
		yyFindEnd ();
		return _yyEnd.line;
	}

	/**
	 * Obtain the column right after the last character of the current token.
	 *
	 * @return	the column after the current token.
	 */
	public int yyEndColumn ()
	{
		yyFindEnd ();
		return _yyEnd.column;
	}

	/**
	 * Obtain the offset right after the last character of the current token.
	 *
	 * @return	the offset after the current token.
	 */
	public int yyEndOffset ()
	{
		yyFindEnd ();
		return _yyEnd.offset;
	}

	/**
	 * Obtain the name of the input that the current token starts in.
	 *
	 * @return	the name given to setInput () or yyPushInput (), or null if
	 *			there was none.
	 */
	public String yyInputName ()
	{
		return _yyStart.name;
	}

	// Computes _yyEnd from the text of the current token.
	private void yyFindEnd ()
	{
		if (_yyTokenOpen)
		{
			_yyEnd.set (_yyStart);
			yyAdvance (_yyTextStart, _yyMatchStart, _yyTokenNewLine);
		}
	}

	// Starts the next token where the last one ended, or at an input that
	// starts there.
	private void yyStartToken ()
	{
		while (_yyNextInput != null && _yyNextInput.distance == 0)
		{
			_yyEnd.set (_yyNextInput);
			_yyNextInput = _yyNextInput.next;
		}
		_yyStart.set (_yyEnd);
	}

<#if positions>
	// Where the next token starts.
	private YYPosition yyNextStart ()
	{
		yyFindEnd ();
		YYPosition position = _yyEnd;
		for (YYPosition input = _yyNextInput; input != null && input.distance == 0; input = input.next)
		{
			position = input;
		}
		return position.copy ();
	}

</#if>
	// Computes _yyEnd for the last time.  Called before the buffer changes and
	// before the next token.
	private void yyEndToken ()
	{
		if (_yyTokenOpen)
		{
			yyFindEnd ();
			_yyTokenOpen = false;
			yyEnterInputs (_yyMatchStart - _yyTextStart);
		}
	}

	// Moves _yyEnd over the characters from start to end in the buffer.
	private void yyAdvance (int start, int end, boolean newLine)
	{
		int inputStart = start;
		for (YYPosition input = _yyNextInput; input != null; input = input.next)
		{
			inputStart += input.distance;
			if (inputStart >= end)
			{
				break;
			}
			// the characters from here on are from another input
			_yyEnd.set (input);
			start = inputStart;
			newLine = true;
		}
		_yyEnd.offset += end - start;
		if (newLine)
		{
			<#if unicode>char<#else>byte</#if>[] buffer = _yyBuffer;
			for (int i = start; i < end; ++i)
			{
				if (buffer[i] == '\n')
				{
					++_yyEnd.line;
					_yyEnd.column = 1;
					start = i + 1;
				}
			}
		}
		_yyEnd.column += end - start;
	}

	// Removes the inputs that start within the next length characters, which
	// yyAdvance () went over.  One that starts right after them stays, with
	// distance 0, for yyStartToken ().
	private void yyEnterInputs (int length)
	{
		while (_yyNextInput != null && _yyNextInput.distance < length)
		{
			length -= _yyNextInput.distance;
			_yyNextInput = _yyNextInput.next;
		}
		if (_yyNextInput != null)
		{
			_yyNextInput.distance -= length;
		}
	}

	// Continues at the position after the characters that are still in the buffer.
	private void yyAddInput (YYPosition position)
	{
		int distance = _yyBufferEnd - _yyMatchStart;
		YYPosition last = null;
		for (YYPosition input = _yyNextInput; input != null; input = input.next)
		{
			distance -= input.distance;
			last = input;
		}
		position.distance = distance;
		if (last == null)
		{
			_yyNextInput = position;
		}
		else
		{
			last.next = position;
		}
		yyEnterInputs (0);
	}
</#if>

<#if lexer.bol>
	/**
	 * Check whether or not the current token at the beginning of the line.  This
	 * function is not accurate if the user does multi-line pattern matching or
	 * have trail contexts at the end of the line.
	 *
	 * @return	whether or not the current token is at the beginning of the line.
	 */
	public boolean isBOL ()
	{
		return _yyBOL;
	}

	/**
	 * Set whether or not the next token at the beginning of the line.
	 *
	 * @param	bol
	 *			the bol status
	 */
	public void setBOL (boolean bol)
	{
		_yyIsNextBOL = bol;
		_yyBOLCalled = true;
		_yyBOLSet = true;
	}
</#if>
<#if lexer.lineMode>
	/**
	 * Return the current line number.
	 * <p>
	 * This function is only available in line mode.
	 * 
	 * @return	the current line number.
	 */
	public int getLineNumber ()
	{
		return _yyLineNumber;
	}
</#if>

	/**
	 * Get the current token text.
	 * <p>
	 * Avoid calling this function unless it is absolutely necessary since it creates
	 * a copy of the token string.  The string length can be found by reading _yyLength
	 * or calling yyLength () function.
	 *
	 * @return	the current text token.
	 */
	public String yyText ()
	{
		if (_yyMatchStart == _yyTextStart)		// this is the case when we have EOF
			return null;
		return new String (_yyBuffer, _yyTextStart, _yyMatchStart - _yyTextStart);
	}

<#if lexer.groups>
	/**
	 * Get the text that a named group, (?&lt;name&gt;r), matched in the current
	 * token.
	 *
	 * @param	name
	 *			the name of the group.
	 * @return	the text of the group, which can be empty.
	 * @throws	IllegalArgumentException
	 *			if the pattern that matched has no group with the name.
	 */
	public String yyText (String name)
	{
		switch (_yyGroupCase)
		{
	<#list lexer.cases as i>
		<#list i.patterns as p>
			<#if p.groups?has_content>
			case ${p.caseValue}:	// ${cc_comment (p.pattern)}
				<#list p.groups as g>
				if ("${g.name}".equals (name))
				{
					return yyGroupText (<@groupPosition g.start/>, <@groupPosition g.end/>);
				}
				</#list>
				break;
			</#if>
		</#list>
	</#list>
		}
		throw new IllegalArgumentException ("The matched pattern has no group named " + name + ".");
	}

	private String yyGroupText (int start, int end)
	{
		return new String (_yyBuffer, _yyTextStart + start, end - start);
	}

	<#if lexer.groupWholeChars>
	// moves by n characters, which can be one or two chars each
	private int yyMoveChars (int pos, int n)
	{
		return Character.offsetByCodePoints (_yyBuffer, _yyTextStart, _yyGroupLength, _yyTextStart + pos, n) - _yyTextStart;
	}

	</#if>
	<#if lexer.groupScans>
	// finds the first character in ranges, which has the first and the last
	// character of each range, or the end of the token
	private int yyGroupScan (int pos, String ranges)
	{
		for (; pos < _yyGroupLength; ++pos)
		{
			int ch = _yyBuffer[_yyTextStart + pos]<#if !unicode> & 0xff</#if>;
			for (int i = 0; i < ranges.length (); i += 2)
			{
				if (ch >= ranges.charAt (i) && ch <= ranges.charAt (i + 1))
				{
					return pos;
				}
			}
		}
		return pos;
	}

	</#if>
</#if>
<#if lexer.trailSplits>
	// finds where the text of a rule with variable trailing context, r/s, ends:
	// at the end of the longest r whose rest matches s.  head is a DFA for r,
	// tail a DFA for s that reads backward.  Each state is at an offset in the
	// string: 1 if it accepts, the number of ranges, then the first character,
	// the last character and the next state of each range.
	private int yyTrailSplit (String head, String tail)
	{
		int length = _yyLength;
		if (_yyTrailEnds.length <= length)
		{
			_yyTrailEnds = new boolean[length + 1];
		}
		boolean[] ends = _yyTrailEnds;
		int state = 0;
		int pos = 0;
		for (;;)
		{
			ends[pos] = head.charAt (state) != 0;
			if (pos == length || (state = yyTrailMove (head, state, _yyBuffer[_yyTextStart + pos]<#if !unicode> & 0xff</#if>)) < 0)
			{
				break;
			}
			++pos;
		}
		int limit = pos;
		state = 0;
		for (pos = length; ; --pos)
		{
			if (tail.charAt (state) != 0 && pos <= limit && ends[pos])
			{
				return pos;
			}
			if (pos == 0 || (state = yyTrailMove (tail, state, _yyBuffer[_yyTextStart + pos - 1]<#if !unicode> & 0xff</#if>)) < 0)
			{
				return length;
			}
		}
	}

	// moves a DFA of yyTrailSplit () on a character; -1 if it cannot
	private static int yyTrailMove (String dfa, int state, int ch)
	{
		int end = state + 2 + 3 * dfa.charAt (state + 1);
		for (int i = state + 2; i < end; i += 3)
		{
			if (ch >= dfa.charAt (i) && ch <= dfa.charAt (i + 1))
			{
				return dfa.charAt (i + 2);
			}
		}
		return -1;
	}

</#if>
	/**
	 * Get the current text token's length.  Actions specified in the CookCC file
	 * can directly access the variable _yyLength.
	 *
	 * @return	the string token length
	 */
	public int yyLength ()
	{
		return _yyLength;
	}

	/**
	 * Print the current string token to the standard output.  Nothing is
	 * printed if the token is empty.
	 */
	public void echo ()
	{
		String text = yyText ();
		if (text != null)
		{
			System.out.print (text);
		}
	}

	/**
	 * Put all but n characters back to the input stream.  Be aware that calling
	 * yyLess (0) is allowed, but be sure to change the state some how to avoid
	 * an endless loop.
	 *
	 * @param	n
	 * 			The number of characters.
	 */
	protected void yyLess (int n)
	{
		if (n < 0)
		{
			throw new IllegalArgumentException ("yyLess function requires a value that is not negative.");
		}
		if (n > (_yyMatchStart - _yyTextStart))
			throw new IndexOutOfBoundsException ("yyLess function called with a too large index value " + n + ".");
<#if lexer.bol || lexer.lineMode>
		boolean shorter = n < _yyMatchStart - _yyTextStart;
</#if>
		_yyMatchStart = _yyTextStart + n;
		_yyLength = n;
<#if lexer.bol || lexer.lineMode>
		if (shorter)
		{
			yyCheckNewLine ();
		}
</#if>
	}

	/**
	 * Set the lexer's current state.
	 *
	 * @param	baseState
	 *			the base state index
	 */
	protected void begin (int baseState)
	{
		_yyBaseState = baseState;
	}

	/**
	 * Push the current state onto lexer state onto stack and
	 * begin the new state specified by the user.
	 *
	 * @param	newState
	 *			the new state.
	 */
	protected void yyPushLexerState (int newState)
	{
		if (_yyLexerStack == null)
			_yyLexerStack = new Stack<Integer> ();

		_yyLexerStack.push (new Integer (_yyBaseState));
		begin (newState);
	}

	/**
	 * Restore the previous lexer state.
	 */
	protected void yyPopLexerState ()
	{
		begin (_yyLexerStack.pop ());
	}

	<#if debug>
	protected boolean debugLexer (int baseState, int matchedState, int accept)
	{
		System.err.println ("lexer: " + baseState + ", " + matchedState + ", " + accept + ": " + yyText ());
		return true;
	}

	protected boolean debugLexerBackup (int baseState, int backupState, String backupString)
	{
		System.err.println ("lexer backup: " + baseState + ", " + backupState + ": " + backupString);
		return true;
	}
	</#if>

<#if lexer.bol || lexer.lineMode>
	// Checks whether the current token ends with a '\n'.  It is called before the
	// action, for the patterns that can match a '\n' or no text, and by yyLess ().
	private void yyCheckNewLine ()
	{
		boolean newLine = _yyLength > 0 && _yyBuffer[_yyMatchStart - 1] == '\n';
	<#if lexer.bol>
		if (!_yyBOLSet)
		{
			// after an empty token, the next one is at the same place
			_yyIsNextBOL = _yyLength > 0 ? newLine : _yyBOL;
		}
	</#if>
	<#if lexer.lineMode>
		_yyNewLines = newLine ? 1 : 0;
	</#if>
	}

</#if>
	// read more data from the input
	protected boolean yyRefreshBuffer () throws IOException
	{
<#if lexer.position>
		yyEndToken ();
</#if>
		if (_yyBuffer == null)
		{
			_yyBuffer = new <#if unicode>char<#else>byte</#if>[_yyBufferSize<#if lexer.eob> + 2</#if>];
		}
	<#if lexer.yywrap>
		// the number of characters not yet consumed
		int pending = _yyBufferEnd - _yyMatchStart;
	</#if>
		if (_yyMatchStart > 0)
		{
<#if lexer.bol && lexer.yywrap>
			yyAddWrapBOLs (yyCutWrapBOLs (), 0);
</#if>
			if (_yyBufferEnd > _yyMatchStart)
			{
				System.arraycopy (_yyBuffer, _yyMatchStart, _yyBuffer, 0, _yyBufferEnd - _yyMatchStart);
				_yyBufferEnd -= _yyMatchStart;
				_yyMatchStart = 0;
			}
			else
			{
				_yyMatchStart = 0;
				_yyBufferEnd = 0;
			}
		}
		else if (_yyBufferEnd == _yyBuffer.length<#if lexer.eob> - 2</#if>)
		{
<#if lexer.eob>
			// the buffer is full; the last two elements are for the sentinels
			int size = _yyBuffer.length - 2;
			<#if unicode>char<#else>byte</#if>[] newBuffer = new <#if unicode>char<#else>byte</#if>[size + Math.max (1, size / 2) + 2];
<#else>
			<#if unicode>char<#else>byte</#if>[] newBuffer = new <#if unicode>char<#else>byte</#if>[_yyBuffer.length + Math.max (1, _yyBuffer.length / 2)];
</#if>

			System.arraycopy (_yyBuffer, 0, newBuffer, 0, _yyBufferEnd);
			_yyBuffer = newBuffer;
		}

<#if lexer.eob>
		// the end may have moved; put the end-of-buffer sentinel back first
		// in case nothing is read
		_yyBuffer[_yyBufferEnd] = 0;
		int readSize = _yyIs.read (_yyBuffer, _yyBufferEnd, _yyBuffer.length - 2 - _yyBufferEnd);
<#else>
		int readSize = _yyIs.read (_yyBuffer, _yyBufferEnd, _yyBuffer.length - _yyBufferEnd);
</#if>
		if (readSize > 0)
		{
			_yyBufferEnd += readSize;
<#if lexer.eob>
			_yyBuffer[_yyBufferEnd] = 0;
</#if>
		}
	<#if lexer.yywrap>
		else if (readSize < 0 && !yyCallWrap ())		// since we are at EOF, call yyWrap ().  If the return value of yyWrap is false, refresh buffer again
		{
			// yyWrap () may have restored characters into the buffer, such as
			// the ones yyPopInput () brings back after an include.  Use them
			// first: the restored input can be at EOF too, and reading it now
			// would call yyWrap () before they are matched.
			return (_yyBufferEnd - _yyMatchStart) > pending || yyRefreshBuffer ();
		}
	</#if>
		return readSize >= 0;
	}

<#if lexer.yywrap>
	// Calls yyWrap ().  A setBOL () call in it is for the first token after the
	// switch, which may come after the token that is being matched and others.
	private boolean yyCallWrap () throws IOException
	{
<#if lexer.bol>
		boolean nextBOL = _yyIsNextBOL;
		boolean bolSet = _yyBOLSet;
		int end = _yyBufferEnd;
		Boolean wrapBOL = _yyWrapBOLs.remove (end);
		_yyBOLCalled = false;
		try
		{
			return yyWrap ();
		}
		finally
		{
			// also done if yyWrap () throws an exception, since yyLex () can be
			// called again
			if (_yyBOLCalled)
			{
				wrapBOL = _yyIsNextBOL;
			}
			// yyPopInput () may have brought back the one of an input that ends
			// here too, which comes later
			if (wrapBOL != null && !_yyWrapBOLs.containsKey (end))
			{
				_yyWrapBOLs.put (end, wrapBOL);
			}
			_yyIsNextBOL = nextBOL;
			_yyBOLSet = bolSet;
		}
<#else>
		return yyWrap ();
</#if>
	}

<#if lexer.bol>
	// Removes the setBOL () calls in yyWrap () for places that the lexer has
	// reached, and returns the last one, or null if there is none.
	private java.util.Map.Entry<Integer, Boolean> yyReachWrapBOL ()
	{
		java.util.Map.Entry<Integer, Boolean> last = null;
		while (!_yyWrapBOLs.isEmpty () && _yyWrapBOLs.firstKey () <= _yyMatchStart)
		{
			last = _yyWrapBOLs.pollFirstEntry ();
		}
		return last;
	}

	// Called before the characters in the buffer move or go away.  Removes the
	// setBOL () calls in yyWrap () for places not reached yet, and returns them
	// with the distance from _yyMatchStart.  The last one that was reached
	// stays, for the start of the next token.
	private java.util.TreeMap<Integer, Boolean> yyCutWrapBOLs ()
	{
		java.util.TreeMap<Integer, Boolean> rest = new java.util.TreeMap<Integer, Boolean> ();
		java.util.Map.Entry<Integer, Boolean> last = yyReachWrapBOL ();
		for (java.util.Map.Entry<Integer, Boolean> entry : _yyWrapBOLs.entrySet ())
		{
			rest.put (entry.getKey () - _yyMatchStart, entry.getValue ());
		}
		_yyWrapBOLs.clear ();
		if (last != null)
		{
			_yyWrapBOLs.put (last.getKey () - _yyMatchStart, last.getValue ());
		}
		return rest;
	}

	private void yyAddWrapBOLs (java.util.TreeMap<?, ?> places, int distance)
	{
		for (java.util.Map.Entry<?, ?> entry : places.entrySet ())
		{
			_yyWrapBOLs.put ((Integer)entry.getKey () + distance, (Boolean)entry.getValue ());
		}
	}

</#if>
</#if>
	/**
	 * Reset the internal buffer.
	 */
	public void yyResetBuffer ()
	{
<#if lexer.lineMode>
		for (int i = _yyMatchStart; i < _yyBufferEnd; ++i)
		{
			if (_yyBuffer[i] == '\n')
			{
				++_yyNewLines;
			}
		}
</#if>
<#if lexer.position>
		// the characters dropped still count
		yyEndToken ();
		yyAdvance (_yyMatchStart, _yyBufferEnd, true);
		yyEnterInputs (_yyBufferEnd - _yyMatchStart);
</#if>
<#if lexer.bol && lexer.yywrap>
		yyCutWrapBOLs ();
</#if>
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
<#if lexer.eob>
		if (_yyBuffer != null)
		{
			_yyBuffer[0] = 0;
		}
</#if>
	}

	/**
	 * Set the internal buffer size.  This action can only be performed
	 * when the buffer is empty.  Having a large buffer is useful to read
	 * a whole file in to increase the performance sometimes.
	 *
	 * @param	bufferSize
	 *			the new buffer size.
	 */
	public void setBufferSize (int bufferSize)
	{
		if (_yyBufferEnd > _yyMatchStart)
			throw new IllegalArgumentException ("Cannot change lexer buffer size at this moment.");
<#if lexer.position>
		yyEndToken ();
</#if>
<#if lexer.bol && lexer.yywrap>
		yyCutWrapBOLs ();
</#if>
		_yyBufferSize = bufferSize;
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
<#if lexer.eob>
		if (_yyBuffer != null && (bufferSize + 2) != _yyBuffer.length)
		{
			_yyBuffer = new <#if unicode>char<#else>byte</#if>[bufferSize + 2];
		}
		if (_yyBuffer != null)
		{
			_yyBuffer[0] = 0;
		}
<#else>
		if (_yyBuffer != null && bufferSize != _yyBuffer.length)
			_yyBuffer = new <#if unicode>char<#else>byte</#if>[bufferSize];
</#if>
	}

	/**
	 * Reset the internal state to reuse the same parser.
	 * <p>
	 * Note, it does not change the buffer size, the input buffer, and the input stream.
	 * <p>
	 * Making this function protected so that it can be enabled only if the child class
	 * decides to make it public.
	 */
	protected void reset ()
	{
<#if parser?has_content>
		// reset parser state
		_yyLookaheadStack.clear ();
		_yyStateStack.clear ();
		_yyArgStart = 0;
		_yyValue = null;
<#if parser.recovery>
		_yyInError = false;
		_yyFailedToken = null;
</#if>
</#if>

<#if lexer?has_content>
		// reset lexer state
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
<#if lexer.eob>
		if (_yyBuffer != null)
		{
			_yyBuffer[0] = 0;
		}
</#if>
		_yyBaseState = 0;
		_yyTextStart = 0;
		_yyLength = 0;
<#if lexer.groups>
		_yyGroupCase = 0;
</#if>

		if (_yyLexerStack != null)
			_yyLexerStack.clear ();
		if (_yyInputStack != null)
			_yyInputStack.clear ();

<#if lexer.position>
		// the buffer is empty, so the current input is the last one set
		String name = _yyEnd.name;
		for (YYPosition input = _yyNextInput; input != null; input = input.next)
		{
			name = input.name;
		}
		_yyStart.set (new YYPosition (name));
		_yyEnd.set (_yyStart);
		_yyNextInput = null;
		_yyTokenOpen = false;

</#if>
<#if lexer.bol>
		_yyIsNextBOL = true;
		_yyBOL = true;
		_yyBOLSet = false;
	<#if lexer.yywrap>
		_yyWrapBOLs.clear ();
	</#if>
</#if>
<#if lexer.lineMode>
		_yyLineNumber = 1;
		_yyNewLines = 0;
</#if>
</#if>
	}

<#if lexer.eob>
	// the final DFA state of yyLexSlow ()
	private int _yySlowState;

	/**
	 * Matches a token that reaches the end of the input or contains a \0,
	 * the cases that the DFA loop in yyLex () leaves out.  It matches the
	 * token from its start again, checking for the end of the buffer on
	 * each character.
	 *
	 * @param	startState
	 *			the start state of the token.
	 * @param	atEof
	 *			whether the input is already at its end.
	 * @return	the length of the match.  The final state is in _yySlowState.
	 * @throws	IOException
	 *			in case of I/O error.
	 */
	private int yyLexSlow (int startState, boolean atEof) throws IOException
	{
<#if lexer.table == "ecs" || lexer.table == "compressed">
		char[] cc_ecs = cc_lexer.ecs;
</#if>
<#if premul>
		${premulType}[] cc_next = cc_lexer.next;
<#elseif lexer.table="compressed">
		char[] cc_next = cc_lexer.next;
		char[] cc_check = cc_lexer.check;
	<#if lexer.dfa.base?has_content>
		char[] cc_base = cc_lexer.base;
	</#if>
	<#if lexer.dfa.default?has_content>
		char[] cc_default = cc_lexer.defaults;
	</#if>
	<#if lexer.dfa.meta?has_content>
		char[] cc_meta = cc_lexer.meta;
	</#if>
		int cc_symbol;
</#if>
<#if premul>
		// column 0 of each row is the accept value
		${premulType}[] cc_accept = cc_next;
<#else>
		char[] cc_accept = cc_lexer.accept;
</#if>
		char[] cc_nul = cc_lexer.nul;

		int cc_matchedState = startState;
		int cc_toState;
		int matchedLength = 0;
		int lookahead = _yyMatchStart;
		int cc_backupMatchedState = startState;
		int cc_backupMatchedLength = 0;

		while (true)
		{
			if (lookahead == _yyBufferEnd)
			{
				int lookPos = lookahead - _yyMatchStart;
				if (!atEof && yyRefreshBuffer ())
				{
					lookahead = _yyMatchStart + lookPos;
					continue;
				}
				atEof = true;
				lookahead = _yyMatchStart + lookPos;

				// <<EOF>>
<@cc_transition indent="\t\t\t\t" state="cc_matchedState" ch=lexer.eof?c mask=false/>
				if (cc_toState != 0)
				{
					cc_matchedState = cc_toState;
				}
				else
				{
					cc_matchedState = cc_backupMatchedState;
					matchedLength = cc_backupMatchedLength;
				}
				break;
			}

			int ch = _yyBuffer[lookahead]<#if !unicode> & 0xff</#if>;
			if (ch == 0)
			{
				// a \0 in the input
				cc_toState = <@cc_state "cc_nul[" + "cc_matchedState" + (premul?then(" / " + premulWidth, "")) + "]"/>;
			}
			else
			{
<@cc_transition indent="\t\t\t\t" state="cc_matchedState" ch="ch" mask=false/>
			}
			if (cc_toState == 0)
			{
				cc_matchedState = cc_backupMatchedState;
				matchedLength = cc_backupMatchedLength;
				break;
			}

			cc_matchedState = cc_toState;
			++lookahead;
			++matchedLength;
			if (cc_accept[cc_matchedState] > 0)
			{
				cc_backupMatchedState = cc_matchedState;
				cc_backupMatchedLength = matchedLength;
			}
<#if lexer.lineMode>
			if (ch == '\n')
			{
				cc_matchedState = cc_backupMatchedState;
				matchedLength = cc_backupMatchedLength;
				break;
			}
</#if>
		}
		_yySlowState = cc_matchedState;
		return matchedLength;
	}

</#if>
	/**
	 * Call this function to start the scanning of the input.
	 *
	 * @return	a token or status value.
	 * @throws	IOException
	 *			in case of I/O error.
	 */
	<#if parser?has_content>protected<#else>public</#if> int yyLex () throws IOException
	{
<#if code.lexerprolog?has_content>
	${code.lexerprolog}
</#if>

<#if lexer.eob>
<#if lexer.table == "ecs" || lexer.table == "compressed">
		char[] cc_ecs = cc_lexer.ecs;
</#if>
<#if premul>
		${premulType}[] cc_next = cc_lexer.next;
<#elseif lexer.table="compressed">
		char[] cc_next = cc_lexer.next;
		char[] cc_check = cc_lexer.check;
	<#if lexer.dfa.base?has_content>
		char[] cc_base = cc_lexer.base;
	</#if>
	<#if lexer.dfa.default?has_content>
		char[] cc_default = cc_lexer.defaults;
	</#if>
	<#if lexer.dfa.meta?has_content>
		char[] cc_meta = cc_lexer.meta;
	</#if>
</#if>
<#if premul>
		// column 0 of each row is the accept value
		${premulType}[] cc_accept = cc_next;
<#else>
		char[] cc_accept = cc_lexer.accept;
</#if>

		if (_yyBuffer == null)
		{
			// the two end-of-buffer sentinels are already in place
			_yyBuffer = new <#if unicode>char<#else>byte</#if>[_yyBufferSize + 2];
		}
<#if lexer.table == "compressed">
		int cc_symbol;
</#if>

		cc_token:
		while (true)
		{
<#if lexer.position>
			// done here since the action of the last token may have used return or continue
			yyEndToken ();

</#if>
			// read _yyBuffer on each token since an action may replace it,
			// such as yyPopInput () when the restored characters do not fit
			<#if unicode>char<#else>byte</#if>[] cc_buffer = _yyBuffer;

<#if lexer.lineMode>
			if (_yyNewLines > 0)		// faster than a write for each token
			{
				_yyLineNumber += _yyNewLines;
				_yyNewLines = 0;
			}
</#if>

			// initiate variables necessary for lookup
<#if lexer.bol>
	<#if lexer.yywrap>
			// An input ends after a token that ends there, so yyWrap () decides.
			// For a token that goes on after it, a setBOL () call in the action does.
			java.util.Map.Entry<Integer, Boolean> cc_nextBOL = yyReachWrapBOL ();
			if (cc_nextBOL != null && (!_yyBOLSet || cc_nextBOL.getKey () == _yyMatchStart))
			{
				_yyIsNextBOL = cc_nextBOL.getValue ();
			}
	</#if>
			// _yyIsNextBOL stays until the token is matched, in case that reading
			// more input throws an exception and yyLex () is called again
			_yyBOL = _yyIsNextBOL;
			if (_yyBOLSet)		// faster than a write for each token
			{
				_yyBOLSet = false;
			}
	<#if lexer.bolStates>
			int cc_startState = <@cc_state "_yyBaseState + (_yyBOL ? 1 : 0)"/>;
	<#else>
			int cc_startState = <@cc_state "_yyBaseState"/>;
	</#if>
<#else>
			int cc_startState = <@cc_state "_yyBaseState"/>;
</#if>
			int cc_matchedState = cc_startState;
			int cc_toState;

			int cc_matchedLength = 0;
			int cc_lookahead = _yyMatchStart;

<#if lexer.backup>
			int cc_backupMatchedState = cc_matchedState;
			int cc_backupMatchedLength = 0;
</#if>

			// The DFA lookup.  There is no end-of-buffer check here: the
			// \0 sentinel after the last character leads to the
			// end-of-buffer state, which accepts case ${lexer.eobCase}.
			while (true)
			{
<#if lexer.lineMode>
				<#if unicode>char<#else>byte</#if> cc_ch = cc_buffer[cc_lookahead];
</#if>
<@cc_transition indent="\t\t\t\t" state="cc_matchedState" ch=(lexer.lineMode?then("cc_ch", "cc_buffer[cc_lookahead]")) mask=true/>

<#if lexer.backup>
				if (cc_toState == 0)
				{
<#if debug>
					// the end-of-buffer state is not a real backup
					if (cc_accept[cc_matchedState] != ${lexer.eobCase})
					{
						debugLexerBackup (_yyBaseState, <@cc_stateNum "cc_matchedState"/>, new String (_yyBuffer, _yyMatchStart, cc_matchedLength));
					}
</#if>
					cc_matchedState = cc_backupMatchedState;
					cc_matchedLength = cc_backupMatchedLength;
					break;
				}
<#else>
				if (cc_toState == 0)
					break;
</#if>

				cc_matchedState = cc_toState;
				++cc_lookahead;
				++cc_matchedLength;

<#if lexer.backup>
				if (cc_accept[cc_matchedState] > 0)
				{
					cc_backupMatchedState = cc_toState;
					cc_backupMatchedLength = cc_matchedLength;
				}
</#if>
<#if lexer.lineMode>
				if (cc_ch == '\n')
				{
<#if lexer.backup>
					cc_matchedState = cc_backupMatchedState;
					cc_matchedLength = cc_backupMatchedLength;
</#if>
					break;
				}
</#if>
			}

			cc_match:
			while (true)
			{
				_yyTextStart = _yyMatchStart;
				_yyMatchStart += cc_matchedLength;
				_yyLength = cc_matchedLength;
<#if lexer.bol>
				// after an empty token, <<EOF>>, the next one is at the same place
				_yyIsNextBOL = cc_matchedLength == 0 && _yyBOL;
</#if>
<#if lexer.groups>
				_yyGroupCase = 0;
</#if>

<#if debug>
				if (cc_accept[cc_matchedState] != ${lexer.eobCase})
				{
					debugLexer (_yyBaseState, <@cc_stateNum "cc_matchedState"/>, cc_accept[cc_matchedState]);
				}
</#if>

<#if lexer.position>
				yyStartToken ();
				_yyTokenOpen = true;
				_yyTokenNewLine = false;
</#if>
				// "continue" in an action leaves this loop, not cc_match
				do
				switch (cc_accept[cc_matchedState])
				{
					case ${lexer.eobCase}:	// end of buffer, or a \0 in the input
					{
						// The match ends with the \0 that led to this state, so
						// take the match back.
						_yyMatchStart = _yyTextStart;

						// The usual case: the end-of-buffer sentinel.  Read more
						// input and match the token again from its start.
						boolean cc_atEnd = (_yyTextStart + cc_matchedLength - 1 == _yyBufferEnd);
<#if lexer.bol>
						// this token is still to be matched, so keep its BOL status
						_yyIsNextBOL = _yyBOL;
</#if>
						if (cc_atEnd && yyRefreshBuffer ())
						{
							continue cc_token;
						}

						// The rare cases, the end of the input and a \0 in the
						// input, are matched outside of this method.
						cc_matchedLength = yyLexSlow (cc_startState, cc_atEnd);
						cc_matchedState = _yySlowState;
						continue cc_match;
					}
<#list lexer.cases as i>
		<#if !i.internal>
			<#list i.patterns as p>
					case ${p.caseValue}:	// ${cc_comment (p.pattern)}
					{
				<#if p.trailWholeChars>
						// the length is in characters, which can be one or two chars each
						_yyMatchStart = Character.offsetByCodePoints (_yyBuffer, _yyTextStart, _yyLength, <#if (p.trailContext % 2) == 1>_yyTextStart, <#else>_yyMatchStart, -</#if>${p.trailLength});
						_yyLength = _yyMatchStart - _yyTextStart;
				<#elseif p.trailHead??>
						_yyLength = yyTrailSplit ("${p.trailHead?j_string}", "${p.trailTail?j_string}");
						_yyMatchStart = _yyTextStart + _yyLength;
				<#elseif p.trailContext != 0 && p.trailContext != 3>
					<#if (p.trailContext % 2) == 1>
						_yyLength = ${p.trailLength};
						_yyMatchStart = _yyTextStart + ${p.trailLength};
					<#else>
						_yyLength -= ${p.trailLength};
						_yyMatchStart -= ${p.trailLength};
					</#if>
				</#if>
				<#if (lexer.bol || lexer.lineMode) && (p.newLine || p.trailContext != 0)>
						yyCheckNewLine ();
				</#if>
				<#if lexer.position && p.newLine>
						_yyTokenNewLine = true;
				</#if>
				<#if p.groups?has_content>
						_yyGroupCase = ${p.caseValue};
						_yyGroupLength = _yyLength;
				</#if>
						${i.action}
					}
					case ${p.caseValue + lexer.caseCount + 1}: break;
			</#list>
		<#else>
			<#list i.patterns as p>
					case ${p.caseValue}:	// ${cc_comment (p.pattern)}
					{
				<#if (lexer.bol || lexer.lineMode) && (p.newLine || p.trailContext != 0)>
						yyCheckNewLine ();
				</#if>
				<#if lexer.position && p.newLine>
						_yyTokenNewLine = true;
				</#if>
				<#if p.pattern == "<<EOF>>">
						return 0;			// default EOF action
				<#else>
						echo ();			// default character action
				</#if>
					}
					case ${p.caseValue + lexer.caseCount + 1}: break;
			</#list>
		</#if>
</#list>
					default:
						throw new IOException ("Internal error in ${ccclass} lexer.");
				}
				while (false);
				break;
			}

<#else>
<#if lexer.table == "ecs" || lexer.table == "compressed">
		char[] cc_ecs = cc_lexer.ecs;
</#if>
<#if premul>
		${premulType}[] cc_next = cc_lexer.next;
<#elseif lexer.table="compressed">
		char[] cc_next = cc_lexer.next;
		char[] cc_check = cc_lexer.check;
	<#if lexer.dfa.base?has_content>
		char[] cc_base = cc_lexer.base;
	</#if>
	<#if lexer.dfa.default?has_content>
		char[] cc_default = cc_lexer.defaults;
	</#if>
	<#if lexer.dfa.meta?has_content>
		char[] cc_meta = cc_lexer.meta;
	</#if>
</#if>
<#if premul>
		// column 0 of each row is the accept value
		${premulType}[] cc_accept = cc_next;
<#else>
		char[] cc_accept = cc_lexer.accept;
</#if>

		while (true)
		{
<#if lexer.position>
			// done here since the action of the last token may have used return or continue
			yyEndToken ();

</#if>
			// read _yyBuffer on each token since an action may replace it,
			// such as yyPopInput () when the restored characters do not fit
			<#if unicode>char<#else>byte</#if>[] cc_buffer = _yyBuffer;

<#if lexer.lineMode>
			if (_yyNewLines > 0)		// faster than a write for each token
			{
				_yyLineNumber += _yyNewLines;
				_yyNewLines = 0;
			}
</#if>

			// initiate variables necessary for lookup
<#if lexer.bol>
	<#if lexer.yywrap>
			// An input ends after a token that ends there, so yyWrap () decides.
			// For a token that goes on after it, a setBOL () call in the action does.
			java.util.Map.Entry<Integer, Boolean> cc_nextBOL = yyReachWrapBOL ();
			if (cc_nextBOL != null && (!_yyBOLSet || cc_nextBOL.getKey () == _yyMatchStart))
			{
				_yyIsNextBOL = cc_nextBOL.getValue ();
			}
	</#if>
			// _yyIsNextBOL stays until the token is matched, in case that reading
			// more input throws an exception and yyLex () is called again
			_yyBOL = _yyIsNextBOL;
			if (_yyBOLSet)		// faster than a write for each token
			{
				_yyBOLSet = false;
			}
	<#if lexer.bolStates>
			int cc_matchedState = <@cc_state "_yyBaseState + (_yyBOL ? 1 : 0)"/>;
	<#else>
			int cc_matchedState = <@cc_state "_yyBaseState"/>;
	</#if>
<#else>
			int cc_matchedState = <@cc_state "_yyBaseState"/>;
</#if>

			int cc_matchedLength = 0;

			int cc_internalBufferEnd = _yyBufferEnd;
			int cc_lookahead = _yyMatchStart;

<#if lexer.backup>
			int cc_backupMatchedState = cc_matchedState;
			int cc_backupMatchedLength = 0;
</#if>

			// the DFA lookup
			while (true)
			{
				// check buffer status
				if (cc_lookahead < cc_internalBufferEnd)
				{
					// now okay to process the character
					int cc_toState;
<#if lexer.lineMode>
					<#if unicode>char<#else>byte</#if> cc_ch = cc_buffer[cc_lookahead];
</#if>
<#if premul && lexer.table == "full">
					cc_toState = cc_next[cc_matchedState + 1 + (<#if lexer.lineMode>cc_ch<#else>cc_buffer[cc_lookahead]</#if><#if !unicode> & 0xff</#if>)];
<#elseif premul>
					cc_toState = cc_next[cc_matchedState + cc_ecs[<#if lexer.lineMode>cc_ch<#else>cc_buffer[cc_lookahead]</#if><#if !unicode> & 0xff</#if>]];
<#elseif lexer.table == "full">
					cc_toState = cc_next[cc_matchedState][<#if lexer.lineMode>cc_ch<#else>cc_buffer[cc_lookahead]</#if><#if !unicode> & 0xff</#if>];
<#else>
					int cc_symbol = cc_ecs[<#if lexer.lineMode>cc_ch<#else>cc_buffer[cc_lookahead]</#if><#if !unicode> & 0xff</#if>];
					cc_toState = cc_matchedState;
	<#if !lexer.dfa.default?has_content>
					if (cc_check[cc_symbol + cc_base[cc_matchedState]] == cc_matchedState)
						cc_toState = cc_next[cc_symbol + cc_base[cc_matchedState]];
					else
						cc_toState = 0;
	<#elseif !lexer.dfa.meta?has_content>
					while (cc_check[cc_symbol + cc_base[cc_toState]] != cc_toState)
					{
						cc_toState = cc_default[cc_toState];
						if (cc_toState >= ${lexer.dfa.size})
							cc_symbol = 0;
					}
					cc_toState = cc_next[cc_symbol + cc_base[cc_toState]];
	<#else>
					while (cc_check[cc_symbol + cc_base[cc_toState]] != cc_toState)
					{
						cc_toState = cc_default[cc_toState];
						if (cc_toState >= ${lexer.dfa.size})
							cc_symbol = cc_meta[cc_symbol];
					}
					cc_toState = cc_next[cc_symbol + cc_base[cc_toState]];
	</#if>
</#if>

<#if lexer.backup>
					if (cc_toState == 0)
					{
	<#if debug>
						debugLexerBackup (_yyBaseState, <@cc_stateNum "cc_matchedState"/>, new String (_yyBuffer, _yyMatchStart, cc_matchedLength));
	</#if>
						cc_matchedState = cc_backupMatchedState;
						cc_matchedLength = cc_backupMatchedLength;
						break;
					}
<#else>
					if (cc_toState == 0)
						break;
</#if>

					cc_matchedState = cc_toState;
					++cc_lookahead;
					++cc_matchedLength;

<#if lexer.backup>
					if (cc_accept[cc_matchedState] > 0)
					{
						cc_backupMatchedState = cc_toState;
						cc_backupMatchedLength = cc_matchedLength;
					}
</#if>
<#if lexer.lineMode>
					if (cc_ch == '\n')
					{
	<#if lexer.backup>
						cc_matchedState = cc_backupMatchedState;
						cc_matchedLength = cc_backupMatchedLength;
	</#if>
						break;
					}
</#if>
				}
				else
				{
					int cc_lookPos = cc_lookahead - _yyMatchStart;
					boolean cc_refresh = yyRefreshBuffer ();
					cc_buffer = _yyBuffer;
					cc_internalBufferEnd = _yyBufferEnd;
					cc_lookahead = _yyMatchStart + cc_lookPos;
<#if lexer.bol && lexer.yywrap>
					java.util.Map.Entry<Integer, Boolean> cc_wrapBOL = yyReachWrapBOL ();
					if (cc_wrapBOL != null)
					{
						// yyWrap () set the BOL status of this token, which has
						// no characters yet
						_yyBOL = cc_wrapBOL.getValue ();
	<#if lexer.bolStates>
						cc_matchedState = <@cc_state "_yyBaseState + (_yyBOL ? 1 : 0)"/>;
		<#if lexer.backup>
						cc_backupMatchedState = cc_matchedState;
		</#if>
	</#if>
					}
</#if>
					if (! cc_refresh)
					{
						// <<EOF>>
						int cc_toState;
<#if premul && lexer.table == "full">
						cc_toState = cc_next[cc_matchedState + ${lexer.eof + 1}];
<#elseif premul>
						cc_toState = cc_next[cc_matchedState + cc_ecs[${lexer.eof}]];
<#elseif lexer.table == "full">
						cc_toState = cc_next[cc_matchedState][${lexer.eof}];
<#elseif lexer.table == "compressed">
						int cc_symbol = cc_ecs[${lexer.eof}];
	<#if !lexer.dfa.default?has_content>
						if (cc_check[cc_symbol + cc_base[cc_matchedState]] == cc_matchedState)
							cc_toState = cc_next[cc_symbol + cc_base[cc_matchedState]];
						else
							cc_toState = 0;
	<#elseif !lexer.dfa.meta?has_content>
						cc_toState = cc_matchedState;
						while (cc_check[cc_symbol + cc_base[cc_toState]] != cc_toState)
						{
							cc_toState = cc_default[cc_toState];
							if (cc_toState >= ${lexer.dfa.size})
								cc_symbol = 0;
						}
						cc_toState = cc_next[cc_symbol + cc_base[cc_toState]];
	<#else>
						cc_toState = cc_matchedState;
						while (cc_check[cc_symbol + cc_base[cc_toState]] != cc_toState)
						{
							cc_toState = cc_default[cc_toState];
							if (cc_toState >= ${lexer.dfa.size})
								cc_symbol = cc_meta[cc_symbol];
						}
						cc_toState = cc_next[cc_symbol + cc_base[cc_toState]];
	</#if>

</#if>
						if (cc_toState != 0)
							cc_matchedState = cc_toState;
<#if lexer.backup>
						else
						{
							cc_matchedState = cc_backupMatchedState;
							cc_matchedLength = cc_backupMatchedLength;
						}
</#if>
						break;
					}
				}
			}

			_yyTextStart = _yyMatchStart;
			_yyMatchStart += cc_matchedLength;
			_yyLength = cc_matchedLength;
<#if lexer.bol>
			// after an empty token, <<EOF>>, the next one is at the same place
			_yyIsNextBOL = cc_matchedLength == 0 && _yyBOL;
</#if>
<#if lexer.groups>
			_yyGroupCase = 0;
</#if>

<#if debug>
			debugLexer (_yyBaseState, <@cc_stateNum "cc_matchedState"/>, cc_accept[cc_matchedState]);
</#if>

<#if lexer.position>
			yyStartToken ();
			_yyTokenOpen = true;
			_yyTokenNewLine = false;
</#if>
			switch (cc_accept[cc_matchedState])
			{
<#list lexer.cases as i>
	<#if !i.internal>
		<#list i.patterns as p>
				case ${p.caseValue}:	// ${cc_comment (p.pattern)}
				{
			<#if p.trailWholeChars>
					// the length is in characters, which can be one or two chars each
					_yyMatchStart = Character.offsetByCodePoints (_yyBuffer, _yyTextStart, _yyLength, <#if (p.trailContext % 2) == 1>_yyTextStart, <#else>_yyMatchStart, -</#if>${p.trailLength});
					_yyLength = _yyMatchStart - _yyTextStart;
			<#elseif p.trailHead??>
					_yyLength = yyTrailSplit ("${p.trailHead?j_string}", "${p.trailTail?j_string}");
					_yyMatchStart = _yyTextStart + _yyLength;
			<#elseif p.trailContext != 0 && p.trailContext != 3>
				<#if (p.trailContext % 2) == 1>
					_yyLength = ${p.trailLength};
					_yyMatchStart = _yyTextStart + ${p.trailLength};
				<#else>
					_yyLength -= ${p.trailLength};
					_yyMatchStart -= ${p.trailLength};
				</#if>
			</#if>
			<#if (lexer.bol || lexer.lineMode) && (p.newLine || p.trailContext != 0)>
					yyCheckNewLine ();
			</#if>
			<#if lexer.position && p.newLine>
					_yyTokenNewLine = true;
			</#if>
			<#if p.groups?has_content>
					_yyGroupCase = ${p.caseValue};
					_yyGroupLength = _yyLength;
			</#if>
					${i.action}
				}
				case ${p.caseValue + lexer.caseCount + 1}: break;
		</#list>
	<#else>
		<#list i.patterns as p>
				case ${p.caseValue}:	// ${cc_comment (p.pattern)}
				{
			<#if (lexer.bol || lexer.lineMode) && (p.newLine || p.trailContext != 0)>
					yyCheckNewLine ();
			</#if>
			<#if lexer.position && p.newLine>
					_yyTokenNewLine = true;
			</#if>
			<#if p.pattern == "<<EOF>>">
					return 0;			// default EOF action
			<#else>
					echo ();			// default character action
			</#if>
				}
				case ${p.caseValue + lexer.caseCount + 1}: break;
		</#list>
	</#if>
</#list>
				default:
					throw new IOException ("Internal error in ${ccclass} lexer.");
			}

</#if>
		}
	}
</#if>
<#if !lexer?has_content>
	/**
	 * Override this function to start the scanning of the input.  This function
	 * is used by the parser to scan the tokens.
	 *
	 * @return	a status value.
	 * @throws	IOException
	 *			in case of I/O error.
	 */
	protected int yyLex () throws IOException
	{
		return 0;
	}

	/**
	 * Return the object associate with the token.  This function is only generated
	 * when the lexer is not specified.
	 *
	 * @return	the object associated with the token.
	 */
	protected Object yyValue ()
	{
		return null;
	}
</#if>

<#if parser?has_content>
	/**
	 * Obtain the string representation for a symbol, which includes terminals
	 * and non-terminals.
	 *
	 * @param	symbol
	 *			The integer value of a symbol
	 * @return	the string representation of the symbol
	 */
	protected String getSymbolName (int symbol)
	{
		if (symbol < 0 || symbol >= (256 + cc_parser_symbol.symbols.length))
			return "Unknown symbol: " + symbol;
		switch (symbol)
		{
			case 0:
				return "$";
			case 1:
				return "error";
			case '\n':
				return "'\\n'";
			case '\r':
				return "'\\r'";
			case '\t':
				return "'\\t'";
			case '\\':
				return "'\\\\'";
			default:
				if (symbol > 255)
					return cc_parser_symbol.symbols[symbol - 256];
				if (symbol < 32 || symbol >= 127)
					return "'\\x" + Integer.toHexString (symbol) + "'";
				return "'" + ((char)symbol) + "'";
		}
	}

<#if parser.recovery && parser.namedTokens?has_content>
	/**
	 * Get the name of a token for error messages.
	 *
	 * @param	token
	 *			the value of the token.  0 is the end of the input.
	 * @return	the readable name if the grammar gives one, or the same as
	 *			getSymbolName (int).
	 */
	protected String yyGetTokenName (int token)
	{
		switch (token)
		{
			case 0:
				return "end of input";
	<#list parser.namedTokens as t>
			case ${t.value?c}:
				return "${t.readableName?j_string}";
	</#list>
			default:
				return getSymbolName (token);
		}
	}

</#if>
	/**
	 * Get the debugging string that represent the current parsing stack.
	 *
	 * @param	states
	 *			the current stack
	 * @return	a string representation of the parsing stack.
	 */
	protected String getStateString (Collection<YYParserState> states)
	{
		StringBuffer buffer = new StringBuffer ();
		boolean first = true;
		for (YYParserState state : states)
		{
			if (!first)
				buffer.append (" ");
			if (state.token < 0)
				buffer.append (state.token);
			else
				buffer.append (getSymbolName (state.token));
			first = false;
		}
		return buffer.toString ();
	}

	<#if debug>
	protected boolean debugParser (int fromState, int toState, int reduceState, int symbol)
	{
		if (toState == 0)
			System.err.println ("parser: " + fromState + " -> " + toState + " on " + getSymbolName (symbol) + ", error");
		else if (toState < 0)
			System.err.println ("parser: " + fromState + " -> " + toState + " on " + getSymbolName (symbol) + ", reduce " + getSymbolName (cc_parser_symbol.reverseECS[reduceState]));
		else
			System.err.println ("parser: " + fromState + " -> " + toState + " on " + getSymbolName (symbol) + ", shift");
		return true;
	}
	</#if>

	/**
	 * Call this function to start parsing.
	 *
	 * @return	0 if everything is okay, or 1 if an error occurred.
	 * @throws	IOException
	 *			in case of error
	 */
<#if parser.getProperty("SuppressUnCheckWarning")?has_content && parser.getProperty("SuppressUnCheckWarning")?string == 'true'>
	@SuppressWarnings ("unchecked") 
</#if>
	public int yyParse () throws IOException
	{
 <#if code.parserprolog?has_content>
		${code.parserprolog}

 </#if>
		char[] cc_ecs = cc_parser.ecs;
<@cc_parserTables/>
		char[] cc_rule = cc_parser.rule;
		char[] cc_lhs = cc_parser.lhs;

		ArrayList<YYParserState> cc_lookaheadStack = _yyLookaheadStack;
		ArrayList<YYParserState> cc_stateStack = _yyStateStack;

		if (cc_stateStack.size () == 0)
<#if positions>
		{
			YYParserState cc_first = new YYParserState ();
			cc_first.start = yyNextStart ();
			cc_first.end = cc_first.start;
			cc_stateStack.add (cc_first);
		}
<#else>
			cc_stateStack.add (new YYParserState ());
</#if>

		int cc_toState;

<#if parser.captureList>
		ArrayList<Object[]> cc_captureList = null;
</#if>
		for (;;)
		{
			YYParserState cc_lookahead;

			int cc_fromState;
			char cc_ch;

			//
			// check if there are any lookahead tokens on stack
			// if not, then call yyLex ()
			//
			if (cc_lookaheadStack.size () == 0)
			{
<#if lexer?has_content>
				_yyValue = null;
				int cc_val = yyLex ();
<#else>
				int cc_val = yyLex ();
				_yyValue = yyValue ();
</#if>
				// a token value that the grammar does not know is unhandled (2)
				cc_ch = (cc_val >= 0 && cc_val <= ${parser.maxTerminal}) ? cc_ecs[cc_val] : 2;
<#if parser.ignoreList>
				if (cc_ch == 3)	// Ignore List
				{
					continue;
				}
</#if>
<#if parser.captureList>
				else if (cc_ch == 4)	// Capture List
				{
					if (cc_captureList == null)
					{
						cc_captureList = new ArrayList<Object[]> ();
					}
					cc_captureList.add (new Object[] { yyGetInteger (cc_val), _yyValue });
					continue;
				}
</#if>
				cc_lookahead = new YYParserState (cc_val, _yyValue);
<#if positions>
				yyFindEnd ();
				cc_lookahead.start = _yyStart.copy ();
				cc_lookahead.end = _yyEnd.copy ();
</#if>
<#if parser.captureList>
				cc_lookahead.captureList = cc_captureList;
				cc_captureList = null;
</#if>
				cc_lookaheadStack.add (cc_lookahead);
			}
			else
			{
				cc_lookahead = cc_lookaheadStack.get (cc_lookaheadStack.size () - 1);
				cc_ch = (cc_lookahead.token >= 0 && cc_lookahead.token <= ${parser.maxTerminal}) ? cc_ecs[cc_lookahead.token] : 2;
			}

			cc_fromState = cc_stateStack.get (cc_stateStack.size () - 1).state;
<@cc_parserAction/>

<#if debug>
			debugParser (cc_fromState, cc_toState, cc_toState < 0 ? cc_parser.lhs[-cc_toState] : 0, cc_lookahead.token);
</#if>

			//
			// check the value of toState and determine what to do
			// with it
			//
			if (cc_toState > 0)
			{
<#if parser.recovery>
				if (cc_ch == 1 && cc_lookaheadStack.size () > 1)
				{
					YYParserState cc_failed = cc_lookaheadStack.get (cc_lookaheadStack.size () - 2);
					if (cc_failed != _yyFailedToken || cc_stateStack.size () < _yyFailedSize)
					{
						_yyFailedToken = cc_failed;
						_yyFailedSize = cc_stateStack.size ();
						_yyFailedStates.clear ();
						_yyFailedStates.add (cc_fromState);
					}
					else if (!_yyFailedStates.contains (cc_fromState))
					{
						// another rule can go on with this token
						_yyFailedStates.add (cc_fromState);
					}
					else
					{
						// The last recovery did not get past this token.  Skip
						// it, or the parser would repeat the same steps forever.
						if (cc_failed.token == 0)
						{
							return 1;
						}
<#if positions>
						cc_lookahead.cover (cc_failed, false);
</#if>
						cc_lookaheadStack.remove (cc_lookaheadStack.size () - 2);
					}
				}
</#if>
				// shift
				cc_lookahead.state = cc_toState;
				cc_stateStack.add (cc_lookahead);
				cc_lookaheadStack.remove (cc_lookaheadStack.size () - 1);
				continue;
			}
			else if (cc_toState == 0)
			{
<#if parser.recovery>
				// error
				if (_yyInError)
				{
					// first check if the error is at the lookahead
					if (cc_ch == 1)
					{
						// so we need to reduce the stack until a state with reduceable
						// action is found
						if (_yyStateStack.size () > 1)
<#if positions>
							cc_lookahead.cover (_yyStateStack.remove (_yyStateStack.size () - 1), true);
<#else>
							_yyStateStack.remove (_yyStateStack.size () - 1);
</#if>
						else
							return 1;	// can't do much we exit the parser
					}
					else
					{
						// this means that we need to dump the lookahead.
						if (cc_ch == 0)		// can't do much with EOF;
							return 1;
<#if positions>
						// the error token, if it is on top of the stack, covers it
						if (cc_stateStack.get (cc_stateStack.size () - 1).token == 1)
						{
							cc_stateStack.get (cc_stateStack.size () - 1).cover (cc_lookahead, false);
						}
</#if>
						cc_lookaheadStack.remove (cc_lookaheadStack.size () - 1);
					}
					continue;
				}
				else
				{
					if (yyParseError (cc_lookahead.token))
						return 1;
	<#if debug>
					System.err.println ("parser: inject error token as lookahead");
	</#if>
<#if positions>
					YYParserState cc_error = new YYParserState (1, _yyValue);
					// it covers nothing yet
					cc_error.start = cc_lookahead.start;
					cc_error.end = cc_lookahead.start;
					_yyLookaheadStack.add (cc_error);
<#else>
					_yyLookaheadStack.add (new YYParserState (1, _yyValue));
</#if>
					_yyInError = true;
					continue;
				}
<#else>
				return 1;
</#if>
			}
<#if parser.recovery>
			_yyInError = false;
</#if>
			// now the reduce action
			int cc_ruleState = -cc_toState;

			_yyArgStart = cc_stateStack.size () - cc_rule[cc_ruleState] - 1;
			//
			// find the state that said need this non-terminal
			//
			cc_fromState = cc_stateStack.get (_yyArgStart).state;

			//
			// find the state to goto after shifting the non-terminal
			// onto the stack.
			//
			if (cc_ruleState == 1)
				cc_toState = 0;			// reset the parser
			else
			{
<@cc_parserGoto/>
			}

			_yyValue = null;

<#if positions>
			yyFindRule ();

</#if>
			switch (cc_ruleState)
			{
				case 1:					// accept
					return 0;
<#list parser.cases as i>
<#if i.type == 'n'>
<#list i.rhs as p>
				case ${p.caseValue}:	// ${i.rule} : ${cc_terms (p.terms)}
<#if p.translatedTerms??>					// converted to ${i.rule} : ${cc_terms (p.translatedTerms)} </#if>
				{
					<#list p.action?actioncode() as a><#if a_index % 2 == 0>${a}<#else><#if a == "$">_yyValue<#else><@type p a parser.formats "yyGetValue (" + a + ")"/></#if></#if></#list>
				}
				case ${p.caseValue + parser.caseCount}: break;
</#list>
<#elseif i.type == '?'>
<#list i.rhs as p>
				// internally generated optional rule
				case ${p.caseValue}:	// ${i.rule} : ${cc_terms (p.terms)}
				{
				<#if p_index == 0>
					_yyValue = null;
				<#else>
					<#if p.termCount == 1>
					_yyValue = yyGetValue (1);
					<#else>
					org.yuanheng.cookcc.ASTNode cc_ast = new org.yuanheng.cookcc.ASTNode (${i.symbol}, "${i.rule}", ${p.caseValue});
					for (int cc_i = 0; cc_i < ${p.termCount}; ++cc_i)
					{
						cc_ast.add (yyGetValue (cc_i + 1));
					}
<#if positions>
<@cc_astPosition/>
</#if>
					_yyValue = cc_ast;
					</#if>
				</#if>
					break;
				}
</#list>
<#elseif i.type == '*'>
<#list i.rhs as p>
				// internally generated optional list rule
				case ${p.caseValue}:	// ${i.rule} : ${cc_terms (p.terms)}
				{
				<#if p_index == 0>
<#if positions>
					org.yuanheng.cookcc.ASTListNode cc_ast = new org.yuanheng.cookcc.ASTListNode (${i.symbol}, "${i.rule}", ${p.caseValue});
<@cc_astPosition/>
					_yyValue = cc_ast;
<#else>
					_yyValue = new org.yuanheng.cookcc.ASTListNode (${i.symbol}, "${i.rule}", ${p.caseValue});
</#if>
				<#else>
					org.yuanheng.cookcc.ASTListNode cc_ast = (org.yuanheng.cookcc.ASTListNode)yyGetValue (1);
					for (int cc_i = 1; cc_i < ${p.termCount}; ++cc_i)
					{
						cc_ast.add (yyGetValue (cc_i + 1));
					}
<#if positions>
<@cc_astPosition/>
</#if>
					_yyValue = cc_ast;
				</#if>
					break;
				}
</#list>
<#elseif i.type == '+'>
<#list i.rhs as p>
				// internally generated list rule
				case ${p.caseValue}:	// ${i.rule} : ${cc_terms (p.terms)}
				{
				<#if p_index == 0>
					org.yuanheng.cookcc.ASTListNode cc_ast = new org.yuanheng.cookcc.ASTListNode (${i.symbol}, "${i.rule}", ${p.caseValue});
					<#if p.termCount == 1>
					cc_ast.add (yyGetValue (1));
					<#else>
					for (int cc_i = 0; cc_i < ${p.termCount}; ++cc_i)
					{
						cc_ast.add (yyGetValue (cc_i + 1));
					}
					</#if>
				<#else>
					org.yuanheng.cookcc.ASTListNode cc_ast = (org.yuanheng.cookcc.ASTListNode)yyGetValue (1);
					for (int cc_i = 1; cc_i < ${p.termCount}; ++cc_i)
					{
						cc_ast.add (yyGetValue (cc_i + 1));
					}
				</#if>
<#if positions>
<@cc_astPosition/>
</#if>
					_yyValue = cc_ast;
					break;
				}
</#list>
<#elseif i.type == '|'>
<#list i.rhs as p>
				// internally generated or rule
				case ${p.caseValue}:	// ${i.rule} : ${cc_terms (p.terms)}
				{
					<#if p.termCount == 1>
					_yyValue = yyGetValue (1);
					<#else>
					org.yuanheng.cookcc.ASTNode cc_ast = new org.yuanheng.cookcc.ASTNode (${i.symbol}, "${i.rule}", ${p.caseValue});
					for (int cc_i = 0; cc_i < ${p.termCount}; ++cc_i)
					{
						cc_ast.add (yyGetValue (cc_i + 1));
					}
<#if positions>
<@cc_astPosition/>
</#if>
					_yyValue = cc_ast;
					</#if>
					break;
				}
</#list>
</#if>
</#list>
				default:
					throw new IOException ("Internal error in ${ccclass} parser.");
			}

			YYParserState cc_reduced = new YYParserState (-cc_ruleState, _yyValue, cc_toState);
<#if positions>
			cc_reduced.start = _yyRuleStart;
			cc_reduced.end = _yyRuleEnd;
</#if>
			_yyValue = null;
			cc_stateStack.subList (_yyArgStart + 1, cc_stateStack.size ()).clear ();
			cc_stateStack.add (cc_reduced);
		}
	}

<#if positions>
	// Finds where the rule being reduced starts and ends.  The start is that of
	// the first symbol that is not empty.  If there is none, the rule is the
	// empty spot after the symbol before it.
	private void yyFindRule ()
	{
		_yyRuleEnd = _yyStateStack.get (_yyStateStack.size () - 1).end;
		_yyRuleStart = _yyRuleEnd;
		for (int i = _yyArgStart + 1; i < _yyStateStack.size (); ++i)
		{
			YYParserState symbol = _yyStateStack.get (i);
			if (symbol.start != symbol.end)
			{
				_yyRuleStart = symbol.start;
				break;
			}
		}
	}

	private YYPosition yyGetStart (int arg)
	{
		return arg == 0 ? _yyRuleStart : _yyStateStack.get (_yyArgStart + arg).start;
	}

	private YYPosition yyGetEnd (int arg)
	{
		return arg == 0 ? _yyRuleEnd : _yyStateStack.get (_yyArgStart + arg).end;
	}

	/**
	 * Get the line that a symbol of the rule starts on.
	 * <p>
	 * A symbol that matched nothing is at the end of the symbol before it.  The
	 * whole rule starts at its first symbol that is not empty.
	 *
	 * @param	arg
	 *			the symbol position starting from 1, or 0 for the whole rule.
	 * @return	the line of the first character of the symbol.
	 */
	protected int yyGetLine (int arg)
	{
		return yyGetStart (arg).line;
	}

	/**
	 * Get the column that a symbol of the rule starts at.  See yyGetLine (int) for the symbol.
	 *
	 * @param	arg
	 *			the symbol position starting from 1, or 0 for the whole rule.
	 * @return	the column of the first character of the symbol.
	 */
	protected int yyGetColumn (int arg)
	{
		return yyGetStart (arg).column;
	}

	/**
	 * Get the offset of a symbol of the rule in its input.  See yyGetLine (int) for the symbol.
	 *
	 * @param	arg
	 *			the symbol position starting from 1, or 0 for the whole rule.
	 * @return	the offset of the first character of the symbol.
	 */
	protected int yyGetOffset (int arg)
	{
		return yyGetStart (arg).offset;
	}

	/**
	 * Get the line right after the last character of a symbol of the rule.  See yyGetLine (int) for the symbol.
	 *
	 * @param	arg
	 *			the symbol position starting from 1, or 0 for the whole rule.
	 * @return	the line on which the symbol ends.
	 */
	protected int yyGetEndLine (int arg)
	{
		return yyGetEnd (arg).line;
	}

	/**
	 * Get the column right after the last character of a symbol of the rule.  See yyGetLine (int) for the symbol.
	 *
	 * @param	arg
	 *			the symbol position starting from 1, or 0 for the whole rule.
	 * @return	the column after the symbol.
	 */
	protected int yyGetEndColumn (int arg)
	{
		return yyGetEnd (arg).column;
	}

	/**
	 * Get the offset right after the last character of a symbol of the rule.  See yyGetLine (int) for the symbol.
	 *
	 * @param	arg
	 *			the symbol position starting from 1, or 0 for the whole rule.
	 * @return	the offset after the symbol.
	 */
	protected int yyGetEndOffset (int arg)
	{
		return yyGetEnd (arg).offset;
	}

	/**
	 * Get the name of the input that a symbol of the rule starts in.  See yyGetLine (int) for the symbol.
	 *
	 * @param	arg
	 *			the symbol position starting from 1, or 0 for the whole rule.
	 * @return	the name given to setInput () or yyPushInput (), or null if
	 *			there was none.
	 */
	protected String yyGetInputName (int arg)
	{
		return yyGetStart (arg).name;
	}

</#if>
<#if parser.recovery>
	/**
	 * This function is used by the error handling grammars to check the immediate
	 * lookahead token on the stack.
	 *
	 * @return	the top of lookahead stack.
	 */
	protected YYParserState yyPeekLookahead ()
	{
		return _yyLookaheadStack.get (_yyLookaheadStack.size () - 1);
	}

	/**
	 * This function is used by the error handling grammars to pop an unwantted
	 * token from the lookahead stack.
	 */
	protected void yyPopLookahead ()
	{
		_yyLookaheadStack.remove (_yyLookaheadStack.size () - 1);
	}

	/**
	 * Clear the error flag.  If this flag is present and the parser again sees
	 * another error transition, it would immediately calls yyParseError, which
	 * would by default exit the parser.
	 * <p>
	 * This function is used in error recovery.
	 */
	protected void yyClearError ()
	{
		_yyInError = false;
	}

	/**
	 * Check if the terminal is not handled by the parser.
	 *
	 * @param	terminal
	 *			terminal obtained from calling yyLex ()
	 * @return	true if the terminal is not handled by the parser.
	 * 			false otherwise.
	 */
	protected boolean isUnhandledTerminal (int terminal)
	{
		return terminal < 0 || terminal > ${parser.maxTerminal} || cc_parser.ecs[terminal] == 2;
	}

	/**
	 * Check if the parser can continue with a token, by going through the
	 * reductions on a copy of the parser states until it shifts the token.
	 *
	 * @param	cc_ch
	 *			the column of the token in the parser table.
	 * @return	true if the parser can shift the token, or accepts the input.
	 */
	private boolean yyIsExpected (char cc_ch)
	{
<@cc_parserTables/>
		char[] cc_rule = cc_parser.rule;
		char[] cc_lhs = cc_parser.lhs;

		int top = _yyStateStack.size () - 1;
		int[] states = new int[top + 16];
		for (int i = 0; i <= top; ++i)
			states[i] = _yyStateStack.get (i).state;

		// the limit is for ambiguous grammars that can reduce forever
		for (int steps = top + 10000; steps > 0; --steps)
		{
			int cc_fromState = states[top];
			int cc_toState;
<@cc_parserAction/>
			if (cc_toState > 0)
				return true;
			if (cc_toState == 0)
				return false;

			int cc_ruleState = -cc_toState;
			if (cc_ruleState == 1)		// accept
				return cc_ch == 0;
			top -= cc_rule[cc_ruleState];
			cc_fromState = states[top];
			{
<@cc_parserGoto/>
			}
			++top;
			if (top == states.length)
			{
				int[] newStates = new int[top * 2];
				System.arraycopy (states, 0, newStates, 0, top);
				states = newStates;
			}
			states[top] = cc_toState;
		}
		return false;
	}

	/**
	 * Get the tokens that the parser can continue with.  Call this function from
	 * yyParseError (int) to find out what was expected instead of the token that
	 * caused the error.
	 * <p>
	 * Some tokens can be missing if the parser reduced a rule before it found the
	 * error, which is more likely with the defaultreduce option.
	 *
	 * @return	the token values in ascending order.  0 is the end of the input.
	 */
	protected int[] yyGetExpectedTokens ()
	{
		int[] tokens = new int[${parser.maxTerminal} + 1];
		int count = 0;
		if (_yyStateStack.size () > 0)
		{
			for (int i = 0; i <= ${parser.maxTerminal}; ++i)
			{
				char ch = cc_parser.ecs[i];
				// skip the error token, and tokens that the grammar does not use
				if (ch == 1 || ch == 2<#if parser.ignoreList> || ch == 3</#if><#if parser.captureList> || ch == 4</#if>)
					continue;
				if (yyIsExpected (ch))
					tokens[count++] = i;
			}
		}
		int[] expected = new int[count];
		System.arraycopy (tokens, 0, expected, 0, count);
		return expected;
	}

	/**
<#if positions>
	 * Get a message for a syntax error, such as "line 3, column 14: syntax error:
	 * unexpected ')', expecting NUMBER or '('".  If the input has a name, it comes
	 * first.  Call this function from yyParseError (int).  The
<#else>
	 * Get a message for a syntax error, such as "syntax error: unexpected ')',
	 * expecting NUMBER or '('".  Call this function from yyParseError (int).  The
</#if>
	 * expected tokens are left out if there are more than five.
	 *
	 * @param	terminal
	 *			the terminal that caused the error.
	 * @return	the message.
	 */
	protected String yyGetErrorMessage (int terminal)
	{
<#if positions>
		StringBuffer buffer = new StringBuffer ();
		YYPosition position = _yyLookaheadStack.isEmpty () ? _yyStart : yyPeekLookahead ().start;
		if (position.name != null)
			buffer.append (position.name).append (": ");
		buffer.append ("line ").append (position.line).append (", column ").append (position.column);
		buffer.append (": syntax error: unexpected ");
<#else>
		StringBuffer buffer = new StringBuffer ("syntax error: unexpected ");
</#if>
<#if parser.namedTokens?has_content>
		if (terminal < 0 || terminal > ${parser.maxTerminal})
			buffer.append ("token ").append (terminal);
		else
			buffer.append (yyGetTokenName (terminal));

		int[] tokens = yyGetExpectedTokens ();
		String[] names = new String[tokens.length];
		int count = 0;
		// the end of the input goes last
		int start = tokens.length > 0 && tokens[0] == 0 ? 1 : 0;
		for (int i = 0; i < tokens.length; ++i)
		{
			String name = yyGetTokenName (tokens[(start + i) % tokens.length]);
			// list a name that several tokens share once
			int j = 0;
			while (j < count && !names[j].equals (name))
				++j;
			if (j == count)
				names[count++] = name;
		}
		if (count <= 5)
		{
			for (int i = 0; i < count; ++i)
			{
				buffer.append (i == 0 ? ", expecting " : i == count - 1 ? " or " : ", ");
				buffer.append (names[i]);
			}
		}
<#else>
		if (terminal == 0)
			buffer.append ("end of input");
		else if (terminal < 0 || terminal > ${parser.maxTerminal})
			buffer.append ("token ").append (terminal);
		else
			buffer.append (getSymbolName (terminal));

		int[] tokens = yyGetExpectedTokens ();
		if (tokens.length > 0 && tokens.length <= 5)
		{
			// the end of the input goes last
			int start = tokens[0] == 0 ? 1 : 0;
			for (int i = 0; i < tokens.length; ++i)
			{
				int token = tokens[(start + i) % tokens.length];
				buffer.append (i == 0 ? ", expecting " : i == tokens.length - 1 ? " or " : ", ");
				buffer.append (token == 0 ? "end of input" : getSymbolName (token));
			}
		}
</#if>
		return buffer.toString ();
	}

<#if parser.parseError>
	/**
	 * This function reports error and return true if critical error occurred, or
	 * false if the error has been successfully recovered.  IOException is an optional
	 * choice of reporting error.
	 * <p>
	 * This version prints yyGetErrorMessage (int) to System.err.  Replace this
	 * function to report errors in another way.
	 *
	 * @param	terminal
	 *			the terminal that caused the error.
	 * @return	true if irrecoverable error occurred.  Or simply throw an IOException.
	 *			false if the parsing can be continued to check for specific
	 *			error tokens.
	 * @throws	IOException
	 *			in case of error.
	 */
	protected boolean yyParseError (int terminal) throws IOException
	{
<#if debug>
		System.err.println ("parser: fatal error");
</#if>
		// after a rule such as "stmt : error", the same token can be an error again
		if (_yyErrorToken != yyPeekLookahead ())
		{
			_yyErrorToken = yyPeekLookahead ();
			System.err.println (yyGetErrorMessage (terminal));
		}
		if (isUnhandledTerminal (terminal))
			return true;
		return false;
	}
</#if>
</#if>

	/**
	 * Gets the object value associated with the symbol at the argument's position.
	 *
	 * @param	arg
	 *			the symbol position starting from 1.
	 * @return	the object value associated with symbol.
	 */
	protected Object yyGetValue (int arg)
	{
		return _yyStateStack.get (_yyArgStart + arg).value;
	}

	/**
	 * Set the object value for the current non-terminal being reduced.
	 *
	 * @param	value
	 * 			the object value for the current non-terminal.
	 */
	protected void yySetValue (Object value)
	{
		_yyValue = value;
	}

	/**
	 * Obtain the current list of captured terminals.
	 * <p>
	 * Each Object[] contains two values.  The first is the {@link Integer} value
	 * of the terminal.  The second value is the value associated with the terminal.
	 *
	 * @param	arg
	 *			the symbol position starting from 1.
	 * @return	the captured terminals associated with the symbol
	 */
	protected Collection<Object[]> getCapturedTerminals (int arg)
	{
<#if parser.captureList>
		return _yyStateStack.get (_yyArgStart + arg).captureList;
<#else>
		return null;
</#if>
	}

<#if parser.captureList>
	/**
	 * A small utility to avoid too many Integer object creations.
	 *
	 * @param	symbol
	 *			an integer value.  Usually it is a symbol.
	 * @return	an Integer value matching the symbol value passed in.
	 */
	private Integer yyGetInteger (int symbol)
	{
		if (_yySymbolArray == null)
			_yySymbolArray = new Integer[${parser.maxTerminal} + ${parser.nonTerminalCount} + 1];
		if (symbol < 0 || symbol >= _yySymbolArray.length)
			return new Integer (symbol);
		if (_yySymbolArray[symbol] == null)
			_yySymbolArray[symbol] = new Integer (symbol);
		return _yySymbolArray[symbol];
	}
</#if>
</#if>

<#if code.default?has_content>
${code.default}
</#if>

<#if unicode>
	/**
	 * Open a file to read as UTF-8, whatever the platform's default charset is.
	 * A child class can hide this function to read other charsets.
	 *
	 * @param	file
	 *			the file name.
	 * @return	the reader for the file.
	 * @throws	IOException
	 *			if the file cannot be opened.
	 */
	protected static Reader open (String file) throws IOException
	{
		return new InputStreamReader (new FileInputStream (file), Charset.forName ("UTF-8"));
	}
<#else>
	protected static InputStream open (String file) throws IOException
	{
		return new FileInputStream (file);
	}
</#if>

<#if main?has_content && main?string == "true">
	/**
	 * This is a stub main function that either reads the file that user specified
	 * or from the standard input.
	 *
	 * @param	args
	 *			command line arguments.
	 *
	 * @throws	Exception
	 *			in case of any errors.
	 */
	public static void main (String[] args) throws Exception
	{
<#if parser?has_content>
		${ccclass} tmpParser = new ${ccclass} ();
	<#if lexer?has_content>
		if (args.length > 0)
			tmpParser.setInput (open (args[0]));
	</#if>

		if (tmpParser.yyParse () > 0)
		{
			System.err.println ("parser: fatal error!");
			System.exit (1);
		}
<#else>
		${ccclass} tmpLexer = new ${ccclass} ();
		tmpLexer.setInput (open (args[0]));

		tmpLexer.yyLex ();
</#if>
	}
</#if>

/*
 * lexer properties:
 * unicode = ${unicode?string}
<#if lexer?has_content>
 * bol = ${lexer.bol?string}
 * backup = ${lexer.backup?string}
 * cases = ${lexer.caseCount}
 * table = ${lexer.table}
<#if lexer.table == "ecs" || lexer.table == "compressed">
 * ecs = ${lexer.ecsGroupCount}
</#if>
 * states = ${lexer.dfa.size}
 * max symbol value = ${lexer.maxSymbol}
 *
 * memory usage:
 * full table = ${(lexer.eof + 1) * lexer.dfa.size}
<#if lexer.table == "ecs" || lexer.table == "compressed">
 * ecs table = ${lexer.eof + 1 + lexer.ecsGroupCount * lexer.dfa.size}
</#if>
<#if lexer.table == "compressed">
 * next = ${lexer.dfa.next?size}
 * check = ${lexer.dfa.check?size}
<#if !lexer.dfa.default?has_content>
 * compressed table = ${lexer.eof + 1 + lexer.dfa.next?size + lexer.dfa.next?size}
<#else>
 * default = ${lexer.dfa.default?size}
<#if !lexer.dfa.meta?has_content>
 * compressed table = ${lexer.eof + 1 + lexer.dfa.next?size + lexer.dfa.next?size + lexer.dfa.default?size}
<#else>
 * meta = ${lexer.dfa.meta?size}
 * compressed table = ${lexer.eof + 1 + lexer.dfa.next?size + lexer.dfa.next?size + lexer.dfa.default?size + lexer.dfa.meta?size}
</#if>
</#if>
</#if>
<#else>
</#if>
 *
<#if parser?has_content>
 * parser properties:
 * symbols = ${parser.symbols?size}
 * max terminal = ${parser.maxTerminal}
 * used terminals = ${parser.usedTerminalCount}
 * non-terminals = ${parser.nonTerminalCount}
 * rules = ${parser.rules?size - 1}
 * shift/reduce conflicts = ${parser.shiftConflict}
 * reduce/reduce conflicts = ${parser.reduceConflict}
 *
 * memory usage:
 * ecs table = ${(parser.ecs?size + (parser.usedTerminalCount + parser.nonTerminalCount) * parser.dfa.size)}
<#if parser.table == "compressed">
 * compressed table = ${parser.ecs?size + parser.dfa.totalSize}
</#if>
</#if>
 */
}
