package org.yuanheng.cookcc.parser.ast;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.io.FileInputStream;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Stack;

@org.yuanheng.cookcc.Generated
abstract class ProductionScanner
{
	////////////////////////////////////////////////////////////////////////
	//
	// Terminal Definitions
	//
	////////////////////////////////////////////////////////////////////////
	protected final static int SYMBOL = 256;
	protected final static int LPAREN = 257;
	protected final static int RPAREN = 258;
	protected final static int OR = 259;
	protected final static int QUESTION = 260;
	protected final static int STAR = 261;
	protected final static int PLUS = 262;


	////////////////////////////////////////////////////////////////////////
	//
	// Lexer States
	//
	////////////////////////////////////////////////////////////////////////
	protected final static int INITIAL = 0;

	// an internal class for lazy initiation
	@org.yuanheng.cookcc.Generated
	private final static class YYLexerTables
	{
		private final static char[] s_yyAccept = ("\000\017\015\016\017\017\002\003\005\006\004\007\001\017\020\000\000\000\010\000\000\000\000\000\011\000\000\000\014\000\000\012\000\000\000\013\024").toCharArray ();
		// transitions on a \0 in the input, since in the DFA tables \0 leads
		// from every state to the end-of-buffer state
		private final static char[] s_yyNul = ("\001\000\000\000\000\017\000\000\000\000\000\000\000\000\000\000\023\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000").toCharArray ();
		// runs of characters of the same class: the length of each run, then the class
		private final static char[] s_yyEcs = expand (("\001\000\010\001\001\002\001\003\001\001\001\002\001\004\022\001\001\002\006\001\001\005\001\006\001\007\001\010\001\011\004\001\012\012\005\001\001\013\001\001\006\014\024\015\001\001\001\016\002\001\001\015\001\001\006\014\016\015\001\017\002\015\001\020\002\015\001\001\001\021\ud783\001\u0400\022\u0400\023\u2000\001\001\024").toCharArray ());

		private static char[] expand (char[] runs)
		{
			char[] table = new char[65537];
			int end = 0;
			for (int i = 0; i < runs.length; i += 2)
			{
				int start = end;
				end += runs[i];
				for (int j = start; j < end; ++j)
				{
					table[j] = runs[i + 1];
				}
			}
			return table;
		}

		private final static char[] s_yyBase = ("\046\003\004\000\004\000\000\000\000\000\000\012\000\002\000\004\001\005\000\012\032\021\022\050\000\003\025\000\000\067\026\000\070\031\071\000\000\077\002\100").toCharArray ();
		private final static char[] s_yyNext = ("\044\044\023\044\023\037\002\003\034\022\040\024\040\035\020\030\025\026\021\027\013\001\013\013\017\013\013\032\033\032\033\036\041\036\041\042\031\042\044\001\002\003\004\005\006\007\010\011\001\012\013\013\001\013\013\014\015\001\016\023\034\037\043\017\000\000\000\000\000\000\000\000\000\000\000\000\000\000").toCharArray ();
		private final static char[] s_yyCheck = ("\005\020\046\001\046\033\002\004\031\017\033\020\033\031\005\023\020\020\005\020\013\015\013\013\021\013\013\025\026\025\026\032\036\032\036\041\024\041\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\027\035\040\042\045\047\047\047\047\047\047\047\047\047\047\047\047\047\047").toCharArray ();
		private final static char[] s_yyDefaults = ("\047\047\001\001\001\045\001\001\001\001\001\001\001\001\001\001\046\001\001\001\023\023\023\001\001\001\001\001\001\001\001\001\001\001\001\001\047\047\047\047").toCharArray ();
		private final static char[] s_yyMeta = ("\000\000\000\001\002\002\000\000\000\000\000\000\000\000\000\000\000\000\000\001\001").toCharArray ();
	}

	// an internal class for lazy initiation
	@org.yuanheng.cookcc.Generated
	private final static class YYParserTables
	{
		private final static char[] s_yyRule = ("\000\001\000\001\001\001\001\002\002\003\003\003\003\001\002\002\002\002\002\002").toCharArray ();
		private final static char[] s_yyEcs = ("\000\001\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\003\004\005\006\007\010\011").toCharArray ();
		private final static char[] s_yyBase = ("\017\025\002\005\000\001\030\000\000\000\000\035\003\000\035\000\000\000\000\000\000\000\004\013\014\024\015\047\050\051\025\052\053\054\055\030\031\056\000\000\060\062\055\057").toCharArray ();
		private final static char[] s_yyNext = ("\ufffd\ufffc\000\000\ufff7\uffff\015\020\025\ufff7\ufff7\ufff6\ufff3\ufffb\ufff3\ufffe\ufff6\ufff6\001\002\ufffa\ufff8\ufffa\ufff8\ufff5\ufff4\ufff5\ufff4\010\011\012\021\022\023\024\015\021\022\023\uffee\ufff0\ufff2\ufff9\uffed\uffef\ufff1\000\000\000\016\013\017\014\000\000\000\016\000\017\000\000\026\000\000\027\000\000\016\016\017\017").toCharArray ();
		private final static char[] s_yyCheck = ("\004\005\002\014\026\003\004\005\014\026\026\027\030\032\030\000\027\027\000\000\031\036\031\036\043\044\043\044\001\001\001\006\006\006\013\013\016\016\016\033\034\035\037\040\041\042\045\045\045\052\050\053\051\054\054\054\052\054\053\054\054\050\054\054\050\054\054\052\052\053\053").toCharArray ();
		private final static char[] s_yyDefaults = ("\045\030\000\045\000\045\031\032\033\034\035\002\005\002\036\037\002\040\041\042\043\044\000\000\045\045\045\045\045\045\045\045\045\045\045\045\045\045").toCharArray ();
		private final static char[] s_yyMeta = ("\000\001\001\000\000\000\000\002\002\002").toCharArray ();
		private final static char[] s_yyGotoDefault = ("\000\003\004\005\006\007").toCharArray ();
		private final static char[] s_yyLhs = ("\000\012\013\013\013\014\014\014\014\015\015\016\016\017\017\017\017\017\017\017").toCharArray ();
	}

	@org.yuanheng.cookcc.Generated
	private final static class YYParserSymbols
	{
		private final static String[] s_yySymbols =
		{
			"SYMBOL","LPAREN","RPAREN","OR","QUESTION","STAR","PLUS","@start","start","rule","orRule","parenRule","symbol"
		};
	}

	@org.yuanheng.cookcc.Generated
	protected final static class YYParserState	// a token that the error recovery works on
	{
		public int token;	// the token type
		public Object value;	// the value associated with the token
		boolean reserved;	// a token of the input with a value that the parser uses itself

		YYParserState (int token, Object value)
		{
			this.token = token;
			this.value = value;
		}
	}

	// The stack of the parser.  Each entry has a state, a symbol, which is a token
	// or the negative number of a rule, and a value.
	private int[] m_yyStates = new int[128];
	private int[] m_yySymbols = new int[128];
	private Object[] m_yyValues = new Object[128];
	// the last entry of the stack, or -1
	private int m_yyTop = -1;

	// the token that the parser has read, but not shifted, if m_yyHasToken is true
	private boolean m_yyHasToken;
	private int m_yyToken;
	private char m_yyTokenGroup;	// the column of the token in the parser table
	private Object m_yyTokenValue;
	// The lookahead stack of the error recovery.  A token that is an error moves
	// here, and the error token goes on top of it.
	private final ArrayList<YYParserState> m_yyLookaheads = new ArrayList<YYParserState> ();

	// flag that indicates error
	private boolean _yyInError;
	// the token that the last error token was shifted for, the smallest top of the
	// stack when that was done, and the states it was done in since then
	private YYParserState m_yyFailedToken;
	private int m_yyFailedTop;
	private final ArrayList<Integer> m_yyFailedStates = new ArrayList<Integer> ();
	// the last token that yyParseError () printed a message for
	private YYParserState m_yyErrorToken;
	// internal track of the argument start
	private int _yyArgStart;
	// for passing value from lexer to parser
	private Object _yyValue;

	private Reader _yyIs = new InputStreamReader (System.in, Charset.forName ("UTF-8"));
	private char[] _yyBuffer;
	// _yyBuffer has two elements more than _yyBufferSize.  The element at
	// _yyBufferEnd is always 0, the end-of-buffer sentinel, so the DFA
	// loop in yyLex () never has to compare against the buffer end.  The
	// element after it lets the DFA read one more character from the
	// end-of-buffer state, which has no transitions.
	private int _yyBufferSize = 4096;
	private int _yyMatchStart;
	private int _yyBufferEnd;

	private int _yyBaseState;

	private int _yyTextStart;
	private int _yyLength;

	// while more input is read for a token: the number of inputs below the one
	// with the text matched so far, -1 if yyWrap () dropped the text, or -2 if
	// no token is being matched
	private int m_yyMatchInput = -2;
	// the length of that text
	private int m_yyMatchLength;
	// whether yyWrap () took that text from the start of the buffer, so that the
	// token is matched from there again, in the state that yyWrap () set
	private boolean m_yyMatchAgain;
	private Stack<Integer> _yyLexerStack;
	private Stack<Object[]> _yyInputStack;


	/**
	 * Set the current input.
	 *
	 * @param	reader
	 *			the new input.
	 */
	public void setInput (Reader reader)
	{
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


		if (_yyInputStack == null)
			_yyInputStack = new Stack<Object[]> ();
		_yyInputStack.push (states);

		_yyIs = is;
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
		if (_yyBuffer != null)
		{
			_yyBuffer[0] = 0;
		}
	}

	/**
	 * Switch the current input to the old input on stack.  The current input
	 * and its buffered characters are all switch to the old ones.
	 */
	public void yyPopInput ()
	{
		Object[] states = _yyInputStack.pop ();
		if (m_yyMatchInput > _yyInputStack.size ())
		{
			// the text matched so far comes before that of the old input
			m_yyMatchInput = _yyInputStack.size ();
		}
		_yyIs = (Reader)states[0];
		char[] leftOver = (char[])states[1];

		if (_yyBuffer == null)
		{
			// the input was pushed before the first yyLex ()
			_yyBuffer = new char[_yyBufferSize + 2];
		}
		int curLen = _yyBufferEnd - _yyMatchStart;

		// keep two elements for the end-of-buffer sentinels
		if ((leftOver.length + curLen) > _yyBuffer.length - 2)
		{
			char[] newBuffer = new char[leftOver.length + curLen + 2];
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
		_yyBuffer[_yyBufferEnd] = 0;
	}

	/**
	 * Obtain the number of input objects on the stack.
	 *
	 * @return	the number of input objects on the stack.
	 */
	public int yyInputStackSize ()
	{
		return _yyInputStack == null ? 0 : _yyInputStack.size ();
	}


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
		_yyMatchStart = _yyTextStart + n;
		_yyLength = n;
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

		_yyLexerStack.push (Integer.valueOf (_yyBaseState));
		begin (newState);
	}

	/**
	 * Restore the previous lexer state.
	 */
	protected void yyPopLexerState ()
	{
		begin (_yyLexerStack.pop ());
	}


	// read more data from the input
	protected boolean yyRefreshBuffer () throws IOException
	{
		if (_yyBuffer == null)
		{
			_yyBuffer = new char[_yyBufferSize + 2];
		}
		// the number of characters not yet consumed
		int pending = _yyBufferEnd - _yyMatchStart;
		if (_yyMatchStart > 0)
		{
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
		else if (_yyBufferEnd == _yyBuffer.length - 2)
		{
			// the buffer is full; the last two elements are for the sentinels
			int size = _yyBuffer.length - 2;
			char[] newBuffer = new char[size + Math.max (1, size / 2) + 2];

			System.arraycopy (_yyBuffer, 0, newBuffer, 0, _yyBufferEnd);
			_yyBuffer = newBuffer;
		}

		// the end may have moved; put the end-of-buffer sentinel back first
		// in case nothing is read
		_yyBuffer[_yyBufferEnd] = 0;
		int readSize = _yyIs.read (_yyBuffer, _yyBufferEnd, _yyBuffer.length - 2 - _yyBufferEnd);
		if (readSize > 0)
		{
			_yyBufferEnd += readSize;
			_yyBuffer[_yyBufferEnd] = 0;
		}
		else if (readSize < 0)
		{
			// at the end of the input, yyWrap () can switch to another one
			boolean end = yyCallWrap ();
			// yyWrap () may have restored characters into the buffer, such as
			// the ones yyPopInput () brings back after an include.  Use them
			// first: the restored input can be at EOF too, and reading it now
			// would call yyWrap () before they are matched.
			int old = pending;
			if (m_yyMatchInput != -2)
			{
				// the text matched so far may be gone, or back again
				old = m_yyMatchInput == yyInputStackSize () ? m_yyMatchLength : 0;
			}
			return (_yyBufferEnd - _yyMatchStart) > old || (!end && yyRefreshBuffer ());
		}
		return readSize >= 0;
	}

	// Reads more input for the token that is being matched, and sets
	// m_yyMatchAgain.
	private boolean yyReadMore () throws IOException
	{
		m_yyMatchInput = yyInputStackSize ();
		m_yyMatchLength = _yyBufferEnd - _yyMatchStart;
		try
		{
			return yyRefreshBuffer ();
		}
		finally
		{
			m_yyMatchAgain = m_yyMatchInput != yyInputStackSize ();
			m_yyMatchInput = -2;
		}
	}

	// Calls yyWrap ().  A setBOL () call in it is for the first token after the
	// switch, which may come after the token that is being matched and others.
	private boolean yyCallWrap () throws IOException
	{
		return yyWrap ();
	}

	/**
	 * Reset the internal buffer.
	 */
	public void yyResetBuffer ()
	{
		if (m_yyMatchInput == yyInputStackSize ())
		{
			m_yyMatchInput = -1;
		}
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
		if (_yyBuffer != null)
		{
			_yyBuffer[0] = 0;
		}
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
		_yyBufferSize = bufferSize;
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
		if (_yyBuffer != null && (bufferSize + 2) != _yyBuffer.length)
		{
			_yyBuffer = new char[bufferSize + 2];
		}
		if (_yyBuffer != null)
		{
			_yyBuffer[0] = 0;
		}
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
		// reset parser state
		m_yyTop = -1;
		m_yyHasToken = false;
		m_yyTokenValue = null;
		// let go of the values
		for (int i = 0; i < m_yyValues.length; ++i)
		{
			m_yyValues[i] = null;
		}
		m_yyLookaheads.clear ();
		_yyArgStart = 0;
		_yyValue = null;
		_yyInError = false;
		m_yyFailedToken = null;

		// reset lexer state
		if (m_yyMatchInput >= 0)
		{
			m_yyMatchInput = -1;
		}
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
		if (_yyBuffer != null)
		{
			_yyBuffer[0] = 0;
		}
		_yyBaseState = 0;
		_yyTextStart = 0;
		_yyLength = 0;

		if (_yyLexerStack != null)
			_yyLexerStack.clear ();
		if (_yyInputStack != null)
			_yyInputStack.clear ();

	}

	// the final DFA state of yyLexSlow ()
	private int m_yySlowState;

	/**
	 * Matches a token that reaches the end of the input or contains a \0,
	 * the cases that the DFA loop in yyLex () leaves out.  It matches the
	 * token from its start again, checking for the end of the buffer on
	 * each character.
	 *
	 * @param	startState
	 *			the start state of the token.
	 * @param	baseState
	 *			the lexer state of the token.
	 * @param	atEof
	 *			whether the input is already at its end.
	 * @return	the length of the match.  The final state is in m_yySlowState.
	 * @throws	IOException
	 *			in case of I/O error.
	 */
	private int yyLexSlow (int startState, int baseState, boolean atEof) throws IOException
	{
		char[] yyEcs = YYLexerTables.s_yyEcs;
		char[] yyNext = YYLexerTables.s_yyNext;
		char[] yyCheck = YYLexerTables.s_yyCheck;
		char[] yyBase = YYLexerTables.s_yyBase;
		char[] yyDefault = YYLexerTables.s_yyDefaults;
		char[] yyMeta = YYLexerTables.s_yyMeta;
		int yySymbol;
		char[] yyAccept = YYLexerTables.s_yyAccept;
		char[] yyNul = YYLexerTables.s_yyNul;

		int yyMatchedState = startState;
		int yyToState;
		int matchedLength = 0;
		int lookahead = _yyMatchStart;
		int yyBackupMatchedState = startState;
		int yyBackupMatchedLength = 0;

		while (true)
		{
			if (lookahead == _yyBufferEnd)
			{
				int lookPos = lookahead - _yyMatchStart;
				boolean refresh = false;
				if (!atEof)
				{
					refresh = yyReadMore ();
					if (m_yyMatchAgain)
					{
						lookPos = 0;
						baseState = _yyBaseState;
					}
					if (lookPos == 0)
					{
						// match from the start
						matchedLength = 0;
						yyBackupMatchedLength = 0;
						yyMatchedState = baseState;
						yyBackupMatchedState = yyMatchedState;
					}
				}
				if (refresh)
				{
					lookahead = _yyMatchStart + lookPos;
					continue;
				}
				atEof = true;
				lookahead = _yyMatchStart + lookPos;

				// <<EOF>>
				yySymbol = yyEcs[65536];
				yyToState = yyMatchedState;
				while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
				{
					yyToState = yyDefault[yyToState];
					if (yyToState >= 37)
						yySymbol = yyMeta[yySymbol];
				}
				yyToState = yyNext[yySymbol + yyBase[yyToState]];
				if (yyToState != 0)
				{
					yyMatchedState = yyToState;
				}
				else
				{
					yyMatchedState = yyBackupMatchedState;
					matchedLength = yyBackupMatchedLength;
				}
				break;
			}

			int ch = _yyBuffer[lookahead];
			if (ch == 0)
			{
				// a \0 in the input
				yyToState = yyNul[yyMatchedState];
			}
			else
			{
				yySymbol = yyEcs[ch];
				yyToState = yyMatchedState;
				while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
				{
					yyToState = yyDefault[yyToState];
					if (yyToState >= 37)
						yySymbol = yyMeta[yySymbol];
				}
				yyToState = yyNext[yySymbol + yyBase[yyToState]];
			}
			if (yyToState == 0)
			{
				yyMatchedState = yyBackupMatchedState;
				matchedLength = yyBackupMatchedLength;
				break;
			}

			yyMatchedState = yyToState;
			++lookahead;
			++matchedLength;
			if (yyAccept[yyMatchedState] > 0)
			{
				yyBackupMatchedState = yyMatchedState;
				yyBackupMatchedLength = matchedLength;
			}
		}
		m_yySlowState = yyMatchedState;
		return matchedLength;
	}

	/**
	 * Call this function to start the scanning of the input.
	 *
	 * @return	a token or status value.
	 * @throws	IOException
	 *			in case of I/O error.
	 */
	protected int yyLex () throws IOException
	{

		char[] yyEcs = YYLexerTables.s_yyEcs;
		char[] yyNext = YYLexerTables.s_yyNext;
		char[] yyCheck = YYLexerTables.s_yyCheck;
		char[] yyBase = YYLexerTables.s_yyBase;
		char[] yyDefault = YYLexerTables.s_yyDefaults;
		char[] yyMeta = YYLexerTables.s_yyMeta;
		char[] yyAccept = YYLexerTables.s_yyAccept;

		if (_yyBuffer == null)
		{
			// the two end-of-buffer sentinels are already in place
			_yyBuffer = new char[_yyBufferSize + 2];
		}
		int yySymbol;

		yyToken:
		while (true)
		{
			// read _yyBuffer on each token since an action may replace it,
			// such as yyPopInput () when the restored characters do not fit
			char[] yyBuffer = _yyBuffer;


			// initiate variables necessary for lookup
			int yyStartState = _yyBaseState;
			int yyMatchedState = yyStartState;
			int yyToState;

			int yyMatchedLength = 0;
			int yyLookahead = _yyMatchStart;

			int yyBackupMatchedState = yyMatchedState;
			int yyBackupMatchedLength = 0;

			// The DFA lookup.  There is no end-of-buffer check here: the
			// \0 sentinel after the last character leads to the
			// end-of-buffer state, which accepts case 20.
			while (true)
			{
				yySymbol = yyEcs[yyBuffer[yyLookahead]];
				yyToState = yyMatchedState;
				while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
				{
					yyToState = yyDefault[yyToState];
					if (yyToState >= 37)
						yySymbol = yyMeta[yySymbol];
				}
				yyToState = yyNext[yySymbol + yyBase[yyToState]];

				if (yyToState == 0)
				{
					yyMatchedState = yyBackupMatchedState;
					yyMatchedLength = yyBackupMatchedLength;
					break;
				}

				yyMatchedState = yyToState;
				++yyLookahead;
				++yyMatchedLength;

				if (yyAccept[yyMatchedState] > 0)
				{
					yyBackupMatchedState = yyToState;
					yyBackupMatchedLength = yyMatchedLength;
				}
			}

			yyMatch:
			while (true)
			{
				_yyTextStart = _yyMatchStart;
				_yyMatchStart += yyMatchedLength;
				_yyLength = yyMatchedLength;


				// "continue" in an action leaves this loop, not yyMatch
				do
				switch (yyAccept[yyMatchedState])
				{
					case 20:	// end of buffer, or a \0 in the input
					{
						// The match ends with the \0 that led to this state, so
						// take the match back.
						_yyMatchStart = _yyTextStart;

						// The usual case: the end-of-buffer sentinel.  Read more
						// input and match the token again from its start.
						boolean yyAtEnd = (_yyTextStart + yyMatchedLength - 1 == _yyBufferEnd);
						int yyTokenState = _yyBaseState;
						boolean yyRefresh = yyAtEnd && yyReadMore ();
						if (yyRefresh)
						{
							// A token without characters yet, or whose characters
							// yyWrap () took out of the buffer, starts in the state
							// that yyWrap () set.  Any other one keeps its state.
							if (yyMatchedLength == 1 || m_yyMatchAgain || _yyBaseState == yyTokenState)
							{
								continue yyToken;
							}
							yyAtEnd = false;
						}
						else if (yyAtEnd && (yyMatchedLength == 1 || m_yyMatchAgain))
						{
							// so does <<EOF>>
							yyTokenState = _yyBaseState;
							yyStartState = yyTokenState;
						}

						// The rare cases, the end of the input, a \0 in the
						// input and a token that keeps its state, are matched
						// outside of this method.
						yyMatchedLength = yyLexSlow (yyStartState, yyTokenState, yyAtEnd);
						yyMatchedState = m_yySlowState;
						continue yyMatch;
					}
					case 1:	// '|'
					{
						m_this.scanOperator (); return OR;
					}
					case 21: break;
					case 2:	// '('
					{
						m_this.scanOperator (); return LPAREN;
					}
					case 22: break;
					case 3:	// ')'
					{
						m_this.scanOperator (); return RPAREN;
					}
					case 23: break;
					case 4:	// '?'
					{
						m_this.scanOperator (); return QUESTION;
					}
					case 24: break;
					case 5:	// '*'
					{
						m_this.scanOperator (); return STAR;
					}
					case 25: break;
					case 6:	// '+'
					{
						m_this.scanOperator (); return PLUS;
					}
					case 26: break;
					case 7:	// [a-zA-Z_][a-zA-Z_0-9]*
					{
						_yyValue = m_this.scanSymbol (); return SYMBOL;
					}
					case 27: break;
					case 8:	// ['][^'\\\r\n][']
					{
						_yyValue = m_this.scanTerminal (); return SYMBOL;
					}
					case 28: break;
					case 9:	// [']\\.[']
					{
						_yyValue = m_this.scanTerminal (); return SYMBOL;
					}
					case 29: break;
					case 10:	// [']\\x([0-9a-fA-F]{1,2})[']
					{
						_yyValue = m_this.scanTerminal (); return SYMBOL;
					}
					case 30: break;
					case 11:	// [']\\u([0-9a-fA-F]{4})[']
					{
						_yyValue = m_this.scanTerminal (); return SYMBOL;
					}
					case 31: break;
					case 12:	// [']\\([0-9]{1,3})[']
					{
						_yyValue = m_this.scanTerminal (); return SYMBOL;
					}
					case 32: break;
					case 13:	// [ \t\f]+
					{
						m_this.ignoreWhiteSpace ();
					}
					case 33: break;
					case 14:	// \n|\r\n
					{
						m_this.scanNewLine ();
					}
					case 34: break;
					case 15:	// .|[\ud800-\udfff]
					{
						m_this.scanError ();
					}
					case 35: break;
					case 16:	// <<EOF>>
					{
						return m_this.scanEof ();
					}
					case 36: break;
					case 17:	// .|\n
					{
						echo ();			// default character action
					}
					case 37: break;
					case 18:	// [\ud800-\udfff]
					{
						echo ();			// default character action
					}
					case 38: break;
					case 19:	// <<EOF>>
					{
						return 0;			// default EOF action
					}
					case 39: break;
					default:
						throw new IOException ("Internal error in ProductionScanner lexer.");
				}
				while (false);
				break;
			}

		}
	}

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
		if (symbol < 0 || symbol >= (256 + YYParserSymbols.s_yySymbols.length))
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
					return YYParserSymbols.s_yySymbols[symbol - 256];
				if (symbol < 32 || symbol >= 127)
					return "'\\x" + Integer.toHexString (symbol) + "'";
				return "'" + ((char)symbol) + "'";
		}
	}

	/**
	 * Get the debugging string that represent the current parsing stack.
	 *
	 * @return	a string representation of the parsing stack.
	 */
	protected String yyGetStateString ()
	{
		StringBuffer buffer = new StringBuffer ();
		for (int i = 0; i <= m_yyTop; ++i)
		{
			if (i > 0)
			{
				buffer.append (" ");
			}
			if (m_yySymbols[i] < 0)
			{
				buffer.append (m_yySymbols[i]);
			}
			else
			{
				buffer.append (getSymbolName (m_yySymbols[i]));
			}
		}
		return buffer.toString ();
	}


	/**
	 * Call this function to start parsing.
	 *
	 * @return	0 if everything is okay, or 1 if an error occurred.
	 * @throws	IOException
	 *			in case of error
	 */
	@SuppressWarnings ("unchecked") 
	public int yyParse () throws IOException
	{
		char[] yyEcs = YYParserTables.s_yyEcs;
		char[] yyNext = YYParserTables.s_yyNext;
		char[] yyCheck = YYParserTables.s_yyCheck;
		char[] yyBase = YYParserTables.s_yyBase;
		char[] yyDefault = YYParserTables.s_yyDefaults;
		char[] yyMeta = YYParserTables.s_yyMeta;
		char[] yyGotoDefault = YYParserTables.s_yyGotoDefault;
		char[] yyRule = YYParserTables.s_yyRule;
		char[] yyLhs = YYParserTables.s_yyLhs;

		int[] yyStates = m_yyStates;
		int[] yySymbols = m_yySymbols;
		Object[] yyValues = m_yyValues;
		int yyTop = m_yyTop;

		if (yyTop < 0)
		{
			// the start state, which has no value
			yyTop = 0;
			yyStates[0] = 0;
			yySymbols[0] = 0;
			yyValues[0] = null;
			m_yyTop = 0;
		}

		int yyToState;

		for (;;)
		{
			int yyFromState;
			char yyCh;

			//
			// check if there is a token that is not shifted yet
			// if not, then call yyLex ()
			//
			if (m_yyHasToken)
			{
				yyCh = m_yyTokenGroup;
			}
			else if (!m_yyLookaheads.isEmpty ())
			{
				yyCh = yyGetGroup (m_yyLookaheads.get (m_yyLookaheads.size () - 1));
			}
			else
			{
				_yyValue = null;
				int yyVal = yyLex ();
				// a token value that the grammar does not know is unhandled (2)
				yyCh = (yyVal >= 0 && yyVal <= 262) ? yyEcs[yyVal] : 2;
				// so is one that the parser uses itself, such as 1 for error
				if (yyVal > 0 && yyVal <= 4)
				{
					yyCh = 2;
				}
				m_yyToken = yyVal;
				m_yyTokenGroup = yyCh;
				m_yyTokenValue = _yyValue;
				m_yyHasToken = true;
			}

			yyFromState = yyStates[yyTop];
			int yySymbol = yyCh;
			yyToState = yyFromState;
			while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
			{
				yyToState = yyDefault[yyToState];
				if (yyToState >= 24)
					yySymbol = yyMeta[yySymbol];
			}
			yyToState = (short)yyNext[yySymbol + yyBase[yyToState]];


			//
			// check the value of toState and determine what to do
			// with it
			//
			if (yyToState > 0)
			{
				if (!m_yyHasToken && yyTakeLookahead (yyFromState))
				{
					return 1;
				}
				// shift
				++yyTop;
				if (yyTop == yyStates.length)
				{
					yyGrowStack ();
					yyStates = m_yyStates;
					yySymbols = m_yySymbols;
					yyValues = m_yyValues;
				}
				yyStates[yyTop] = yyToState;
				yySymbols[yyTop] = m_yyToken;
				yyValues[yyTop] = m_yyTokenValue;
				m_yyTop = yyTop;
				m_yyHasToken = false;
				m_yyTokenValue = null;
				continue;
			}
			else if (yyToState == 0)
			{
				// error
				if (yyRecover ())
				{
					return 1;	// can't do much we exit the parser
				}
				yyTop = m_yyTop;
				continue;
			}
			// If the lookahead is the error token, the recovery is not over yet.
			if (yyCh != 1)
			{
				_yyInError = false;
			}
			// now the reduce action
			int yyRuleState = -yyToState;

			_yyArgStart = yyTop - yyRule[yyRuleState];
			//
			// find the state that said need this non-terminal
			//
			yyFromState = yyStates[_yyArgStart];

			//
			// find the state to goto after shifting the non-terminal
			// onto the stack.
			//
			if (yyRuleState == 1)
				yyToState = 0;			// reset the parser
			else
			{
				// the row of the symbol on the left side
				int yyLeft = yyLhs[yyRuleState] + 28;
				int yyPos = yyBase[yyLeft] + yyFromState;
				yyToState = yyCheck[yyPos] == yyLeft ? yyNext[yyPos] : yyGotoDefault[yyLeft - 38];
			}

			_yyValue = null;

			switch (yyRuleState)
			{
				case 1:					// accept
					return 0;
				case 2:	// start : 

				{
					m_this.parseStart ();
				}
				case 21: break;
				case 3:	// start : rule

				{
					m_this.parseStart ((java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (1));
				}
				case 22: break;
				case 4:	// start : orRule

				{
					m_this.parseStart ((org.yuanheng.cookcc.parser.ast.OrSymbol)yyGetValue (1));
				}
				case 23: break;
				case 5:	// rule : symbol

				{
					_yyValue = m_this.parseRule ((org.yuanheng.cookcc.parser.ast.Symbol)yyGetValue (1));
				}
				case 24: break;
				case 6:	// rule : parenRule

				{
					_yyValue = m_this.parseRule ((java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (1));
				}
				case 25: break;
				case 7:	// rule : rule symbol

				{
					_yyValue = m_this.parseRule ((java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (1), (org.yuanheng.cookcc.parser.ast.Symbol)yyGetValue (2));
				}
				case 26: break;
				case 8:	// rule : rule parenRule

				{
					_yyValue = m_this.parseRule ((java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (1), (java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (2));
				}
				case 27: break;
				case 9:	// orRule : rule OR rule

				{
					_yyValue = m_this.parseOr ((java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (1), (java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (3));
				}
				case 28: break;
				case 10:	// orRule : orRule OR rule

				{
					_yyValue = m_this.parseOr ((org.yuanheng.cookcc.parser.ast.OrSymbol)yyGetValue (1), (java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (3));
				}
				case 29: break;
				case 11:	// parenRule : LPAREN rule RPAREN

				{
					_yyValue = m_this.parseParenRule ((java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (2));
				}
				case 30: break;
				case 12:	// parenRule : LPAREN orRule RPAREN

				{
					_yyValue = m_this.parseParenRule ((org.yuanheng.cookcc.parser.ast.Symbol)yyGetValue (2));
				}
				case 31: break;
				case 13:	// symbol : SYMBOL

				{
					_yyValue = m_this.parseSymbol ((org.yuanheng.cookcc.parser.ast.Symbol)yyGetValue (1));
				}
				case 32: break;
				case 14:	// symbol : SYMBOL PLUS

				{
					_yyValue = m_this.parsePlus ((org.yuanheng.cookcc.parser.ast.Symbol)yyGetValue (1));
				}
				case 33: break;
				case 15:	// symbol : parenRule PLUS

				{
					_yyValue = m_this.parsePlus ((java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (1));
				}
				case 34: break;
				case 16:	// symbol : SYMBOL STAR

				{
					_yyValue = m_this.parseStar ((org.yuanheng.cookcc.parser.ast.Symbol)yyGetValue (1));
				}
				case 35: break;
				case 17:	// symbol : parenRule STAR

				{
					_yyValue = m_this.parseStar ((java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (1));
				}
				case 36: break;
				case 18:	// symbol : SYMBOL QUESTION

				{
					_yyValue = m_this.parseQuestion ((org.yuanheng.cookcc.parser.ast.Symbol)yyGetValue (1));
				}
				case 37: break;
				case 19:	// symbol : parenRule QUESTION

				{
					_yyValue = m_this.parseQuestion ((java.util.ArrayList<org.yuanheng.cookcc.parser.ast.Symbol>)yyGetValue (1));
				}
				case 38: break;
				default:
					throw new IOException ("Internal error in ProductionScanner parser.");
			}

			// replace the symbols of the rule with the one on its left side
			yyTop = _yyArgStart + 1;
			if (yyTop == yyStates.length)
			{
				yyGrowStack ();
				yyStates = m_yyStates;
				yySymbols = m_yySymbols;
				yyValues = m_yyValues;
			}
			// let go of the values that are not on the stack any more
			for (; m_yyTop > yyTop; --m_yyTop)
			{
				yyValues[m_yyTop] = null;
			}
			yyStates[yyTop] = yyToState;
			yySymbols[yyTop] = -yyRuleState;
			yyValues[yyTop] = _yyValue;
			m_yyTop = yyTop;
			_yyValue = null;
		}
	}

	// Makes the stack of the parser larger.
	private void yyGrowStack ()
	{
		int size = m_yyStates.length;
		int[] states = new int[size * 2];
		int[] symbols = new int[size * 2];
		Object[] values = new Object[size * 2];
		System.arraycopy (m_yyStates, 0, states, 0, size);
		System.arraycopy (m_yySymbols, 0, symbols, 0, size);
		System.arraycopy (m_yyValues, 0, values, 0, size);
		m_yyStates = states;
		m_yySymbols = symbols;
		m_yyValues = values;
	}

	// Gets the entry of the stack for a symbol of the rule, starting from 1.
	private int yyGetIndex (int arg)
	{
		int index = _yyArgStart + arg;
		if (index > m_yyTop)
		{
			throw new IndexOutOfBoundsException ("symbol " + arg + " of a rule with " + (m_yyTop - _yyArgStart));
		}
		return index;
	}

	// Gets the column of a token in the parser table.  An action can change the
	// token, so it is not stored.
	private static char yyGetGroup (YYParserState lookahead)
	{
		int token = lookahead.token;
		return token >= 0 && token <= 262 && !lookahead.reserved ? YYParserTables.s_yyEcs[token] : 2;
	}

	// Handles a syntax error, or goes on with the recovery from the last one.
	// Returns true if the parser has to stop.
	private boolean yyRecover () throws IOException
	{
		YYParserState lookahead = yyPeekLookahead ();
		if (!_yyInError)
		{
			if (yyParseError (lookahead.token))
			{
				return true;
			}
			YYParserState error = new YYParserState (1, _yyValue);
			m_yyLookaheads.add (error);
			_yyInError = true;
			return false;
		}

		char group = yyGetGroup (lookahead);
		// first check if the error is at the lookahead
		if (group == 1)
		{
			// so we need to reduce the stack until a state with reduceable
			// action is found
			if (m_yyTop == 0)
			{
				return true;
			}
			m_yyValues[m_yyTop] = null;
			--m_yyTop;
			return false;
		}

		// this means that we need to dump the lookahead.
		if (group == 0)		// can't do much with EOF;
		{
			return true;
		}
		// not with yyPopLookahead (), which is for actions and can be overridden
		m_yyLookaheads.remove (m_yyLookaheads.size () - 1);
		return false;
	}

	// Takes the token to be shifted from the lookahead stack.  Returns true if the
	// parser has to stop.
	private boolean yyTakeLookahead (int state)
	{
		int last = m_yyLookaheads.size () - 1;
		YYParserState lookahead = m_yyLookaheads.get (last);
		if (last > 0 && yyGetGroup (lookahead) == 1)
		{
			YYParserState failed = m_yyLookaheads.get (last - 1);
			if (failed != m_yyFailedToken || m_yyTop < m_yyFailedTop)
			{
				m_yyFailedToken = failed;
				m_yyFailedTop = m_yyTop;
				m_yyFailedStates.clear ();
				m_yyFailedStates.add (state);
			}
			else if (!m_yyFailedStates.contains (state))
			{
				// another rule can go on with this token
				m_yyFailedStates.add (state);
			}
			else
			{
				// The last recovery did not get past this token.  Skip
				// it, or the parser would repeat the same steps forever.
				if (failed.token == 0)
				{
					return true;
				}
				m_yyLookaheads.remove (--last);
			}
		}
		m_yyLookaheads.remove (last);
		m_yyToken = lookahead.token;
		m_yyTokenValue = lookahead.value;
		return false;
	}

	/**
	 * This function is used by the error handling grammars to check the immediate
	 * lookahead token on the stack.
	 *
	 * @return	the top of lookahead stack.
	 */
	protected YYParserState yyPeekLookahead ()
	{
		if (m_yyHasToken)
		{
			YYParserState lookahead = new YYParserState (m_yyToken, m_yyTokenValue);
			lookahead.reserved = m_yyToken > 0 && m_yyToken <= 4;
			m_yyTokenValue = null;
			m_yyLookaheads.add (lookahead);
			m_yyHasToken = false;
		}
		return m_yyLookaheads.get (m_yyLookaheads.size () - 1);
	}

	/**
	 * This function is used by the error handling grammars to pop an unwanted
	 * token from the lookahead stack.  The end of the input stays, since the lexer
	 * would only return it again and the error recovery would never end.
	 */
	protected void yyPopLookahead ()
	{
		if (m_yyHasToken)
		{
			if (m_yyToken == 0)
			{
				return;
			}
			m_yyHasToken = false;
			m_yyTokenValue = null;
		}
		else if (m_yyLookaheads.get (m_yyLookaheads.size () - 1).token != 0)
		{
			m_yyLookaheads.remove (m_yyLookaheads.size () - 1);
		}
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
		// The parser uses 1 to 4 itself.  1 is the error token, which a lexer can
		// return to start the error recovery.
		return terminal < 0 || terminal > 262 || (terminal > 1 && terminal <= 4) || YYParserTables.s_yyEcs[terminal] == 2;
	}

	/**
	 * Check if the parser can continue with a token, by going through the
	 * reductions on a copy of the parser states until it shifts the token.
	 *
	 * @param	yyCh
	 *			the column of the token in the parser table.
	 * @return	true if the parser can shift the token, or accepts the input.
	 */
	private boolean yyIsExpected (char yyCh)
	{
		char[] yyNext = YYParserTables.s_yyNext;
		char[] yyCheck = YYParserTables.s_yyCheck;
		char[] yyBase = YYParserTables.s_yyBase;
		char[] yyDefault = YYParserTables.s_yyDefaults;
		char[] yyMeta = YYParserTables.s_yyMeta;
		char[] yyGotoDefault = YYParserTables.s_yyGotoDefault;
		char[] yyRule = YYParserTables.s_yyRule;
		char[] yyLhs = YYParserTables.s_yyLhs;

		int top = m_yyTop;
		int[] states = new int[top + 16];
		System.arraycopy (m_yyStates, 0, states, 0, top + 1);

		// the limit is for ambiguous grammars that can reduce forever
		for (int steps = top + 10000; steps > 0; --steps)
		{
			int yyFromState = states[top];
			int yyToState;
			int yySymbol = yyCh;
			yyToState = yyFromState;
			while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
			{
				yyToState = yyDefault[yyToState];
				if (yyToState >= 24)
					yySymbol = yyMeta[yySymbol];
			}
			yyToState = (short)yyNext[yySymbol + yyBase[yyToState]];
			if (yyToState > 0)
				return true;
			if (yyToState == 0)
				return false;

			int yyRuleState = -yyToState;
			if (yyRuleState == 1)		// accept
				return yyCh == 0;
			top -= yyRule[yyRuleState];
			yyFromState = states[top];
			{
				// the row of the symbol on the left side
				int yyLeft = yyLhs[yyRuleState] + 28;
				int yyPos = yyBase[yyLeft] + yyFromState;
				yyToState = yyCheck[yyPos] == yyLeft ? yyNext[yyPos] : yyGotoDefault[yyLeft - 38];
			}
			++top;
			if (top == states.length)
			{
				int[] newStates = new int[top * 2];
				System.arraycopy (states, 0, newStates, 0, top);
				states = newStates;
			}
			states[top] = yyToState;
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
		int[] tokens = new int[262 + 1];
		int count = 0;
		if (m_yyTop >= 0)
		{
			for (int i = 0; i <= 262; ++i)
			{
				char ch = YYParserTables.s_yyEcs[i];
				// skip the error token, and tokens that the grammar does not use
				if (ch == 1 || ch == 2)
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
	 * Get a message for a syntax error, such as "syntax error: unexpected ')',
	 * expecting NUMBER or '('".  Call this function from yyParseError (int).  The
	 * expected tokens are left out if there are more than five.
	 *
	 * @param	terminal
	 *			the terminal that caused the error.
	 * @return	the message.
	 */
	protected String yyGetErrorMessage (int terminal)
	{
		StringBuffer buffer = new StringBuffer ("syntax error: unexpected ");
		if (terminal == 0)
			buffer.append ("end of input");
		else if (terminal < 0 || terminal > 262)
			buffer.append ("token ").append (terminal);
		else if (terminal == 1)		// a character, not the error token
			buffer.append ("'\\x1'");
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
		return buffer.toString ();
	}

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
		// after a rule such as "stmt : error", the same token can be an error again
		if (m_yyErrorToken != yyPeekLookahead ())
		{
			m_yyErrorToken = yyPeekLookahead ();
			System.err.println (yyGetErrorMessage (terminal));
		}
		if (isUnhandledTerminal (terminal))
			return true;
		return false;
	}

	/**
	 * Gets the object value associated with the symbol at the argument's position.
	 *
	 * @param	arg
	 *			the symbol position starting from 1.
	 * @return	the object value associated with symbol.
	 */
	protected Object yyGetValue (int arg)
	{
		return m_yyValues[yyGetIndex (arg)];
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
		return null;
	}


	private final org.yuanheng.cookcc.parser.ast.ProductionParser m_this = (org.yuanheng.cookcc.parser.ast.ProductionParser)this;

	/**
	 * This function is used to change the initial state for the lexer.
	 *
	 * @param	state
	 *			the name of the state
	 */
	protected void begin (String state)
	{
		if ("INITIAL".equals (state))
		{
			begin (INITIAL);
			return;
		}
		throw new IllegalArgumentException ("Unknown lexer state: " + state);
	}

	/**
	 * Push the current state onto lexer state onto stack and
	 * begin the new state specified by the user.
	 *
	 * @param	state
	 *			the new state.
	 */
	protected void yyPushLexerState (String state)
	{
		if ("INITIAL".equals (state))
		{
			yyPushLexerState (INITIAL);
			return;
		}
		throw new IllegalArgumentException ("Unknown lexer state: " + state);
	}

	/**
	 * Check if there are more inputs.  This function is called when EOF is
	 * encountered.
	 *
	 * @return	true to indicate no more inputs.
	 * @throws	IOException
	 * 			in case of an IO error
	 */
	protected boolean yyWrap () throws IOException
	{
		if (yyInputStackSize () > 0)
		{
			yyPopInput ();
			return false;
		}
		return true;
	}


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


/*
 * lexer properties:
 * unicode = true
 * bol = false
 * backup = true
 * cases = 19
 * table = compressed
 * ecs = 21
 * states = 37
 * max symbol value = 65536
 *
 * memory usage:
 * full table = 2424869
 * ecs table = 66314
 * next = 78
 * check = 78
 * default = 40
 * meta = 21
 * compressed table = 65794
 *
 * parser properties:
 * symbols = 13
 * max terminal = 262
 * used terminals = 10
 * non-terminals = 6
 * rules = 19
 * shift/reduce conflicts = 0
 * reduce/reduce conflicts = 0
 *
 * memory usage:
 * ecs table = 647
 * compressed table = 503
 */
}
