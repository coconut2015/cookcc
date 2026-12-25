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
package org.yuanheng.cookcc.util;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.io.FileInputStream;

import java.util.Stack;

/**
 * @author Heng Yuan
 */
@org.yuanheng.cookcc.Generated
abstract class FileHeaderLexer
{


	////////////////////////////////////////////////////////////////////////
	//
	// Lexer States
	//
	////////////////////////////////////////////////////////////////////////
	protected final static int INITIAL = 0;
	protected final static int BLOCKCOMMENT = 20;

	// an internal class for lazy initiation
	@org.yuanheng.cookcc.Generated
	private final static class YYLexerTables
	{
		// runs of characters of the same class: the length of each run, then the class
		private final static char[] s_yyEcs = expand (("\011\001\001\002\001\003\025\001\001\002\011\001\001\004\004\001\001\005\ud7d0\001\u0400\006\u0400\007\u2000\001\001\010").toCharArray ());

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

		// each row is 9 wide: the accept value, then the transitions
		private final static char[] s_yyNext = premul (("\000\002\003\004\002\005\006\007\010\000\011\012\004\011\013\014\007\010\007\000\000\000\000\000\000\000\000\001\000\003\000\000\000\000\000\000\002\000\000\004\000\000\000\000\000\007\000\000\000\015\016\000\000\000\012\000\000\000\000\000\000\002\000\012\000\000\000\000\000\000\000\000\010\000\000\000\000\000\000\000\000\006\000\000\000\000\000\000\000\000\001\011\012\011\011\011\017\000\000\006\000\000\000\015\016\000\000\000\012\000\000\000\000\000\000\011\000\005\000\000\000\020\000\000\000\000\000\016\016\021\016\016\022\000\000\000\000\000\000\000\000\000\011\000\005\000\000\000\020\023\000\000\000\003\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\016\000\004\000\000\000\000\000\000\000\000\000\026\027\026\030\031\032\033\034\000\026\035\026\036\031\032\033\034\017\026\000\026\000\000\037\000\000\016\000\027\000\040\000\000\000\000\020\000\000\000\040\041\000\000\000\020\000\000\000\000\000\000\000\000\012\000\000\000\000\000\000\026\000\012\000\000\000\000\000\000\000\000\021\000\000\000\000\000\000\000\000\016\000\035\000\036\000\000\000\000\014\000\000\000\040\041\000\000\000\000\000\000\000\000\000\000\026\000\000\000\000\000\040\041\000\000\000\015\000\000\000\000\000\000\000\000").toCharArray ());

		// multiply the states in the table by the row width, so that each state
		// is stored as its row offset
		private static char[] premul (char[] table)
		{
			char[] next = new char[table.length];
			for (int i = 0; i < table.length; ++i)
			{
				if (i % 9 == 0)
				{
					next[i] = table[i];
				}
				else
				{
					next[i] = (char)(table[i] * 9);
				}
			}
			return next;
		}
	}

	// for passing value from lexer to parser
	private Object _yyValue;

	private Reader _yyIs = new InputStreamReader (System.in, Charset.forName ("UTF-8"));
	private char[] _yyBuffer;
	private int _yyBufferSize = 4096;
	private int _yyMatchStart;
	private int _yyBufferEnd;

	private int _yyBaseState;

	private int _yyTextStart;
	private int _yyLength;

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
	}

	/**
	 * Switch the current input to the old input on stack.  The current input
	 * and its buffered characters are all switch to the old ones.
	 */
	public void yyPopInput ()
	{
		Object[] states = _yyInputStack.pop ();
		_yyIs = (Reader)states[0];
		char[] leftOver = (char[])states[1];

		if (_yyBuffer == null)
		{
			// the input was pushed before the first yyLex ()
			_yyBuffer = new char[_yyBufferSize];
		}
		int curLen = _yyBufferEnd - _yyMatchStart;
		yyAddWrapBOLs (yyCutWrapBOLs (), 0);
		yyAddWrapBOLs ((java.util.TreeMap<?, ?>)states[3], curLen);

		if ((leftOver.length + curLen) > _yyBuffer.length)
		{
			char[] newBuffer = new char[leftOver.length + curLen];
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
			_yyBuffer = new char[_yyBufferSize];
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
		else if (_yyBufferEnd == _yyBuffer.length)
		{
			char[] newBuffer = new char[_yyBuffer.length + Math.max (1, _yyBuffer.length / 2)];

			System.arraycopy (_yyBuffer, 0, newBuffer, 0, _yyBufferEnd);
			_yyBuffer = newBuffer;
		}

		int readSize = _yyIs.read (_yyBuffer, _yyBufferEnd, _yyBuffer.length - _yyBufferEnd);
		if (readSize > 0)
		{
			_yyBufferEnd += readSize;
		}
		else if (readSize < 0 && !yyCallWrap ())		// since we are at EOF, call yyWrap ().  If the return value of yyWrap is false, refresh buffer again
		{
			// yyWrap () may have restored characters into the buffer, such as
			// the ones yyPopInput () brings back after an include.  Use them
			// first: the restored input can be at EOF too, and reading it now
			// would call yyWrap () before they are matched.
			return (_yyBufferEnd - _yyMatchStart) > pending || yyRefreshBuffer ();
		}
		return readSize >= 0;
	}

	// Calls yyWrap ().  A setBOL () call in it is for the first token after the
	// switch, which may come after the token that is being matched and others.
	private boolean yyCallWrap () throws IOException
	{
		boolean nextBOL = _yyIsNextBOL;
		boolean bolSet = m_yyBOLSet;
		int end = _yyBufferEnd;
		Boolean wrapBOL = m_yyWrapBOLs.remove (end);
		m_yyBOLCalled = false;
		try
		{
			return yyWrap ();
		}
		finally
		{
			// also done if yyWrap () throws an exception, since yyLex () can be
			// called again
			if (m_yyBOLCalled)
			{
				wrapBOL = _yyIsNextBOL;
			}
			// yyPopInput () may have brought back the one of an input that ends
			// here too, which comes later
			if (wrapBOL != null && !m_yyWrapBOLs.containsKey (end))
			{
				m_yyWrapBOLs.put (end, wrapBOL);
			}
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
		yyCutWrapBOLs ();
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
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
		if (_yyBuffer != null && bufferSize != _yyBuffer.length)
			_yyBuffer = new char[bufferSize];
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
		_yyMatchStart = 0;
		_yyBufferEnd = 0;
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
		m_yyWrapBOLs.clear ();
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
		// column 0 of each row is the accept value
		char[] yyAccept = yyNext;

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
			int yyMatchedState = (_yyBaseState + (_yyBOL ? 1 : 0)) * 9;

			int yyMatchedLength = 0;

			int yyInternalBufferEnd = _yyBufferEnd;
			int yyLookahead = _yyMatchStart;

			int yyBackupMatchedState = yyMatchedState;
			int yyBackupMatchedLength = 0;

			// the DFA lookup
			while (true)
			{
				// check buffer status
				if (yyLookahead < yyInternalBufferEnd)
				{
					// now okay to process the character
					int yyToState;
					yyToState = yyNext[yyMatchedState + yyEcs[yyBuffer[yyLookahead]]];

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
				else
				{
					int yyLookPos = yyLookahead - _yyMatchStart;
					boolean yyRefresh = yyRefreshBuffer ();
					yyBuffer = _yyBuffer;
					yyInternalBufferEnd = _yyBufferEnd;
					yyLookahead = _yyMatchStart + yyLookPos;
					java.util.Map.Entry<Integer, Boolean> yyWrapBOL = yyReachWrapBOL ();
					if (yyWrapBOL != null)
					{
						// yyWrap () set the BOL status of this token, which has
						// no characters yet
						_yyBOL = yyWrapBOL.getValue ();
						yyMatchedState = (_yyBaseState + (_yyBOL ? 1 : 0)) * 9;
						yyBackupMatchedState = yyMatchedState;
					}
					if (! yyRefresh)
					{
						// <<EOF>>
						int yyToState;
						yyToState = yyNext[yyMatchedState + yyEcs[65536]];
						if (yyToState != 0)
							yyMatchedState = yyToState;
						else
						{
							yyMatchedState = yyBackupMatchedState;
							yyMatchedLength = yyBackupMatchedLength;
						}
						break;
					}
				}
			}

			_yyTextStart = _yyMatchStart;
			_yyMatchStart += yyMatchedLength;
			_yyLength = yyMatchedLength;
			// after an empty token, <<EOF>>, the next one is at the same place
			_yyIsNextBOL = yyMatchedLength == 0 && _yyBOL;


			switch (yyAccept[yyMatchedState])
			{
				case 1:	// {ws}+
				{
					m_this.ignoreWhiteSpace ();
				}
				case 19: break;
				case 2:	// \n+
				{
					yyCheckNewLine ();
					m_this.ignoreWhiteSpace ();
				}
				case 20: break;
				case 3:	// [/][/].*\n
				{
					yyCheckNewLine ();
					m_this.scanLineComment ();
				}
				case 21: break;
				case 4:	// [/][*][*]+[/]
				{
					m_this.ignoreEmptyComment ();
				}
				case 22: break;
				case 5:	// [/][*]+
				{
					m_this.startBlockComment ();
				}
				case 23: break;
				case 12:	// ^{ws}*[*]
				{
					m_this.ignoreLeadingStar ();
				}
				case 30: break;
				case 13:	// {ws}*[*]+[/]
				{
					m_this.endBlockComment ();
				}
				case 31: break;
				case 14:	// {ws}+
				{
					m_this.scanBlockComment ();
				}
				case 32: break;
				case 15:	// [^ \t*/]+
				{
					yyCheckNewLine ();
					m_this.scanBlockComment ();
				}
				case 33: break;
				case 16:	// .
				{
					m_this.scanBlockComment ();
				}
				case 34: break;
				case 6:	// ^{ws}*[^ \t]
				{
					yyCheckNewLine ();
					return m_this.doneScanning ();
				}
				case 24: break;
				case 7:	// .
				{
					return m_this.doneScanning ();
				}
				case 25: break;
				case 8:	// <<EOF>>
				{
					return m_this.doneScanning ();
				}
				case 26: break;
				case 17:	// <<EOF>>
				{
					return m_this.doneScanning ();
				}
				case 35: break;
				case 9:	// .|\n
				{
					yyCheckNewLine ();
					echo ();			// default character action
				}
				case 27: break;
				case 10:	// [\ud800-\udfff]
				{
					echo ();			// default character action
				}
				case 28: break;
				case 11:	// <<EOF>>
				{
					return 0;			// default EOF action
				}
				case 29: break;
				default:
					throw new IOException ("Internal error in FileHeaderLexer lexer.");
			}

		}
	}


	private final org.yuanheng.cookcc.util.FileHeaderScanner m_this = (org.yuanheng.cookcc.util.FileHeaderScanner)this;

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
		if ("BLOCKCOMMENT".equals (state))
		{
			begin (BLOCKCOMMENT);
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
		if ("BLOCKCOMMENT".equals (state))
		{
			yyPushLexerState (BLOCKCOMMENT);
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
 * cases = 17
 * table = ecs
 * ecs = 8
 * states = 34
 * max symbol value = 65536
 *
 * memory usage:
 * full table = 2228258
 * ecs table = 65809
 *
 */
}
