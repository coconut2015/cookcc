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

import org.yuanheng.cookcc.*;

import java.io.IOException;
import java.io.StringReader;

/**
 * @author Heng Yuan
 */
// unicode: the scanner reads the source's characters, not platform-encoded bytes
@CookCCOption (lexerTable = "ecs", unicode = true)
public class FileHeaderScanner extends FileHeaderLexer
{
	private StringBuffer m_buffer = new StringBuffer ();

	@Shortcuts (shortcuts = {
		@Shortcut (name = "ws", pattern = "[ \\t]")
	})
	@Lexs (patterns = {
		@Lex (pattern = "{ws}+"),
		@Lex (pattern = "\\n+")
	})
	protected void ignoreWhiteSpace ()
	{
	}

	@Lex (pattern = "[/][/].*\\n")
	protected void scanLineComment ()
	{
		m_buffer.append (yyText ().substring (2));
	}

	// longer than the start of a comment, so this one is used for /**/ and /***/, but not for /*/
	@Lex (pattern = "[/][*][*]+[/]")
	protected void ignoreEmptyComment ()
	{
	}

	@Lex (pattern = "[/][*]+")
	protected void startBlockComment ()
	{
		begin ("BLOCKCOMMENT");
	}

	@Lex (pattern = "^{ws}*[*]", state= "BLOCKCOMMENT")
	protected void ignoreLeadingStar ()
	{
	}

	@Lex (pattern = "{ws}*[*]+[/]", state = "BLOCKCOMMENT")
	protected void endBlockComment ()
	{
		begin ("INITIAL");
	}

	@Lexs (patterns = {
			@Lex (pattern = "{ws}+", state = "BLOCKCOMMENT"),
			@Lex (pattern = "[^ \\t*/]+", state = "BLOCKCOMMENT"),
			@Lex (pattern = ".", state = "BLOCKCOMMENT")
	})
	protected void scanBlockComment ()
	{
		m_buffer.append (yyText ());
	}

	@Lexs (patterns = {
		@Lex (pattern = "^{ws}*[^ \\t]"),
		@Lex (pattern = "."),
		@Lex (pattern = "<<EOF>>"),
		@Lex(pattern = "<<EOF>>", state = "BLOCKCOMMENT")
	})
	protected int doneScanning ()
	{
		return 0;
	}

	/**
	 * Gets the comments at the start of a source file, before its first code.
	 *
	 * @param	source
	 *			the source code.
	 * @return	the comments at the start of the source.
	 * @throws	IOException
	 *			not thrown in practice, since the source is in memory.
	 */
	public static String getFileHeader (CharSequence source) throws IOException
	{
		FileHeaderScanner scanner = new FileHeaderScanner ();
		// the patterns only know \n, so the other line ends of Java are changed to it
		scanner.setInput (new StringReader (source.toString ().replaceAll ("\r\n?", "\n")));
		scanner.yyLex ();
		return scanner.m_buffer.toString ();
	}
}
