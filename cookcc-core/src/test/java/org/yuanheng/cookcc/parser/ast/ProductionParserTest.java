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
import java.util.ArrayList;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * @author	Heng Yuan
 */
public class ProductionParserTest
{
	private void testCase (ProductionParser parser, String rule, String output) throws IOException
	{
		SymbolLibrary lib = new DummySymbolLib ();
		ArrayList<Symbol> symbols = parser.parse (lib, 1, rule);
		Assertions.assertEquals (output, AbstractSymbol.toString (symbols));
	}

	private void testErrorCase (ProductionParser parser, String rule) throws IOException
	{
		SymbolLibrary lib = new DummySymbolLib ();
		Assertions.assertNull (parser.parse (lib, 1, rule));
	}

	@Test
	public void test () throws IOException
	{
		ProductionParser parser = new ProductionParser ();
		testCase (parser, "a b", "a b");
		testCase (parser, "a (b) c (d)", "a (b) c (d)");
		testCase (parser, "a b +", "a b+");
		testCase (parser, "a ( b ) +", "a b+");
		testCase (parser, "(a b)", "a b");
		testCase (parser, "(a b)+", "(a b)+");
		testCase (parser, "(a b)*", "(a b)*");
		testCase (parser, "(a b)?", "(a b)?");
		testCase (parser, "a ( b c d ) +", "a (b c d)+");
		testCase (parser, "a ( b c d ) *", "a (b c d)*");
		testCase (parser, "a ( b c d ) ?", "a (b c d)?");
		testCase (parser, "a ( b c d ) * (e f g)", "a (b c d)* (e f g)");
	}

	@Test
	public void testChar () throws IOException
	{
		ProductionParser parser = new ProductionParser ();
		testCase (parser, "'a' b", "'a' b");
		testCase (parser, "'\\t' b", "'\\t' b");
		testCase (parser, "'\\\\' b", "'\\\\' b");
		testCase (parser, "'-' b", "'-' b");
		testCase (parser, "('-')+", "'-'+");
	}

	@Test
	public void testOr () throws IOException
	{
		ProductionParser parser = new ProductionParser ();
		testCase (parser, "a | b", "(a | b)");
		testCase (parser, "a (a | b)", "a (a | b)");
		testCase (parser, "a (a | b) c", "a (a | b) c");
		testCase (parser, "a (a|b c| d)c", "a (a | b c | d) c");
		testCase (parser, "a (a|b c| d)?c", "a (a | b c | d)? c");
		testCase (parser, "(a | b)", "(a | b)");
		testCase (parser, "(a | b | c | d)", "(a | b | c | d)");
		testCase (parser, "(a | b) +", "(a | b)+");
		testCase (parser, "(a | b | c | d) *", "(a | b | c | d)*");
		testCase (parser, "(a | b* | c+ d+) +", "(a | b* | c+ d+)+");
		testCase (parser, "(a | b (c d)+)", "(a | b (c d)+)");
	}

	@Test
	public void testError () throws IOException
	{
		ProductionParser parser = new ProductionParser ();
		testErrorCase (parser, "a (b");
		testErrorCase (parser, "a ) b");
		testErrorCase (parser, "a ( b ) + *");

		testErrorCase (parser, "(a | b | )");
	}
}
