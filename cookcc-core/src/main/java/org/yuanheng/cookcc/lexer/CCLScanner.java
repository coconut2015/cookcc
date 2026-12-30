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
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.io.FileInputStream;

import java.util.Stack;

@org.yuanheng.cookcc.Generated
abstract class CCLScanner
{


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
		private final static char[] s_yyAccept = ("\000\000\020\017\020\015\003\010\010\021\001\000\014\004\013\012\011\010\002\000\000\004\000\000\005\000\004\000\000\005\016\000\000\007\006\000\000\000\000\025").toCharArray ();
		// transitions on a \0 in the input, since in the DFA tables \0 leads
		// from every state to the end-of-buffer state
		private final static char[] s_yyNul = ("\002\002\000\000\000\014\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000").toCharArray ();
		// runs of characters of the same class: the length of each run, then the class
		private final static char[] s_yyEcs = expand (("\001\000\011\001\001\002\042\001\001\003\002\001\012\004\001\005\006\001\003\006\001\007\002\006\014\010\001\011\003\010\001\011\003\010\001\012\001\013\001\014\001\015\002\001\003\006\001\007\002\006\014\010\001\011\001\010\001\016\001\010\001\011\001\017\002\010\001\020\001\001\001\021\ud782\001\u0400\022\u0400\023\u2000\001\001\024").toCharArray ());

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

		private final static char[] s_yyBase = ("\000\004\001\000\003\021\000\003\000\000\002\041\000\005\000\000\055\000\000\000\012\031\061\065\071\022\000\075\025\000\000\101\105\000\000\111\115\121\020\000\053\002\131").toCharArray ();
		private final static char[] s_yyNext = ("\047\047\014\003\026\031\026\026\013\025\004\005\006\000\012\022\027\047\007\010\011\015\010\000\016\040\016\040\040\032\036\017\020\041\000\021\010\000\041\023\023\023\023\002\002\000\024\023\023\030\000\030\030\033\000\033\033\034\000\034\034\035\000\035\035\037\000\037\037\042\000\042\042\043\000\043\043\044\000\044\044\045\000\045\045\046\000\046\046\000\000\000\000\000\000\000\000\000\000\000\000\000").toCharArray ();
		private final static char[] s_yyCheck = ("\000\002\051\000\017\023\017\017\004\015\000\000\000\023\001\012\017\005\000\000\000\005\007\024\005\034\005\034\034\025\031\005\005\046\052\005\005\052\034\013\013\013\013\050\050\052\013\013\013\020\052\020\020\026\052\026\026\027\052\027\027\030\052\030\030\033\052\033\033\037\052\037\037\040\052\040\040\043\052\043\043\044\052\044\044\045\052\045\045\052\052\052\052\052\052\052\052\052\052\052\052\052").toCharArray ();
		private final static char[] s_yyDefaults = ("\050\000\052\002\002\051\002\002\002\002\004\002\002\002\002\002\002\007\002\013\013\002\002\002\002\002\002\002\002\002\002\002\034\002\002\034\034\034\002\052\052\052\052").toCharArray ();
		private final static char[] s_yyMeta = ("\000\000\001\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\001").toCharArray ();
	}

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
	// whether the text is there, but setBOL () in yyWrap () was for it, so that
	// the token is matched again, in the state that it began in
	private boolean m_yyMatchBOL;
	private Stack<Integer> _yyLexerStack;
	private Stack<Object[]> _yyInputStack;

	// we need to track beginning of line (BOL) status
	private boolean _yyIsNextBOL = true;
	private boolean _yyBOL = true;
	// whether setBOL () was called since the current token was matched
	private boolean m_yyBOLSet;
	// whether setBOL () was called, so that a call from yyWrap () is noticed
	private boolean m_yyBOLCalled;
	// the setBOL () calls in yyWrap (): the index in _yyBuffer of the first
	// character after the switch, which can come after characters that are still
	// to be matched, and the value for the token that starts there
	private final java.util.TreeMap<Integer, Boolean> m_yyWrapBOLs = new java.util.TreeMap<Integer, Boolean> ();
	// while yyWrap () runs: the one for the end of the buffer, from an input that
	// ended there before, or null, and its place
	private Boolean m_yyEndBOL;
	private int m_yyEndPlace;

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

		java.util.TreeMap<Integer, Boolean> wrapBOLs = yyCutWrapBOLs ();
		if (m_yyEndBOL != null && m_yyEndPlace > 0)
		{
			// it is for what comes after the text matched so far
			if (!wrapBOLs.containsKey (m_yyEndPlace))
			{
				wrapBOLs.put (m_yyEndPlace, m_yyEndBOL);
			}
			m_yyEndBOL = null;
		}
		Boolean wrapBOL = m_yyWrapBOLs.remove (0);
		if (wrapBOL != null)
		{
			// the new input comes before the place that was just reached
			wrapBOLs.put (0, wrapBOL);
		}
		states[3] = wrapBOLs;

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
		yyAddWrapBOLs (yyCutWrapBOLs (), 0);
		yyAddWrapBOLs ((java.util.TreeMap<?, ?>)states[3], curLen);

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
		m_yyBOLCalled = true;
		m_yyBOLSet = true;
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
		boolean shorter = n < _yyMatchStart - _yyTextStart;
		_yyMatchStart = _yyTextStart + n;
		_yyLength = n;
		if (shorter)
		{
			yyCheckNewLine ();
		}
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


	// Checks whether the current token ends with a '\n'.  It is called before the
	// action, for the patterns that can match a '\n' or no text, and by yyLess ().
	private void yyCheckNewLine ()
	{
		boolean newLine = _yyLength > 0 && _yyBuffer[_yyMatchStart - 1] == '\n';
		if (!m_yyBOLSet)
		{
			// after an empty token, the next one is at the same place
			_yyIsNextBOL = _yyLength > 0 ? newLine : _yyBOL;
		}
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
			yyAddWrapBOLs (yyCutWrapBOLs (), 0);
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
	// m_yyMatchAgain and m_yyMatchBOL.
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
			// the text can be back after an input without tokens, which the
			// setBOL () call was for
			m_yyMatchBOL = !m_yyMatchAgain && m_yyMatchLength > 0 && !m_yyWrapBOLs.isEmpty () && m_yyWrapBOLs.firstKey () <= _yyMatchStart;
		}
	}

	// Applies what yyWrap () did to a token that starts after it.
	private void yyStartAfterWrap ()
	{
		java.util.Map.Entry<Integer, Boolean> wrapBOL = yyReachWrapBOL ();
		if (wrapBOL != null)
		{
			// _yyIsNextBOL is for when reading more input throws an exception
			// and yyLex () is called again
			_yyBOL = wrapBOL.getValue ();
			_yyIsNextBOL = _yyBOL;
		}
	}

	// Calls yyWrap ().  A setBOL () call in it is for the first token after the
	// switch, which may come after the token that is being matched and others.
	private boolean yyCallWrap () throws IOException
	{
		boolean nextBOL = _yyIsNextBOL;
		boolean bolSet = m_yyBOLSet;
		int end = _yyBufferEnd;
		m_yyEndBOL = m_yyWrapBOLs.remove (end);
		m_yyEndPlace = end;
		m_yyBOLCalled = false;
		try
		{
			return yyWrap ();
		}
		finally
		{
			// also done if yyWrap () throws an exception, since yyLex () can be
			// called again
			if (m_yyMatchInput != -2 && m_yyMatchInput != yyInputStackSize ())
			{
				// the next input starts right here, and not after the text
				// matched so far
				end = 0;
			}
			if (m_yyBOLCalled)
			{
				m_yyEndBOL = _yyIsNextBOL;
				m_yyEndPlace = end;
			}
			// yyPopInput () may have brought back the one of an input that ends
			// here too, which comes later
			if (m_yyEndBOL != null && !m_yyWrapBOLs.containsKey (m_yyEndPlace))
			{
				m_yyWrapBOLs.put (m_yyEndPlace, m_yyEndBOL);
			}
			m_yyEndBOL = null;
			_yyIsNextBOL = nextBOL;
			m_yyBOLSet = bolSet;
		}
	}

	// Removes the setBOL () calls in yyWrap () for places that the lexer has
	// reached, and returns the last one, or null if there is none.
	private java.util.Map.Entry<Integer, Boolean> yyReachWrapBOL ()
	{
		java.util.Map.Entry<Integer, Boolean> last = null;
		while (!m_yyWrapBOLs.isEmpty () && m_yyWrapBOLs.firstKey () <= _yyMatchStart)
		{
			last = m_yyWrapBOLs.pollFirstEntry ();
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
		for (java.util.Map.Entry<Integer, Boolean> entry : m_yyWrapBOLs.entrySet ())
		{
			rest.put (entry.getKey () - _yyMatchStart, entry.getValue ());
		}
		m_yyWrapBOLs.clear ();
		if (last != null)
		{
			m_yyWrapBOLs.put (last.getKey () - _yyMatchStart, last.getValue ());
		}
		return rest;
	}

	private void yyAddWrapBOLs (java.util.TreeMap<?, ?> places, int distance)
	{
		for (java.util.Map.Entry<?, ?> entry : places.entrySet ())
		{
			m_yyWrapBOLs.put ((Integer)entry.getKey () + distance, (Boolean)entry.getValue ());
		}
	}

	/**
	 * Reset the internal buffer.
	 */
	public void yyResetBuffer ()
	{
		if (m_yyMatchInput == yyInputStackSize ())
		{
			m_yyMatchInput = -1;
			if (m_yyEndPlace > 0)
			{
				m_yyEndBOL = null;
			}
		}
		yyCutWrapBOLs ();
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
		yyCutWrapBOLs ();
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

		_yyIsNextBOL = true;
		_yyBOL = true;
		m_yyBOLSet = false;
		// in yyWrap (), this replaces an earlier setBOL () call
		m_yyBOLCalled = true;
		m_yyWrapBOLs.clear ();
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
					else if (m_yyMatchBOL)
					{
						lookPos = 0;
						// without more input, match what is in the buffer
						atEof = !refresh;
						refresh = true;
					}
					if (lookPos == 0)
					{
						// match from the start
						matchedLength = 0;
						yyBackupMatchedLength = 0;
						yyStartAfterWrap ();
						yyMatchedState = baseState + (_yyBOL ? 1 : 0);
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
					if (yyToState >= 40)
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
					if (yyToState >= 40)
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
	public int yyLex () throws IOException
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
			// An input ends after a token that ends there, so yyWrap () decides.
			// For a token that goes on after it, a setBOL () call in the action does.
			java.util.Map.Entry<Integer, Boolean> yyNextBOL = yyReachWrapBOL ();
			if (yyNextBOL != null && (!m_yyBOLSet || yyNextBOL.getKey () == _yyMatchStart))
			{
				_yyIsNextBOL = yyNextBOL.getValue ();
			}
			// _yyIsNextBOL stays until the token is matched, in case that reading
			// more input throws an exception and yyLex () is called again
			_yyBOL = _yyIsNextBOL;
			if (m_yyBOLSet)		// faster than a write for each token
			{
				m_yyBOLSet = false;
			}
			int yyStartState = _yyBaseState + (_yyBOL ? 1 : 0);
			int yyMatchedState = yyStartState;
			int yyToState;

			int yyMatchedLength = 0;
			int yyLookahead = _yyMatchStart;

			int yyBackupMatchedState = yyMatchedState;
			int yyBackupMatchedLength = 0;

			// The DFA lookup.  There is no end-of-buffer check here: the
			// \0 sentinel after the last character leads to the
			// end-of-buffer state, which accepts case 21.
			while (true)
			{
				yySymbol = yyEcs[yyBuffer[yyLookahead]];
				yyToState = yyMatchedState;
				while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
				{
					yyToState = yyDefault[yyToState];
					if (yyToState >= 40)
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
				// after an empty token, <<EOF>>, the next one is at the same place
				_yyIsNextBOL = yyMatchedLength == 0 && _yyBOL;


				// "continue" in an action leaves this loop, not yyMatch
				do
				switch (yyAccept[yyMatchedState])
				{
					case 21:	// end of buffer, or a \0 in the input
					{
						// The match ends with the \0 that led to this state, so
						// take the match back.
						_yyMatchStart = _yyTextStart;

						// The usual case: the end-of-buffer sentinel.  Read more
						// input and match the token again from its start.
						boolean yyAtEnd = (_yyTextStart + yyMatchedLength - 1 == _yyBufferEnd);
						// this token is still to be matched, so keep its BOL status
						_yyIsNextBOL = _yyBOL;
						int yyTokenState = _yyBaseState;
						boolean yyRead = yyAtEnd;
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
							yyStartAfterWrap ();
							yyStartState = yyTokenState + (_yyBOL ? 1 : 0);
						}
						if (yyRead && m_yyMatchBOL)
						{
							// the token keeps its state, but not its BOL status
							yyStartAfterWrap ();
							yyStartState = yyTokenState + (_yyBOL ? 1 : 0);
						}

						// The rare cases, the end of the input, a \0 in the
						// input and a token that keeps its state, are matched
						// outside of this method.
						yyMatchedLength = yyLexSlow (yyStartState, yyTokenState, yyAtEnd);
						yyMatchedState = m_yySlowState;
						continue yyMatch;
					}
					case 1:	// ^'['
					{
						m_this.scanCCLStart ();
					}
					case 22: break;
					case 2:	// ^'[^'
					{
						m_this.scanNotCCLStart ();
					}
					case 23: break;
					case 3:	// ']'
					{
						return m_this.scanCCLEnd ();
					}
					case 24: break;
					case 4:	// '\\'([0-9]{1,3})
					{
						m_this.scanOct ();
					}
					case 25: break;
					case 5:	// '\\x'[a-fA-F0-9]{1,2}
					{
						m_this.scanHex ();
					}
					case 26: break;
					case 6:	// '\\u'[a-fA-F0-9]{4}
					{
						m_this.scanUnicode ();
					}
					case 27: break;
					case 7:	// '\\u{'[a-fA-F0-9]{1,6}'}'
					{
						m_this.scanCodePoint ();
					}
					case 28: break;
					case 8:	// '\\'?([\ud800-\udbff][\udc00-\udfff]|[\ud800-\udfff])
					{
						m_this.scanSupplementary ();
					}
					case 29: break;
					case 9:	// '\\x'
					{
						m_this.scanEscapeError ();
					}
					case 30: break;
					case 10:	// '\\u'
					{
						m_this.scanEscapeError ();
					}
					case 31: break;
					case 11:	// '\\'[dDsSwW]
					{
						m_this.scanEscapeClass ();
					}
					case 32: break;
					case 12:	// '\\'.
					{
						m_this.scanEscape ();
					}
					case 33: break;
					case 13:	// '\\'
					{
						m_this.scanEscapeError2 ();
					}
					case 34: break;
					case 14:	// '[:'('^'?)([a-zA-Z]+)':]'
					{
						m_this.scanPosixCCL ();
					}
					case 35: break;
					case 15:	// '-'
					{
						m_this.scanRange ();
					}
					case 36: break;
					case 16:	// .|\n
					{
						yyCheckNewLine ();
						m_this.scanChar ();
					}
					case 37: break;
					case 17:	// <<EOF>>
					{
						return m_this.scanEOF ();
					}
					case 38: break;
					case 18:	// .|\n
					{
						yyCheckNewLine ();
						echo ();			// default character action
					}
					case 39: break;
					case 19:	// [\ud800-\udfff]
					{
						echo ();			// default character action
					}
					case 40: break;
					case 20:	// <<EOF>>
					{
						return 0;			// default EOF action
					}
					case 41: break;
					default:
						throw new IOException ("Internal error in CCLScanner lexer.");
				}
				while (false);
				break;
			}

		}
	}


	private final org.yuanheng.cookcc.lexer.CCLParser m_this = (org.yuanheng.cookcc.lexer.CCLParser)this;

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
 * bol = true
 * backup = true
 * cases = 20
 * table = compressed
 * ecs = 21
 * states = 40
 * max symbol value = 65536
 *
 * memory usage:
 * full table = 2621480
 * ecs table = 66377
 * next = 102
 * check = 102
 * default = 43
 * meta = 21
 * compressed table = 65848
 *
 */
}
