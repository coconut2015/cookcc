/*
 * CookCC Copyright (c) 2008-2026, Heng Yuan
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
package org.yuanheng.cookcc;

import java.io.IOException;
import java.io.Reader;
import java.util.Collection;

/**
 * This class is merely a place holder.
 *
 * @author  Heng Yuan
 * @since   0.3
 */
public abstract class CookCCChar
{
    /**
     * A token that the error recovery works on.
     *
     * @since   1.0.0
     */
    protected final static class YYParserState
    {
        /** the token type */
        public int token;
        /** the value associated with the token */
        public Object value;

        private YYParserState ()
        {
        }
    }

    /**
     * Check whether or not the current token at the beginning of the line.  This
     * function is not accurate if the user does multi-line pattern matching or
     * have trail contexts at the end of the line.
     *
     * @return  whether or not the current token is at the beginning of the line.
     */
    public boolean isBOL ()
    {
        return false;
    }

    /**
     * Set whether or not the next token at the beginning of the line.
     *
     * @param   bol
     *          the bol status
     */
    public void setBOL (boolean bol)
    {
    }

    /**
     * Return the current line number.
     * <p>
     * This function is only available in line mode.
     *
     * @return  the current line number.
     * @since   0.4
     */
    public int getLineNumber ()
    {
        return 0;
    }

    /**
     * Print the current string token to the standard output.
     */
    public void echo ()
    {
    }

    protected boolean debugLexer (int baseState, int matchedState, int accept)
    {
        return true;
    }

    protected boolean debugLexerBackup (int baseState, int backupState, String backupString)
    {
        return true;
    }

    protected boolean debugParser (int fromState, int toState, int reduceState, int symbol)
    {
        return true;
    }

    /**
     * Get the current token text.
     * <p>
     * Avoid calling this function unless it is absolutely necessary since it creates
     * a copy of the token string.  The string length can be found by reading _yyLength
     * or calling yyLength () function.
     *
     * @return  the current text token.
     */
    public String yyText ()
    {
        return null;
    }

    /**
     * Get the text that a named group, <code>(?&lt;name&gt;r)</code>, matched
     * in the current token.
     * <p>
     * This function is only available if a pattern has a named group.
     *
     * @param   name
     *          the name of the group.
     * @return  the text of the group, which can be empty.
     * @throws  IllegalArgumentException
     *          if the pattern that matched has no group with the name.
     * @since   1.0.0
     */
    public String yyText (String name)
    {
        return null;
    }

    /**
     * Get the current text token's length.  Actions specified in the CookCC file
     * can directly access the variable _yyLength.
     *
     * @return  the string token length
     */
    public int yyLength ()
    {
        return 0;
    }

    /**
     * Get the line that the current token starts on.  The first line of each
     * input is 1.
     * <p>
     * This function is only available with the position option.
     *
     * @return  the line of the first character of the current token.
     * @since   1.0.0
     */
    public int yyLine ()
    {
        return 0;
    }

    /**
     * Get the column that the current token starts at.  The first column of each
     * line is 1, and each {@code char}, including a tab, is one column.
     * <p>
     * This function is only available with the position option.
     *
     * @return  the column of the first character of the current token.
     * @since   1.0.0
     */
    public int yyColumn ()
    {
        return 0;
    }

    /**
     * Get the offset of the current token: the number of {@code char}s before it
     * in its input.
     * <p>
     * This function is only available with the position option.
     *
     * @return  the offset of the first character of the current token.
     * @since   1.0.0
     */
    public int yyOffset ()
    {
        return 0;
    }

    /**
     * Get the line right after the last character of the current token.
     * <p>
     * This function is only available with the position option.
     *
     * @return  the line on which the current token ends.
     * @since   1.0.0
     */
    public int yyEndLine ()
    {
        return 0;
    }

    /**
     * Get the column right after the last character of the current token.
     * <p>
     * This function is only available with the position option.
     *
     * @return  the column after the current token.
     * @since   1.0.0
     */
    public int yyEndColumn ()
    {
        return 0;
    }

    /**
     * Get the offset right after the last character of the current token.
     * <p>
     * This function is only available with the position option.
     *
     * @return  the offset after the current token.
     * @since   1.0.0
     */
    public int yyEndOffset ()
    {
        return 0;
    }

    /**
     * Get the name of the input that the current token starts in.
     * <p>
     * This function is only available with the position option.
     *
     * @return  the name given to setInput () or yyPushInput (), or null if there was none.
     * @since   1.0.0
     */
    public String yyInputName ()
    {
        return null;
    }

    /**
     * Call this function to start the scanning of the input.
     *
     * @return  a token or status value.
     * @throws  java.io.IOException
     *          in case of I/O error.
     */
    protected int yyLex () throws IOException
    {
        return 0;
    }

    /**
     * Reset the internal buffer.
     */
    public void yyResetBuffer ()
    {
    }

    /**
     * This function can only be called before lexing or after lexing has ended.
     *
     * @param   bufferSize
     *          the new buffer size.
     */
    public void setBufferSize (int bufferSize)
    {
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
    }

    /**
     * Put all but n characters back to the input stream.  Be aware that calling
     * yyLess (0) is allowed, but be sure to change the state some how to avoid
     * an endless loop.
     *
     * @param   n
     *          The number of characters.
     */
    protected void yyLess (int n)
    {
    }

    /**
     * This function is used to change the initial state for the lexer.
     *
     * @param   state
     *          the state value
     */
    protected void begin (int state)
    {
    }

    /**
     * This function is used to change the initial state for the lexer.
     *
     * @param   state
     *          the name of the state
     */
    protected void begin (String state)
    {
    }

    /**
     * Push the current state onto lexer state onto stack and
     * begin the new state specified by the user.
     *
     * @param   newState
     *          the new state.
     */
    protected void yyPushLexerState (int newState)
    {
    }

    /**
     * Push the current state onto lexer state onto stack and
     * begin the new state specified by the user.
     *
     * @param   newState
     *          the new state.
     */
    protected void yyPushLexerState (String newState)
    {
    }

    /**
     * Restore the previous lexer state.
     */
    protected void yyPopLexerState ()
    {
    }

    /**
     * Call this function to start parsing.
     *
     * @return  0 if everything is okay, or 1 if an error occurred.
     * @throws  IOException
     *          in case of error
     */
    public int yyParse () throws IOException
    {
        return 0;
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
    }

    /**
     * Check if the terminal is not handled by the parser.
     *
     * @param   terminal
     *          terminal obtained from calling yyLex ()
     * @return  true if the terminal is not handled by the parser.
     *          false otherwise.
     * @since   0.4
     */
    protected boolean isUnhandledTerminal (int terminal)
    {
        return false;
    }

    /**
     * Get the tokens that the parser can continue with.  Call this function from
     * {@link #yyParseError(int)} to find out what was expected instead of the token
     * that caused the error.
     * <p>
     * Some tokens can be missing if the parser reduced a rule before it found the
     * error, which is more likely with the defaultreduce option.
     *
     * @return  the token values in ascending order.  0 is the end of the input.
     * @since   1.0.0
     */
    protected int[] yyGetExpectedTokens ()
    {
        return null;
    }

    /**
     * Get a message for a syntax error, such as "syntax error: unexpected ')',
     * expecting NUMBER or '('".  Call this function from {@link #yyParseError(int)}.
     * The expected tokens are left out if there are more than five.  With the
     * position option, the message starts with the position of the token, such as
     * "line 3, column 14: ".
     *
     * @param   terminal
     *          the terminal that caused the error.
     * @return  the message.
     * @since   1.0.0
     */
    protected String yyGetErrorMessage (int terminal)
    {
        return null;
    }

    /**
     * This function reports error and return true if critical error occurred, or
     * false if the error has been successfully recovered.  IOException is an optional
     * choice of reporting error.
     * <p>
     * The generated version prints {@link #yyGetErrorMessage(int)} to {@code System.err}.
     * Override this function to report errors in another way.
     *
     * @param   terminal
     *          the terminal that caused the error.
     * @return  true if irrecoverable error occurred.  Or simply throw an IOException.
     *          false if the parsing can be continued to check for specific
     *          error tokens.
     * @throws  IOException
     *          in case of error.
     */
    protected boolean yyParseError (int terminal) throws IOException
    {
        return false;
    }

    /**
     * Gets the object value associated with the symbol at the argument's position.
     *
     * @param   arg
     *          the symbol position starting from 1.
     * @return  the object value associated with symbol.
     */
    protected Object yyGetValue (int arg)
    {
        return null;
    }

    /**
     * Get the line that a symbol of the rule starts on.
     * <p>
     * A symbol that matched nothing is at the end of the symbol before it.  The
     * whole rule starts at its first symbol that is not empty.
     * <p>
     * This function is only available with the position option.
     *
     * @param   arg
     *          the symbol position starting from 1, or 0 for the whole rule.
     * @return  the line of the first character of the symbol.
     * @since   1.0.0
     */
    protected int yyGetLine (int arg)
    {
        return 0;
    }

    /**
     * Get the column that a symbol of the rule starts at.  See {@link #yyGetLine(int)}.
     * <p>
     * This function is only available with the position option.
     *
     * @param   arg
     *          the symbol position starting from 1, or 0 for the whole rule.
     * @return  the column of the first character of the symbol.
     * @since   1.0.0
     */
    protected int yyGetColumn (int arg)
    {
        return 0;
    }

    /**
     * Get the offset of a symbol of the rule in its input.  See {@link #yyGetLine(int)}.
     * <p>
     * This function is only available with the position option.
     *
     * @param   arg
     *          the symbol position starting from 1, or 0 for the whole rule.
     * @return  the offset of the first character of the symbol.
     * @since   1.0.0
     */
    protected int yyGetOffset (int arg)
    {
        return 0;
    }

    /**
     * Get the line right after the last character of a symbol of the rule.  See {@link #yyGetLine(int)}.
     * <p>
     * This function is only available with the position option.
     *
     * @param   arg
     *          the symbol position starting from 1, or 0 for the whole rule.
     * @return  the line on which the symbol ends.
     * @since   1.0.0
     */
    protected int yyGetEndLine (int arg)
    {
        return 0;
    }

    /**
     * Get the column right after the last character of a symbol of the rule.  See {@link #yyGetLine(int)}.
     * <p>
     * This function is only available with the position option.
     *
     * @param   arg
     *          the symbol position starting from 1, or 0 for the whole rule.
     * @return  the column after the symbol.
     * @since   1.0.0
     */
    protected int yyGetEndColumn (int arg)
    {
        return 0;
    }

    /**
     * Get the offset right after the last character of a symbol of the rule.  See {@link #yyGetLine(int)}.
     * <p>
     * This function is only available with the position option.
     *
     * @param   arg
     *          the symbol position starting from 1, or 0 for the whole rule.
     * @return  the offset after the symbol.
     * @since   1.0.0
     */
    protected int yyGetEndOffset (int arg)
    {
        return 0;
    }

    /**
     * Get the name of the input that a symbol of the rule starts in.  See {@link #yyGetLine(int)}.
     * <p>
     * This function is only available with the position option.
     *
     * @param   arg
     *          the symbol position starting from 1, or 0 for the whole rule.
     * @return  the name given to setInput () or yyPushInput (), or null if there was none.
     * @since   1.0.0
     */
    protected String yyGetInputName (int arg)
    {
        return null;
    }

    /**
     * Set the object value for the current non-terminal being reduced.
     *
     * @param   value
     *          the object value for the current non-terminal.
     */
    protected void yySetValue (Object value)
    {
    }

    /**
     * Obtain the current list of captured terminals.
     * <p>
     * Each Object[] contains two values.  The first is the {@link Integer} value
     * of the terminal.  The second value is the value associated with the terminal.
     *
     * @param   arg
     *          the symbol position starting from 1.
     * @return  the captured terminals associated with the symbol
     * @since   0.4
     */
    protected Collection<Object[]> getCapturedTerminals (int arg)
    {
        return null;
    }

    /**
     * Obtain the string representation for a symbol, which includes terminals
     * and non-terminals.
     *
     * @param   symbol
     *          The integer value of a symbol
     * @return  the string representation of the symbol
     * @since   0.4
     */
    protected String getSymbolName (int symbol)
    {
        return "";
    }

    /**
     * Get the name of a token for error messages.  This function is only generated if
     * the grammar uses {@link TokenName}.  Override it to show other names.
     *
     * @param   token
     *          the value of the token.  0 is the end of the input.
     * @return  the readable name, or the same as {@link #getSymbolName(int)} if the
     *          token does not have one.
     * @since   1.0.0
     */
    protected String yyGetTokenName (int token)
    {
        return "";
    }

    /**
     * Return the object associated with the token.  A parser without a lexer
     * overrides it.
     * <p>
     * This function is not available in a class with both a lexer and a parser.
     *
     * @return  the object associated with the token.
     * @since   1.0.0
     */
    protected Object yyValue ()
    {
        return null;
    }

    /**
     * This function is used by the error handling grammars to check the immediate
     * lookahead token on the stack.
     * <p>
     * This function is only available if the parser has error recovery, which is the
     * default.
     *
     * @return  the top of lookahead stack.
     * @since   1.0.0
     */
    protected YYParserState yyPeekLookahead ()
    {
        return null;
    }

    /**
     * This function is used by the error handling grammars to pop an unwanted
     * token from the lookahead stack.  The end of the input stays, since the lexer
     * would only return it again and the error recovery would never end.
     * <p>
     * This function is only available if the parser has error recovery, which is the
     * default.
     *
     * @since   1.0.0
     */
    protected void yyPopLookahead ()
    {
    }

    /**
     * Open a file to read as UTF-8.
     *
     * @param   file
     *          the file name.
     * @return  the input for the file.
     * @throws  IOException
     *          if the file cannot be opened.
     * @since   1.0.0
     */
    protected static Reader open (String file) throws IOException
    {
        return null;
    }

    /**
     * Get the debugging string that represent the current parsing stack.
     *
     * @return  a string representation of the parsing stack.
     * @since   1.0.0
     */
    protected String yyGetStateString ()
    {
        return "";
    }

    /**
     * Switch the current input to the old input on stack.  The current input
     * and its buffered characters are all switch to the old ones.
     */
    public void yyPopInput ()
    {
    }

    /**
     * Obtain the number of input objects on the stack.
     *
     * @return  the number of input objects on the stack.
     */
    public int yyInputStackSize ()
    {
        return 0;
    }

    /**
     * Check if there are more inputs.  This function is called when EOF is
     * encountered.
     *
     * @return  true to indicate no more inputs.
     * @throws  IOException
     *          in case of an IO error
     */
    protected boolean yyWrap () throws IOException
    {
        return true;
    }

    /**
     * Set the current input.
     *
     * @param   reader
     *          the new input.
     */
    public void setInput (Reader reader)
    {
    }

    /**
     * Set the current input and its name.  Positions start at line 1, column 1
     * again after the characters that are still in the buffer.
     * <p>
     * This function is only available with the position option.
     *
     * @param   reader
     *          the new input.
     * @param   name
     *          the name that {@link #yyInputName()} returns, such as a file name, or null.
     * @since   1.0.0
     */
    public void setInput (Reader reader, String name)
    {
    }

    /**
     * Obtain the current input.
     *
     * @return  the current input
     */
    public Reader getInput ()
    {
        return null;
    }

    /**
     * Switch the current input to the new input.  The old input and already
     * buffered characters are pushed onto the stack.
     *
     * @param   reader
     *          the new input
     */
    public void yyPushInput (Reader reader)
    {
    }

    /**
     * Switch the current input to the new input.  The old input and already
     * buffered characters are pushed onto the stack.
     * <p>
     * Positions start at line 1, column 1 in the new input.  yyPopInput () goes
     * back to the position in the old input.
     * <p>
     * This function is only available with the position option.
     *
     * @param   reader
     *          the new input.
     * @param   name
     *          the name that {@link #yyInputName()} returns, such as a file name, or null.
     * @since   1.0.0
     */
    public void yyPushInput (Reader reader, String name)
    {
    }
}
