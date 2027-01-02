<#setting number_format=0>
<#macro array a><#list a as i><#if i_index &gt; 0>,</#if>${i}</#list></#macro>
<#macro longintarray a>${a?stringresource()}</#macro>
<#macro intarray a>${a?javastring()}</#macro>
<#-- the class of each character, as runs if that is smaller -->
<#macro ecsTable ecs runs>
<#if runs?has_content>
<@longintarray runs/>
		// runs of characters of the same class: the length of each run, then the class
		private final static char[] s_yyEcs = expand (<@intarray runs/>);

		private static char[] expand (char[] runs)
		{
			char[] table = new char[${ecs?size}];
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

<#else>
<@longintarray ecs/>
		private final static char[] s_yyEcs = <@intarray ecs/>;
</#if>
</#macro>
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
<#--
  parserPremul: the same for the states of an ecs parser, without an accept
  value.  A positive entry is a row offset, and a negative one a rule to reduce.
  The largest offset is less than the size of the table.
-->
<#assign parserPremul = parser?has_content && parser.table == "ecs">
<#if parserPremul>
<#assign parserWidth = parser.premulWidth>
<#assign parserType = (parser.premulTable?size gt 32767)?then("int", "short")>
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
<#macro groupPosition p><#list p.scans?reverse as s><#if s.wholeChars>yyMoveChars (</#if>yyGroupScan (</#list><#if p.wholeChars>yyMoveChars (<#if p.fromEnd>m_yyGroupLength, -<#else>0, </#if>${p.offset})<#else><#if p.fromEnd>m_yyGroupLength - </#if>${p.offset}</#if><#list p.scans as s>, "${s.chars?j_string}")<#if s.wholeChars>, ${s.skip})<#elseif s.skip != 0> + ${s.skip}</#if></#list></#macro>
<#-- whether the parser keeps the position of each symbol, which it gets from the lexer -->
<#assign positions = (lexer?has_content && parser?has_content)?then(lexer.position, false)>
<#-- sets the position of the node "yyAst" to that of the rule -->
<#macro cc_astPosition>
					yyAst.setPosition (yyGetInputName (0), yyGetLine (0), yyGetColumn (0), yyGetOffset (0),
									 yyGetEndLine (0), yyGetEndColumn (0), yyGetEndOffset (0));
</#macro>
<#-- the action of a rule: the grammar i, its right side p, and the index of p in i.  "single" cases have one label each, see ParserActions -->
<#macro cc_case i p index single>
<#if i.type == 'n'>
				case ${p.caseValue}:	// ${i.rule} : ${cc_terms (p.terms)}
<#if p.translatedTerms??>					// converted to ${i.rule} : ${cc_terms (p.translatedTerms)} </#if>
<#if single>
				if (true)
</#if>
				{
					<#list p.action?actioncode() as a><#if a_index % 2 == 0>${a}<#else><#if a == "$">_yyValue<#else><@type p a parser.formats "yyGetValue (" + a + ")"/></#if></#if></#list>
				}
<#if single>
				break;
<#else>
				case ${p.caseValue + parser.caseCount}: break;
</#if>
<#elseif i.type == '?'>
				// internally generated optional rule
				case ${p.caseValue}:	// ${i.rule} : ${cc_terms (p.terms)}
				{
				<#if index == 0>
					_yyValue = null;
				<#else>
					<#if p.termCount == 1>
					_yyValue = yyGetValue (1);
					<#else>
					org.yuanheng.cookcc.ASTNode yyAst = new org.yuanheng.cookcc.ASTNode (${i.symbol}, "${i.rule}", ${p.caseValue});
					for (int yyI = 0; yyI < ${p.termCount}; ++yyI)
					{
						yyAst.add (yyGetValue (yyI + 1));
					}
<#if positions>
<@cc_astPosition/>
</#if>
					_yyValue = yyAst;
					</#if>
				</#if>
					break;
				}
<#elseif i.type == '*'>
				// internally generated optional list rule
				case ${p.caseValue}:	// ${i.rule} : ${cc_terms (p.terms)}
				{
				<#if index == 0>
<#if positions>
					org.yuanheng.cookcc.ASTListNode yyAst = new org.yuanheng.cookcc.ASTListNode (${i.symbol}, "${i.rule}", ${p.caseValue});
<@cc_astPosition/>
					_yyValue = yyAst;
<#else>
					_yyValue = new org.yuanheng.cookcc.ASTListNode (${i.symbol}, "${i.rule}", ${p.caseValue});
</#if>
				<#else>
					org.yuanheng.cookcc.ASTListNode yyAst = (org.yuanheng.cookcc.ASTListNode)yyGetValue (1);
					for (int yyI = 1; yyI < ${p.termCount}; ++yyI)
					{
						yyAst.add (yyGetValue (yyI + 1));
					}
<#if positions>
<@cc_astPosition/>
</#if>
					_yyValue = yyAst;
				</#if>
					break;
				}
<#elseif i.type == '+'>
				// internally generated list rule
				case ${p.caseValue}:	// ${i.rule} : ${cc_terms (p.terms)}
				{
				<#if index == 0>
					org.yuanheng.cookcc.ASTListNode yyAst = new org.yuanheng.cookcc.ASTListNode (${i.symbol}, "${i.rule}", ${p.caseValue});
					<#if p.termCount == 1>
					yyAst.add (yyGetValue (1));
					<#else>
					for (int yyI = 0; yyI < ${p.termCount}; ++yyI)
					{
						yyAst.add (yyGetValue (yyI + 1));
					}
					</#if>
				<#else>
					org.yuanheng.cookcc.ASTListNode yyAst = (org.yuanheng.cookcc.ASTListNode)yyGetValue (1);
					for (int yyI = 1; yyI < ${p.termCount}; ++yyI)
					{
						yyAst.add (yyGetValue (yyI + 1));
					}
				</#if>
<#if positions>
<@cc_astPosition/>
</#if>
					_yyValue = yyAst;
					break;
				}
<#elseif i.type == '|'>
				// internally generated or rule
				case ${p.caseValue}:	// ${i.rule} : ${cc_terms (p.terms)}
				{
					<#if p.termCount == 1>
					_yyValue = yyGetValue (1);
					<#else>
					org.yuanheng.cookcc.ASTNode yyAst = new org.yuanheng.cookcc.ASTNode (${i.symbol}, "${i.rule}", ${p.caseValue});
					for (int yyI = 0; yyI < ${p.termCount}; ++yyI)
					{
						yyAst.add (yyGetValue (yyI + 1));
					}
<#if positions>
<@cc_astPosition/>
</#if>
					_yyValue = yyAst;
					</#if>
					break;
				}
</#if>
</#macro>
<#-- local variables for the parser tables -->
<#-- the actions of the lexer.  "single" cases have one label each, see LexerActions -->
<#macro cc_lexerCase i p indent single>
${indent}case ${p.caseValue}:	// ${cc_comment (p.pattern)}
<#if single>
${indent}if (true)
</#if>
${indent}{
<#if !i.internal>
	<#if p.trailWholeChars>
${indent}	// the length is in characters, which can be one or two chars each
${indent}	_yyMatchStart = Character.offsetByCodePoints (_yyBuffer, _yyTextStart, _yyLength, <#if (p.trailContext % 2) == 1>_yyTextStart, <#else>_yyMatchStart, -</#if>${p.trailLength});
${indent}	_yyLength = _yyMatchStart - _yyTextStart;
	<#elseif p.trailHead??>
${indent}	_yyLength = yyTrailSplit ("${p.trailHead?j_string}", "${p.trailTail?j_string}");
${indent}	_yyMatchStart = _yyTextStart + _yyLength;
	<#elseif p.trailContext != 0 && p.trailContext != 3>
		<#if (p.trailContext % 2) == 1>
${indent}	_yyLength = ${p.trailLength};
${indent}	_yyMatchStart = _yyTextStart + ${p.trailLength};
		<#else>
${indent}	_yyLength -= ${p.trailLength};
${indent}	_yyMatchStart -= ${p.trailLength};
		</#if>
	</#if>
</#if>
<#if (lexer.bol || lexer.lineMode) && (p.newLine || p.trailContext != 0)>
${indent}	yyCheckNewLine ();
</#if>
<#if lexer.position && p.newLine>
${indent}	m_yyTokenNewLine = true;
</#if>
<#if i.internal>
	<#if p.pattern == "<<EOF>>">
${indent}	return 0;			// default EOF action
	<#else>
${indent}	echo ();			// default character action
	</#if>
<#else>
	<#if p.groups?has_content>
${indent}	m_yyGroupCase = ${p.caseValue};
${indent}	m_yyGroupLength = _yyLength;
	</#if>
${indent}	${i.action}
</#if>
${indent}}
<#if single>
${indent}break;
<#else>
${indent}case ${p.caseValue + lexer.caseCount + 1}: break;
</#if>
</#macro>

<#-- the actions in yyLex (), and the calls of the methods with the others -->
<#macro cc_lexerActions indent>
<#list lexerActions.inline as c>
<@cc_lexerCase i=c.rule p=c.pattern indent=indent single=lexerActions.divided/>
</#list>
${indent}default:
<#if lexerActions.divided>
${indent}{
${indent}	// The other actions are in methods of their own, since HotSpot
${indent}	// does not compile a method that is too large.
${indent}	int yyCase = yyAccept[yyMatchedState];
${indent}	int yyResult;
	<#list lexerActions.groups as g>
		<#if g_has_next>
${indent}	<#if g_index != 0>else </#if>if (yyCase <= ${g.last})
		<#elseif g_index != 0>
${indent}	else
		</#if>
${indent}	{
${indent}		yyResult = yyLexActions${g_index + 1} (yyCase);
${indent}	}
	</#list>
${indent}	if (!m_yyNoToken)
${indent}	{
${indent}		return yyResult;
${indent}	}
${indent}	m_yyNoToken = false;
${indent}}
<#else>
${indent}	throw new IOException ("Internal error in ${ccclass} lexer.");
</#if>
</#macro>

<#macro cc_parserTables>
<#if parserPremul>
		${parserType}[] yyNext = YYParserTables.s_yyNext;
<#else>
		char[] yyNext = YYParserTables.s_yyNext;
		char[] yyCheck = YYParserTables.s_yyCheck;
		char[] yyBase = YYParserTables.s_yyBase;
	<#if parser.dfa.default?has_content>
		char[] yyDefault = YYParserTables.s_yyDefaults;
	</#if>
	<#if parser.dfa.meta?has_content>
		char[] yyMeta = YYParserTables.s_yyMeta;
	</#if>
		char[] yyGotoDefault = YYParserTables.s_yyGotoDefault;
</#if>
</#macro>
<#-- parser action from yyFromState on yyCh into yyToState -->
<#macro cc_parserAction>
<#if parserPremul>
			yyToState = yyNext[yyFromState + yyCh];
<#else>
	<#if !parser.dfa.default?has_content>
			if (yyCheck[yyCh + yyBase[yyFromState]] == yyFromState)
				yyToState = (short)yyNext[yyCh + yyBase[yyFromState]];
			else
				yyToState = 0;
	<#elseif !parser.dfa.meta?has_content>
			int yySymbol = yyCh;
			yyToState = yyFromState;
			while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
			{
				yyToState = yyDefault[yyToState];
				if (yyToState >= ${parser.dfa.size})
					yySymbol = 0;
			}
			yyToState = (short)yyNext[yySymbol + yyBase[yyToState]];
	<#else>
			int yySymbol = yyCh;
			yyToState = yyFromState;
			while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
			{
				yyToState = yyDefault[yyToState];
				if (yyToState >= ${parser.dfa.size})
					yySymbol = yyMeta[yySymbol];
			}
			yyToState = (short)yyNext[yySymbol + yyBase[yyToState]];
	</#if>
</#if>
</#macro>
<#macro cc_add n><#if n gt 0> + ${n}<#elseif n lt 0> - ${-n}</#if></#macro>
<#-- parser transition from yyFromState on the left side of yyRuleState into yyToState -->
<#macro cc_parserGoto>
<#if parserPremul>
				yyToState = yyNext[yyFromState + yyLhs[yyRuleState]];
<#else>
				// the row of the symbol on the left side
				int yyLeft = yyLhs[yyRuleState]<@cc_add parser.dfa.baseAdd - parser.dfa.usedTerminalCount/>;
				int yyPos = yyBase[yyLeft] + yyFromState;
				yyToState = yyCheck[yyPos] == yyLeft ? yyNext[yyPos] : yyGotoDefault[yyLeft - ${parser.dfa.baseAdd}];
</#if>
</#macro>
<#-- lexer DFA transition from state on ch into yyToState; mask applies & 0xff for byte input -->
<#macro cc_transition indent state ch mask>
<#if premul && lexer.table == "full">
${indent}yyToState = yyNext[${state} + 1 + (${ch}<#if mask && !unicode> & 0xff</#if>)];
<#elseif premul>
${indent}yyToState = yyNext[${state} + yyEcs[${ch}<#if mask && !unicode> & 0xff</#if>]];
<#else>
${indent}yySymbol = yyEcs[${ch}<#if mask && !unicode> & 0xff</#if>];
	<#if !lexer.dfa.default?has_content>
${indent}if (yyCheck[yySymbol + yyBase[${state}]] == ${state})
${indent}	yyToState = yyNext[yySymbol + yyBase[${state}]];
${indent}else
${indent}	yyToState = 0;
	<#elseif !lexer.dfa.meta?has_content>
${indent}yyToState = ${state};
${indent}while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
${indent}{
${indent}	yyToState = yyDefault[yyToState];
${indent}	if (yyToState >= ${lexer.dfa.size})
${indent}		yySymbol = 0;
${indent}}
${indent}yyToState = yyNext[yySymbol + yyBase[yyToState]];
	<#else>
${indent}yyToState = ${state};
${indent}while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
${indent}{
${indent}	yyToState = yyDefault[yyToState];
${indent}	if (yyToState >= ${lexer.dfa.size})
${indent}		yySymbol = yyMeta[yySymbol];
${indent}}
${indent}yyToState = yyNext[yySymbol + yyBase[yyToState]];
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
	 * JaCoCo skip it.  Its retention is CLASS, the default.
	 */
	@interface ${generateddecl}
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
	private final static class YYLexerTables
	{
<#if !premul>
<@longintarray lexer.accept/>
		private final static char[] s_yyAccept = <@intarray lexer.accept/>;
</#if>
<#if lexer.eob>
<@longintarray lexer.nul/>
		// transitions on a \0 in the input, since in the DFA tables \0 leads
		// from every state to the end-of-buffer state
		private final static char[] s_yyNul = <@intarray lexer.nul/>;
</#if>
<#if premul && lexer.table == "ecs">
<@ecsTable lexer.premulEcs lexer.premulEcsRuns!/>
<#elseif lexer.table == "compressed">
<@ecsTable lexer.ecs lexer.ecsRuns!/>
</#if>
<#if premul>
<@longintarray lexer.premulTable/>
		// each row is ${premulWidth} wide: the accept value, then the transitions
		private final static ${premulType}[] s_yyNext = premul (<@intarray lexer.premulTable/>);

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
		private final static char[] s_yyBase = <@intarray lexer.dfa.base/>;
		private final static char[] s_yyNext = <@intarray lexer.dfa.next/>;
		private final static char[] s_yyCheck = <@intarray lexer.dfa.check/>;
	<#if lexer.dfa.default?has_content>
<@longintarray lexer.dfa.default/>
		private final static char[] s_yyDefaults = <@intarray lexer.dfa.default/>;
	</#if>
	<#if lexer.dfa.meta?has_content>
<@longintarray lexer.dfa.meta/>
		private final static char[] s_yyMeta = <@intarray lexer.dfa.meta/>;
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

		YYPosition copy ()
		{
			YYPosition position = new YYPosition (null);
			position.set (this);
			return position;
		}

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
	private final static class YYParserTables
	{
		private final static char[] s_yyRule = <@intarray parser.rules/>;
		private final static char[] s_yyEcs = <@intarray parser.ecs/>;
<#if parserPremul>
<@longintarray parser.premulTable/>
		// each row is ${parserWidth} wide: the tokens, then the left sides of the rules
		private final static ${parserType}[] s_yyNext = premul (<@intarray parser.premulTable/>);

		// multiply the states in the table by the row width, so that each state
		// is stored as its row offset.  A negative value is a rule to reduce.
		private static ${parserType}[] premul (char[] table)
		{
			${parserType}[] next = new ${parserType}[table.length];
			for (int i = 0; i < table.length; ++i)
			{
				short value = (short)table[i];
				next[i] = <#if parserType == "short">(short)(value > 0 ? value * ${parserWidth} : value)<#else>value > 0 ? value * ${parserWidth} : value</#if>;
			}
			return next;
		}

<#else>
		private final static char[] s_yyBase = <@intarray parser.dfa.base/>;
		private final static char[] s_yyNext = <@intarray parser.dfa.next/>;
		private final static char[] s_yyCheck = <@intarray parser.dfa.check/>;
		<#if parser.dfa.default?has_content>
		private final static char[] s_yyDefaults = <@intarray parser.dfa.default/>;
		</#if>
		<#if parser.dfa.meta?has_content>
		private final static char[] s_yyMeta = <@intarray parser.dfa.meta/>;
		</#if>
		private final static char[] s_yyGotoDefault = <@intarray parser.dfa.gotoDefault/>;
</#if>
		private final static char[] s_yyLhs = <@intarray parser.lhs/>;
<#if actions.passed??>
		// 1 for a rule with one symbol that passes its value<#if actions.passingNull>, 2 for one without a value</#if>
		private final static char[] s_yyPass = <@intarray actions.passed/>;
</#if>
	}

<#if generated?has_content>
	${generated}
</#if>
	private final static class YYParserSymbols
	{
		private final static String[] s_yySymbols =
		{
			<#list parser.symbols as s><#if s_index &gt; 0>,</#if>"${s}"</#list>
		};
	<#if debug>
		private final static char[] s_yyReverseECS = <@intarray parser.reverse/>;
	</#if>
	}

<#if generated?has_content>
	${generated}
</#if>
<#if parser.recovery>
	protected final static class YYParserState	// a token that the error recovery works on
	{
		public int token;	// the token type
		public Object value;	// the value associated with the token
		boolean reserved;	// a token of the input with a value that the parser uses itself
<#if parser.captureList>
		ArrayList<Object[]>	captureList;	// for storing captured terminals
</#if>
<#if positions>
		// where the token starts and ends.  Both are the same object if the
		// token is an error token that covers nothing.
		YYPosition start;
		YYPosition end;
</#if>

		YYParserState (int token, Object value)
		{
			this.token = token;
			this.value = value;
		}
<#if positions>

		// Makes the error token, which starts and ends at the same place or
		// before or after another symbol, cover the text of that symbol too.
		void cover (YYPosition symbolStart, YYPosition symbolEnd, boolean before)
		{
			if (symbolStart == symbolEnd)
			{
				return;
			}
			if (start == end)
			{
				start = symbolStart;
				end = symbolEnd;
			}
			else if (before)
			{
				start = symbolStart;
			}
			else
			{
				end = symbolEnd;
			}
		}
</#if>
	}

</#if>
<#if parser.captureList>
	// for storing integer objects (so we do not create too many objects)
	private Integer[] _yySymbolArray;
</#if>
	// The stack of the parser.  Each entry has a state, a symbol, which is a token
	// or the negative number of a rule, and a value.
	private int[] m_yyStates = new int[128];
	private int[] m_yySymbols = new int[128];
	private Object[] m_yyValues = new Object[128];
<#if parser.captureList>
	// the captured terminals of each entry
	@SuppressWarnings ("unchecked")
	private ArrayList<Object[]>[] m_yyCaptures = (ArrayList<Object[]>[])new ArrayList<?>[128];
</#if>
<#if positions>
	// where each entry starts and ends.  Both are the same object if the symbol
	// is a rule that matched nothing.
	private YYPosition[] m_yyStarts = new YYPosition[128];
	private YYPosition[] m_yyEnds = new YYPosition[128];
</#if>
	// the last entry of the stack, or -1
	private int m_yyTop = -1;

	// the token that the parser has read, but not shifted, if m_yyHasToken is true
	private boolean m_yyHasToken;
	private int m_yyToken;
	private char m_yyTokenGroup;	// the column of the token in the parser table
	private Object m_yyTokenValue;
<#if parser.captureList>
	// the captured tokens before it, also while it is not read yet
	private ArrayList<Object[]> m_yyTokenCaptures;
</#if>
<#if positions>
	private YYPosition m_yyTokenStart;
	private YYPosition m_yyTokenEnd;
</#if>
<#if parser.recovery>
	// The lookahead stack of the error recovery.  A token that is an error moves
	// here, and the error token goes on top of it.
	private final ArrayList<YYParserState> m_yyLookaheads = new ArrayList<YYParserState> ();
</#if>

<#if parser.recovery>
	// flag that indicates error
	private boolean _yyInError;
	// the token that the last error token was shifted for, the smallest top of the
	// stack when that was done, and the states it was done in since then
	private YYParserState m_yyFailedToken;
	private int m_yyFailedTop;
	private final ArrayList<Integer> m_yyFailedStates = new ArrayList<Integer> ();
<#if parser.parseError>
	// the last token that yyParseError () printed a message for
	private YYParserState m_yyErrorToken;
</#if>
</#if>
	// internal track of the argument start
	private int _yyArgStart;
<#if positions>
	// where the rule being reduced starts and ends
	private YYPosition m_yyRuleStart;
	private YYPosition m_yyRuleEnd;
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
	private int m_yyGroupCase;
	// the token length when it was matched, which yyLess () does not change
	private int m_yyGroupLength;
</#if>
<#if lexer.trailSplits>
	// the places where the text of a rule with variable trailing context can end
	private boolean[] m_yyTrailEnds = new boolean[0];
</#if>

<#if lexer.yywrap>
	// while more input is read for a token: the number of inputs below the one
	// with the text matched so far, -1 if yyWrap () dropped the text, or -2 if
	// no token is being matched
	private int m_yyMatchInput = -2;
	// the length of that text
	private int m_yyMatchLength;
	// whether yyWrap () took that text from the start of the buffer, so that the
	// token is matched from there again, in the state that yyWrap () set
	private boolean m_yyMatchAgain;
	<#if lexer.bol>
	// whether the text is there, but setBOL () in yyWrap () was for it, so that
	// the token is matched again, in the state that it began in
	private boolean m_yyMatchBOL;
	</#if>
</#if>
	private Stack<Integer> _yyLexerStack;
	private Stack<Object[]> _yyInputStack;
<#if lexer.position>

	// where the current token starts
	private final YYPosition m_yyStart = new YYPosition (null);
	// where the current token ends.  The next one starts there too, unless
	// m_yyNextInput has another place for it.  It is out of date while
	// m_yyTokenOpen is true.
	private final YYPosition m_yyEnd = new YYPosition (null);
	// the inputs that start within the buffered characters, or null
	private YYPosition m_yyNextInput;
	// whether the action may still change the length of the current token
	private boolean m_yyTokenOpen;
	// whether the pattern of the current token can match a '\n'
	private boolean m_yyTokenNewLine;
</#if>

<#if lexer.bol>
	// we need to track beginning of line (BOL) status
	private boolean _yyIsNextBOL = true;
	private boolean _yyBOL = true;
	// whether setBOL () was called since the current token was matched
	private boolean m_yyBOLSet;
	// whether setBOL () was called, so that a call from yyWrap () is noticed
	private boolean m_yyBOLCalled;
	<#if lexer.yywrap>
	// the setBOL () calls in yyWrap (): the index in _yyBuffer of the first
	// character after the switch, which can come after characters that are still
	// to be matched, and the value for the token that starts there
	private final java.util.TreeMap<Integer, Boolean> m_yyWrapBOLs = new java.util.TreeMap<Integer, Boolean> ();
	// while yyWrap () runs: the one for the end of the buffer, from an input that
	// ended there before, or null, and its place
	private Boolean m_yyEndBOL;
	private int m_yyEndPlace;
	</#if>
</#if>
<#if lexer.lineMode>
	private int _yyLineNumber = 1;
	// the number of '\n' at the end of the current token, or dropped by
	// yyResetBuffer () after it.  They are counted when the next token starts.
	private int m_yyNewLines;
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
		// the text of the current token stays in the buffer, so yyLess () can
		// still change where it ends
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
		position.set (m_yyEnd);
		position.next = m_yyNextInput;
		states[2] = position;
		// m_yyEnd stays the end of the current token; the next one starts in
		// the new input
		m_yyNextInput = new YYPosition (name);
</#if>

<#if lexer.bol && lexer.yywrap>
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
<#if lexer.yywrap>
		if (m_yyMatchInput > _yyInputStack.size ())
		{
			// the text matched so far comes before that of the old input
			m_yyMatchInput = _yyInputStack.size ();
		}
</#if>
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
		// the text of the current token stays in the buffer, so yyLess () can
		// still change where it ends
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
		position.set (m_yyEnd);
		position.next = m_yyNextInput;
		states[2] = position;
		// m_yyEnd stays the end of the current token; the next one starts in
		// the new input
		m_yyNextInput = new YYPosition (name);
</#if>

<#if lexer.bol && lexer.yywrap>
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
<#if lexer.yywrap>
		if (m_yyMatchInput > _yyInputStack.size ())
		{
			// the text matched so far comes before that of the old input
			m_yyMatchInput = _yyInputStack.size ();
		}
</#if>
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
		return m_yyStart.line;
	}

	/**
	 * Obtain the column that the current token starts at.  The first column of
	 * each line is 1, and each <#if unicode>char<#else>byte</#if>, including a tab, is one column.
	 *
	 * @return	the column of the first character of the current token.
	 */
	public int yyColumn ()
	{
		return m_yyStart.column;
	}

	/**
	 * Obtain the offset of the current token: the number of <#if unicode>chars<#else>bytes</#if> before it
	 * in its input.
	 *
	 * @return	the offset of the first character of the current token.
	 */
	public int yyOffset ()
	{
		return m_yyStart.offset;
	}

	/**
	 * Obtain the line right after the last character of the current token.
	 *
	 * @return	the line on which the current token ends.
	 */
	public int yyEndLine ()
	{
		yyFindEnd ();
		return m_yyEnd.line;
	}

	/**
	 * Obtain the column right after the last character of the current token.
	 *
	 * @return	the column after the current token.
	 */
	public int yyEndColumn ()
	{
		yyFindEnd ();
		return m_yyEnd.column;
	}

	/**
	 * Obtain the offset right after the last character of the current token.
	 *
	 * @return	the offset after the current token.
	 */
	public int yyEndOffset ()
	{
		yyFindEnd ();
		return m_yyEnd.offset;
	}

	/**
	 * Obtain the name of the input that the current token starts in.
	 *
	 * @return	the name given to setInput () or yyPushInput (), or null if
	 *			there was none.
	 */
	public String yyInputName ()
	{
		return m_yyStart.name;
	}

	// Computes m_yyEnd from the text of the current token.
	private void yyFindEnd ()
	{
		if (m_yyTokenOpen)
		{
			m_yyEnd.set (m_yyStart);
			yyAdvance (_yyTextStart, _yyMatchStart, m_yyTokenNewLine);
		}
	}

	// Starts the next token where the last one ended, or at an input that
	// starts there.
	private void yyStartToken ()
	{
		while (m_yyNextInput != null && m_yyNextInput.distance == 0)
		{
			m_yyEnd.set (m_yyNextInput);
			m_yyNextInput = m_yyNextInput.next;
		}
		m_yyStart.set (m_yyEnd);
	}

<#if positions>
	// Where the next token starts.
	private YYPosition yyNextStart ()
	{
		yyEndToken ();
		YYPosition position = m_yyEnd;
		for (YYPosition input = m_yyNextInput; input != null && input.distance == 0; input = input.next)
		{
			position = input;
		}
		return position.copy ();
	}

</#if>
	// Computes m_yyEnd for the last time.  Called before the buffer changes and
	// before the next token.
	private void yyEndToken ()
	{
		if (m_yyTokenOpen)
		{
			yyFindEnd ();
			m_yyTokenOpen = false;
			yyEnterInputs (_yyMatchStart - _yyTextStart);
		}
	}

	// Moves m_yyEnd over the characters from start to end in the buffer.
	private void yyAdvance (int start, int end, boolean newLine)
	{
		int inputStart = start;
		for (YYPosition input = m_yyNextInput; input != null; input = input.next)
		{
			inputStart += input.distance;
			if (inputStart >= end)
			{
				break;
			}
			// the characters from here on are from another input
			m_yyEnd.set (input);
			start = inputStart;
			newLine = true;
		}
		m_yyEnd.offset += end - start;
		if (newLine)
		{
			<#if unicode>char<#else>byte</#if>[] buffer = _yyBuffer;
			for (int i = start; i < end; ++i)
			{
				if (buffer[i] == '\n')
				{
					++m_yyEnd.line;
					m_yyEnd.column = 1;
					start = i + 1;
				}
			}
		}
		m_yyEnd.column += end - start;
	}

	// Removes the inputs that start within the next length characters, which
	// yyAdvance () went over.  One that starts right after them stays, with
	// distance 0, for yyStartToken ().
	private void yyEnterInputs (int length)
	{
		while (m_yyNextInput != null && m_yyNextInput.distance < length)
		{
			length -= m_yyNextInput.distance;
			m_yyNextInput = m_yyNextInput.next;
		}
		if (m_yyNextInput != null)
		{
			m_yyNextInput.distance -= length;
		}
	}

	// Continues at the position after the characters that are still in the buffer.
	private void yyAddInput (YYPosition position)
	{
		// the distances count from the start of the current token while its end
		// can still change
		int distance = _yyBufferEnd - (m_yyTokenOpen ? _yyTextStart : _yyMatchStart);
		YYPosition last = null;
		for (YYPosition input = m_yyNextInput; input != null; input = input.next)
		{
			distance -= input.distance;
			last = input;
		}
		position.distance = distance;
		if (last == null)
		{
			m_yyNextInput = position;
		}
		else
		{
			last.next = position;
		}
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
		m_yyBOLCalled = true;
		m_yyBOLSet = true;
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
		switch (m_yyGroupCase)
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
		return Character.offsetByCodePoints (_yyBuffer, _yyTextStart, m_yyGroupLength, _yyTextStart + pos, n) - _yyTextStart;
	}

	</#if>
	<#if lexer.groupScans>
	// finds the first character in ranges, which has the first and the last
	// character of each range, or the end of the token
	private int yyGroupScan (int pos, String ranges)
	{
		for (; pos < m_yyGroupLength; ++pos)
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
		if (m_yyTrailEnds.length <= length)
		{
			m_yyTrailEnds = new boolean[length + 1];
		}
		boolean[] ends = m_yyTrailEnds;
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
<#if !unicode>
	 * <p>
	 * The bytes are written as they were read, whatever their encoding is.
</#if>
	 */
	public void echo ()
	{
<#if unicode>
		String text = yyText ();
		if (text != null)
		{
			System.out.print (text);
		}
<#else>
		if (_yyMatchStart > _yyTextStart)
		{
			System.out.write (_yyBuffer, _yyTextStart, _yyMatchStart - _yyTextStart);
		}
</#if>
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
		if (!m_yyBOLSet)
		{
			// after an empty token, the next one is at the same place
			_yyIsNextBOL = _yyLength > 0 ? newLine : _yyBOL;
		}
	</#if>
	<#if lexer.lineMode>
		m_yyNewLines = newLine ? 1 : 0;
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
	</#if>
		return readSize >= 0;
	}

<#if lexer.yywrap>
	// Reads more input for the token that is being matched, and sets
	// m_yyMatchAgain<#if lexer.bol> and m_yyMatchBOL</#if>.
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
<#if lexer.bol>
			// the text can be back after an input without tokens, which the
			// setBOL () call was for
			m_yyMatchBOL = !m_yyMatchAgain && m_yyMatchLength > 0 && !m_yyWrapBOLs.isEmpty () && m_yyWrapBOLs.firstKey () <= _yyMatchStart;
</#if>
		}
	}

<#if lexer.bol || lexer.lineMode>
	// Applies what yyWrap () did to a token that starts after it.
	private void yyStartAfterWrap ()
	{
	<#if lexer.bol>
		java.util.Map.Entry<Integer, Boolean> wrapBOL = yyReachWrapBOL ();
		if (wrapBOL != null)
		{
			// _yyIsNextBOL is for when reading more input throws an exception
			// and yyLex () is called again
			_yyBOL = wrapBOL.getValue ();
			_yyIsNextBOL = _yyBOL;
		}
	</#if>
	<#if lexer.lineMode>
		// the lines that it dropped
		_yyLineNumber += m_yyNewLines;
		m_yyNewLines = 0;
	</#if>
	}

</#if>
	// Calls yyWrap ().  A setBOL () call in it is for the first token after the
	// switch, which may come after the token that is being matched and others.
	private boolean yyCallWrap () throws IOException
	{
<#if lexer.bol>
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

</#if>
</#if>
	/**
	 * Reset the internal buffer.
	 */
	public void yyResetBuffer ()
	{
<#if lexer.yywrap>
		if (m_yyMatchInput == yyInputStackSize ())
		{
			m_yyMatchInput = -1;
	<#if lexer.bol>
			if (m_yyEndPlace > 0)
			{
				m_yyEndBOL = null;
			}
	</#if>
		}
</#if>
<#if lexer.lineMode>
		for (int i = _yyMatchStart; i < _yyBufferEnd; ++i)
		{
			if (_yyBuffer[i] == '\n')
			{
				++m_yyNewLines;
			}
		}
</#if>
<#if lexer.position>
		// the characters dropped are not a part of the current token, but the
		// next one starts after them
		yyEndToken ();
		YYPosition end = m_yyEnd.copy ();
		yyAdvance (_yyMatchStart, _yyBufferEnd, true);
		yyEnterInputs (_yyBufferEnd - _yyMatchStart);
		YYPosition start = m_yyEnd.copy ();
		start.next = m_yyNextInput;
		m_yyNextInput = start;
		m_yyEnd.set (end);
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

</#if>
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
		m_yyTop = -1;
		m_yyHasToken = false;
		m_yyTokenValue = null;
		// let go of the values
		for (int i = 0; i < m_yyValues.length; ++i)
		{
			m_yyValues[i] = null;
<#if parser.captureList>
			m_yyCaptures[i] = null;
</#if>
<#if positions>
			m_yyStarts[i] = null;
			m_yyEnds[i] = null;
</#if>
		}
<#if parser.captureList>
		m_yyTokenCaptures = null;
</#if>
<#if positions>
		m_yyTokenStart = null;
		m_yyTokenEnd = null;
</#if>
<#if parser.recovery>
		m_yyLookaheads.clear ();
</#if>
		_yyArgStart = 0;
		_yyValue = null;
<#if parser.recovery>
		_yyInError = false;
		m_yyFailedToken = null;
</#if>
</#if>

<#if lexer?has_content>
		// reset lexer state
<#if lexer.yywrap>
		if (m_yyMatchInput >= 0)
		{
			m_yyMatchInput = -1;
		}
</#if>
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
		m_yyGroupCase = 0;
</#if>

		if (_yyLexerStack != null)
			_yyLexerStack.clear ();
		if (_yyInputStack != null)
			_yyInputStack.clear ();

<#if lexer.position>
		// the buffer is empty, so the current input is the last one set
		String name = m_yyEnd.name;
		for (YYPosition input = m_yyNextInput; input != null; input = input.next)
		{
			name = input.name;
		}
		m_yyStart.set (new YYPosition (name));
		m_yyEnd.set (m_yyStart);
		m_yyNextInput = null;
		m_yyTokenOpen = false;

</#if>
<#if lexer.bol>
		_yyIsNextBOL = true;
		_yyBOL = true;
		m_yyBOLSet = false;
	<#if lexer.yywrap>
		// in yyWrap (), this replaces an earlier setBOL () call
		m_yyBOLCalled = true;
	</#if>
	<#if lexer.yywrap>
		m_yyWrapBOLs.clear ();
	</#if>
</#if>
<#if lexer.lineMode>
		_yyLineNumber = 1;
		m_yyNewLines = 0;
</#if>
</#if>
	}
<#if lexer?has_content>

<#if lexer.eob>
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
<#if lexer.yywrap>
	 * @param	baseState
	 *			the lexer state of the token.
</#if>
	 * @param	atEof
	 *			whether the input is already at its end.
	 * @return	the length of the match.  The final state is in m_yySlowState.
	 * @throws	IOException
	 *			in case of I/O error.
	 */
	private int yyLexSlow (int startState, <#if lexer.yywrap>int baseState, </#if>boolean atEof) throws IOException
	{
<#if lexer.table == "ecs" || lexer.table == "compressed">
		char[] yyEcs = YYLexerTables.s_yyEcs;
</#if>
<#if premul>
		${premulType}[] yyNext = YYLexerTables.s_yyNext;
<#elseif lexer.table="compressed">
		char[] yyNext = YYLexerTables.s_yyNext;
		char[] yyCheck = YYLexerTables.s_yyCheck;
	<#if lexer.dfa.base?has_content>
		char[] yyBase = YYLexerTables.s_yyBase;
	</#if>
	<#if lexer.dfa.default?has_content>
		char[] yyDefault = YYLexerTables.s_yyDefaults;
	</#if>
	<#if lexer.dfa.meta?has_content>
		char[] yyMeta = YYLexerTables.s_yyMeta;
	</#if>
		int yySymbol;
</#if>
<#if premul>
		// column 0 of each row is the accept value
		${premulType}[] yyAccept = yyNext;
<#else>
		char[] yyAccept = YYLexerTables.s_yyAccept;
</#if>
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
<#if lexer.yywrap>
				boolean refresh = false;
				if (!atEof)
				{
					refresh = yyReadMore ();
					if (m_yyMatchAgain)
					{
						lookPos = 0;
						baseState = _yyBaseState;
					}
	<#if lexer.bol>
					else if (m_yyMatchBOL)
					{
						lookPos = 0;
						// without more input, match what is in the buffer
						atEof = !refresh;
						refresh = true;
					}
	</#if>
					if (lookPos == 0)
					{
						// match from the start
						matchedLength = 0;
						yyBackupMatchedLength = 0;
	<#if lexer.bol || lexer.lineMode>
						yyStartAfterWrap ();
	</#if>
	<#if lexer.bolStates>
						yyMatchedState = <@cc_state "baseState + (_yyBOL ? 1 : 0)"/>;
	<#else>
						yyMatchedState = <@cc_state "baseState"/>;
	</#if>
						yyBackupMatchedState = yyMatchedState;
					}
				}
				if (refresh)
<#else>
				if (!atEof && yyRefreshBuffer ())
</#if>
				{
					lookahead = _yyMatchStart + lookPos;
					continue;
				}
				atEof = true;
				lookahead = _yyMatchStart + lookPos;

				// <<EOF>>
<@cc_transition indent="\t\t\t\t" state="yyMatchedState" ch=lexer.eof?c mask=false/>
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

			int ch = _yyBuffer[lookahead]<#if !unicode> & 0xff</#if>;
			if (ch == 0)
			{
				// a \0 in the input
				yyToState = <@cc_state "yyNul[" + "yyMatchedState" + (premul?then(" / " + premulWidth, "")) + "]"/>;
			}
			else
			{
<@cc_transition indent="\t\t\t\t" state="yyMatchedState" ch="ch" mask=false/>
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
<#if lexer.lineMode>
			if (ch == '\n')
			{
				yyMatchedState = yyBackupMatchedState;
				matchedLength = yyBackupMatchedLength;
				break;
			}
</#if>
		}
		m_yySlowState = yyMatchedState;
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
		char[] yyEcs = YYLexerTables.s_yyEcs;
</#if>
<#if premul>
		${premulType}[] yyNext = YYLexerTables.s_yyNext;
<#elseif lexer.table="compressed">
		char[] yyNext = YYLexerTables.s_yyNext;
		char[] yyCheck = YYLexerTables.s_yyCheck;
	<#if lexer.dfa.base?has_content>
		char[] yyBase = YYLexerTables.s_yyBase;
	</#if>
	<#if lexer.dfa.default?has_content>
		char[] yyDefault = YYLexerTables.s_yyDefaults;
	</#if>
	<#if lexer.dfa.meta?has_content>
		char[] yyMeta = YYLexerTables.s_yyMeta;
	</#if>
</#if>
<#if premul>
		// column 0 of each row is the accept value
		${premulType}[] yyAccept = yyNext;
<#else>
		char[] yyAccept = YYLexerTables.s_yyAccept;
</#if>

		if (_yyBuffer == null)
		{
			// the two end-of-buffer sentinels are already in place
			_yyBuffer = new <#if unicode>char<#else>byte</#if>[_yyBufferSize + 2];
		}
<#if lexer.table == "compressed">
		int yySymbol;
</#if>

		yyToken:
		while (true)
		{
<#if lexer.position>
			// done here since the action of the last token may have used return or continue
			yyEndToken ();

</#if>
			// read _yyBuffer on each token since an action may replace it,
			// such as yyPopInput () when the restored characters do not fit
			<#if unicode>char<#else>byte</#if>[] yyBuffer = _yyBuffer;

<#if lexer.lineMode>
			if (m_yyNewLines > 0)		// faster than a write for each token
			{
				_yyLineNumber += m_yyNewLines;
				m_yyNewLines = 0;
			}
</#if>

			// initiate variables necessary for lookup
<#if lexer.bol>
	<#if lexer.yywrap>
			// An input ends after a token that ends there, so yyWrap () decides.
			// For a token that goes on after it, a setBOL () call in the action does.
			java.util.Map.Entry<Integer, Boolean> yyNextBOL = yyReachWrapBOL ();
			if (yyNextBOL != null && (!m_yyBOLSet || yyNextBOL.getKey () == _yyMatchStart))
			{
				_yyIsNextBOL = yyNextBOL.getValue ();
			}
	</#if>
			// _yyIsNextBOL stays until the token is matched, in case that reading
			// more input throws an exception and yyLex () is called again
			_yyBOL = _yyIsNextBOL;
			if (m_yyBOLSet)		// faster than a write for each token
			{
				m_yyBOLSet = false;
			}
	<#if lexer.bolStates>
			int yyStartState = <@cc_state "_yyBaseState + (_yyBOL ? 1 : 0)"/>;
	<#else>
			int yyStartState = <@cc_state "_yyBaseState"/>;
	</#if>
<#else>
			int yyStartState = <@cc_state "_yyBaseState"/>;
</#if>
			int yyMatchedState = yyStartState;
			int yyToState;

			int yyMatchedLength = 0;
			int yyLookahead = _yyMatchStart;

<#if lexer.backup>
			int yyBackupMatchedState = yyMatchedState;
			int yyBackupMatchedLength = 0;
</#if>

			// The DFA lookup.  There is no end-of-buffer check here: the
			// \0 sentinel after the last character leads to the
			// end-of-buffer state, which accepts case ${lexer.eobCase}.
			while (true)
			{
<#if lexer.lineMode>
				<#if unicode>char<#else>byte</#if> yyCh = yyBuffer[yyLookahead];
</#if>
<@cc_transition indent="\t\t\t\t" state="yyMatchedState" ch=(lexer.lineMode?then("yyCh", "yyBuffer[yyLookahead]")) mask=true/>

<#if lexer.backup>
				if (yyToState == 0)
				{
<#if debug>
					// the end-of-buffer state is not a real backup
					if (yyAccept[yyMatchedState] != ${lexer.eobCase})
					{
						debugLexerBackup (_yyBaseState, <@cc_stateNum "yyMatchedState"/>, new String (_yyBuffer, _yyMatchStart, yyMatchedLength));
					}
</#if>
					yyMatchedState = yyBackupMatchedState;
					yyMatchedLength = yyBackupMatchedLength;
					break;
				}
<#else>
				if (yyToState == 0)
					break;
</#if>

				yyMatchedState = yyToState;
				++yyLookahead;
				++yyMatchedLength;

<#if lexer.backup>
				if (yyAccept[yyMatchedState] > 0)
				{
					yyBackupMatchedState = yyToState;
					yyBackupMatchedLength = yyMatchedLength;
				}
</#if>
<#if lexer.lineMode>
				if (yyCh == '\n')
				{
<#if lexer.backup>
					yyMatchedState = yyBackupMatchedState;
					yyMatchedLength = yyBackupMatchedLength;
</#if>
					break;
				}
</#if>
			}

			yyMatch:
			while (true)
			{
				_yyTextStart = _yyMatchStart;
				_yyMatchStart += yyMatchedLength;
				_yyLength = yyMatchedLength;
<#if lexer.bol>
				// after an empty token, <<EOF>>, the next one is at the same place
				_yyIsNextBOL = yyMatchedLength == 0 && _yyBOL;
</#if>
<#if lexer.groups>
				m_yyGroupCase = 0;
</#if>

<#if debug>
				if (yyAccept[yyMatchedState] != ${lexer.eobCase})
				{
					debugLexer (_yyBaseState, <@cc_stateNum "yyMatchedState"/>, yyAccept[yyMatchedState]);
				}
</#if>

<#if lexer.position>
				yyStartToken ();
				m_yyTokenOpen = true;
				m_yyTokenNewLine = false;
</#if>
				// "continue" in an action leaves this loop, not yyMatch
				do
				switch (yyAccept[yyMatchedState])
				{
					case ${lexer.eobCase}:	// end of buffer, or a \0 in the input
					{
						// The match ends with the \0 that led to this state, so
						// take the match back.
						_yyMatchStart = _yyTextStart;

						// The usual case: the end-of-buffer sentinel.  Read more
						// input and match the token again from its start.
						boolean yyAtEnd = (_yyTextStart + yyMatchedLength - 1 == _yyBufferEnd);
<#if lexer.bol>
						// this token is still to be matched, so keep its BOL status
						_yyIsNextBOL = _yyBOL;
</#if>
<#if lexer.yywrap>
						int yyTokenState = _yyBaseState;
</#if>
<#if lexer.yywrap>
	<#if lexer.bol>
						boolean yyRead = yyAtEnd;
	</#if>
						boolean yyRefresh = yyAtEnd && yyReadMore ();
						if (yyRefresh)
<#else>
						if (yyAtEnd && yyRefreshBuffer ())
</#if>
						{
<#if lexer.yywrap>
							// A token without characters yet, or whose characters
							// yyWrap () took out of the buffer, starts in the state
							// that yyWrap () set.  Any other one keeps its state.
							if (yyMatchedLength == 1 || m_yyMatchAgain || _yyBaseState == yyTokenState)
							{
								continue yyToken;
							}
							yyAtEnd = false;
<#else>
							continue yyToken;
</#if>
						}
<#if lexer.yywrap>
						else if (yyAtEnd && (yyMatchedLength == 1 || m_yyMatchAgain))
						{
							// so does <<EOF>>
							yyTokenState = _yyBaseState;
	<#if lexer.bol || lexer.lineMode>
							yyStartAfterWrap ();
	</#if>
	<#if lexer.bolStates>
							yyStartState = <@cc_state "yyTokenState + (_yyBOL ? 1 : 0)"/>;
	<#else>
							yyStartState = <@cc_state "yyTokenState"/>;
	</#if>
						}
	<#if lexer.bol>
						if (yyRead && m_yyMatchBOL)
						{
							// the token keeps its state, but not its BOL status
							yyStartAfterWrap ();
		<#if lexer.bolStates>
							yyStartState = <@cc_state "yyTokenState + (_yyBOL ? 1 : 0)"/>;
		</#if>
						}
	</#if>
</#if>

						// The rare cases, the end of the input, a \0 in the
						// input and a token that keeps its state, are matched
						// outside of this method.
						yyMatchedLength = yyLexSlow (yyStartState, <#if lexer.yywrap>yyTokenState, </#if>yyAtEnd);
						yyMatchedState = m_yySlowState;
						continue yyMatch;
					}
<@cc_lexerActions indent="\t\t\t\t\t"/>
				}
				while (false);
				break;
			}

<#else>
<#if lexer.table == "ecs" || lexer.table == "compressed">
		char[] yyEcs = YYLexerTables.s_yyEcs;
</#if>
<#if premul>
		${premulType}[] yyNext = YYLexerTables.s_yyNext;
<#elseif lexer.table="compressed">
		char[] yyNext = YYLexerTables.s_yyNext;
		char[] yyCheck = YYLexerTables.s_yyCheck;
	<#if lexer.dfa.base?has_content>
		char[] yyBase = YYLexerTables.s_yyBase;
	</#if>
	<#if lexer.dfa.default?has_content>
		char[] yyDefault = YYLexerTables.s_yyDefaults;
	</#if>
	<#if lexer.dfa.meta?has_content>
		char[] yyMeta = YYLexerTables.s_yyMeta;
	</#if>
</#if>
<#if premul>
		// column 0 of each row is the accept value
		${premulType}[] yyAccept = yyNext;
<#else>
		char[] yyAccept = YYLexerTables.s_yyAccept;
</#if>

		while (true)
		{
<#if lexer.position>
			// done here since the action of the last token may have used return or continue
			yyEndToken ();

</#if>
			// read _yyBuffer on each token since an action may replace it,
			// such as yyPopInput () when the restored characters do not fit
			<#if unicode>char<#else>byte</#if>[] yyBuffer = _yyBuffer;

<#if lexer.lineMode>
			if (m_yyNewLines > 0)		// faster than a write for each token
			{
				_yyLineNumber += m_yyNewLines;
				m_yyNewLines = 0;
			}
</#if>

			// initiate variables necessary for lookup
<#if lexer.bol>
	<#if lexer.yywrap>
			// An input ends after a token that ends there, so yyWrap () decides.
			// For a token that goes on after it, a setBOL () call in the action does.
			java.util.Map.Entry<Integer, Boolean> yyNextBOL = yyReachWrapBOL ();
			if (yyNextBOL != null && (!m_yyBOLSet || yyNextBOL.getKey () == _yyMatchStart))
			{
				_yyIsNextBOL = yyNextBOL.getValue ();
			}
	</#if>
			// _yyIsNextBOL stays until the token is matched, in case that reading
			// more input throws an exception and yyLex () is called again
			_yyBOL = _yyIsNextBOL;
			if (m_yyBOLSet)		// faster than a write for each token
			{
				m_yyBOLSet = false;
			}
	<#if lexer.bolStates>
			int yyMatchedState = <@cc_state "_yyBaseState + (_yyBOL ? 1 : 0)"/>;
	<#else>
			int yyMatchedState = <@cc_state "_yyBaseState"/>;
	</#if>
<#else>
			int yyMatchedState = <@cc_state "_yyBaseState"/>;
</#if>

			int yyMatchedLength = 0;

			int yyInternalBufferEnd = _yyBufferEnd;
			int yyLookahead = _yyMatchStart;
<#if lexer.yywrap>
			// the state that the token began in
			int yyTokenState = _yyBaseState;
	<#if lexer.bol>
			boolean yyAtEof = false;
	</#if>
</#if>

<#if lexer.backup>
			int yyBackupMatchedState = yyMatchedState;
			int yyBackupMatchedLength = 0;
</#if>

			// the DFA lookup
			while (true)
			{
				// check buffer status
				if (yyLookahead < yyInternalBufferEnd)
				{
					// now okay to process the character
					int yyToState;
<#if lexer.lineMode>
					<#if unicode>char<#else>byte</#if> yyCh = yyBuffer[yyLookahead];
</#if>
<#if premul && lexer.table == "full">
					yyToState = yyNext[yyMatchedState + 1 + (<#if lexer.lineMode>yyCh<#else>yyBuffer[yyLookahead]</#if><#if !unicode> & 0xff</#if>)];
<#elseif premul>
					yyToState = yyNext[yyMatchedState + yyEcs[<#if lexer.lineMode>yyCh<#else>yyBuffer[yyLookahead]</#if><#if !unicode> & 0xff</#if>]];
<#elseif lexer.table == "full">
					yyToState = yyNext[yyMatchedState][<#if lexer.lineMode>yyCh<#else>yyBuffer[yyLookahead]</#if><#if !unicode> & 0xff</#if>];
<#else>
					int yySymbol = yyEcs[<#if lexer.lineMode>yyCh<#else>yyBuffer[yyLookahead]</#if><#if !unicode> & 0xff</#if>];
					yyToState = yyMatchedState;
	<#if !lexer.dfa.default?has_content>
					if (yyCheck[yySymbol + yyBase[yyMatchedState]] == yyMatchedState)
						yyToState = yyNext[yySymbol + yyBase[yyMatchedState]];
					else
						yyToState = 0;
	<#elseif !lexer.dfa.meta?has_content>
					while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
					{
						yyToState = yyDefault[yyToState];
						if (yyToState >= ${lexer.dfa.size})
							yySymbol = 0;
					}
					yyToState = yyNext[yySymbol + yyBase[yyToState]];
	<#else>
					while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
					{
						yyToState = yyDefault[yyToState];
						if (yyToState >= ${lexer.dfa.size})
							yySymbol = yyMeta[yySymbol];
					}
					yyToState = yyNext[yySymbol + yyBase[yyToState]];
	</#if>
</#if>

<#if lexer.backup>
					if (yyToState == 0)
					{
	<#if debug>
						debugLexerBackup (_yyBaseState, <@cc_stateNum "yyMatchedState"/>, new String (_yyBuffer, _yyMatchStart, yyMatchedLength));
	</#if>
						yyMatchedState = yyBackupMatchedState;
						yyMatchedLength = yyBackupMatchedLength;
						break;
					}
<#else>
					if (yyToState == 0)
						break;
</#if>

					yyMatchedState = yyToState;
					++yyLookahead;
					++yyMatchedLength;

<#if lexer.backup>
					if (yyAccept[yyMatchedState] > 0)
					{
						yyBackupMatchedState = yyToState;
						yyBackupMatchedLength = yyMatchedLength;
					}
</#if>
<#if lexer.lineMode>
					if (yyCh == '\n')
					{
	<#if lexer.backup>
						yyMatchedState = yyBackupMatchedState;
						yyMatchedLength = yyBackupMatchedLength;
	</#if>
						break;
					}
</#if>
				}
				else
				{
					int yyLookPos = yyLookahead - _yyMatchStart;
<#if lexer.yywrap>
					boolean yyRefresh = false;
	<#if lexer.bol>
					if (!yyAtEof)
	</#if>
					{
						yyRefresh = yyReadMore ();
						if (yyLookPos == 0 || m_yyMatchAgain)
						{
							// The token has no characters yet, or yyWrap () took
							// them out of the buffer, so it starts in the state
							// that yyWrap () set.
							yyLookPos = 0;
							yyTokenState = _yyBaseState;
						}
	<#if lexer.bol>
						else if (m_yyMatchBOL)
						{
							yyLookPos = 0;
							// without more input, match what is in the buffer
							yyAtEof = !yyRefresh;
							yyRefresh = true;
						}
	</#if>
						if (yyLookPos == 0)
						{
							// match from the start
							yyMatchedLength = 0;
	<#if lexer.bol || lexer.lineMode>
							yyStartAfterWrap ();
	</#if>
	<#if lexer.bolStates>
							yyMatchedState = <@cc_state "yyTokenState + (_yyBOL ? 1 : 0)"/>;
	<#else>
							yyMatchedState = <@cc_state "yyTokenState"/>;
	</#if>
	<#if lexer.backup>
							yyBackupMatchedState = yyMatchedState;
							yyBackupMatchedLength = 0;
	</#if>
						}
					}
<#else>
					boolean yyRefresh = yyRefreshBuffer ();
</#if>
					yyBuffer = _yyBuffer;
					yyInternalBufferEnd = _yyBufferEnd;
					yyLookahead = _yyMatchStart + yyLookPos;
					if (! yyRefresh)
					{
						// <<EOF>>
						int yyToState;
<#if premul && lexer.table == "full">
						yyToState = yyNext[yyMatchedState + ${lexer.eof + 1}];
<#elseif premul>
						yyToState = yyNext[yyMatchedState + yyEcs[${lexer.eof}]];
<#elseif lexer.table == "full">
						yyToState = yyNext[yyMatchedState][${lexer.eof}];
<#elseif lexer.table == "compressed">
						int yySymbol = yyEcs[${lexer.eof}];
	<#if !lexer.dfa.default?has_content>
						if (yyCheck[yySymbol + yyBase[yyMatchedState]] == yyMatchedState)
							yyToState = yyNext[yySymbol + yyBase[yyMatchedState]];
						else
							yyToState = 0;
	<#elseif !lexer.dfa.meta?has_content>
						yyToState = yyMatchedState;
						while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
						{
							yyToState = yyDefault[yyToState];
							if (yyToState >= ${lexer.dfa.size})
								yySymbol = 0;
						}
						yyToState = yyNext[yySymbol + yyBase[yyToState]];
	<#else>
						yyToState = yyMatchedState;
						while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
						{
							yyToState = yyDefault[yyToState];
							if (yyToState >= ${lexer.dfa.size})
								yySymbol = yyMeta[yySymbol];
						}
						yyToState = yyNext[yySymbol + yyBase[yyToState]];
	</#if>

</#if>
						if (yyToState != 0)
							yyMatchedState = yyToState;
<#if lexer.backup>
						else
						{
							yyMatchedState = yyBackupMatchedState;
							yyMatchedLength = yyBackupMatchedLength;
						}
</#if>
						break;
					}
				}
			}

			_yyTextStart = _yyMatchStart;
			_yyMatchStart += yyMatchedLength;
			_yyLength = yyMatchedLength;
<#if lexer.bol>
			// after an empty token, <<EOF>>, the next one is at the same place
			_yyIsNextBOL = yyMatchedLength == 0 && _yyBOL;
</#if>
<#if lexer.groups>
			m_yyGroupCase = 0;
</#if>

<#if debug>
			debugLexer (_yyBaseState, <@cc_stateNum "yyMatchedState"/>, yyAccept[yyMatchedState]);
</#if>

<#if lexer.position>
			yyStartToken ();
			m_yyTokenOpen = true;
			m_yyTokenNewLine = false;
</#if>
			switch (yyAccept[yyMatchedState])
			{
<@cc_lexerActions indent="\t\t\t\t"/>
			}

</#if>
		}
	}
<#if lexerActions.divided>

	// set by yyLexActions1 () and so on if the action did not return a token
	private boolean m_yyNoToken;
</#if>
<#list lexerActions.groups as g>

	// The actions ${g.first} to ${g.last} that are not in yyLex ().  yyLex () returns the
	// result, or goes on with the next token if m_yyNoToken is set.
	private int yyLexActions${g_index + 1} (int yyCase) throws IOException
	{
		// "continue" in an action leaves this loop
		do
		{
			switch (yyCase)
			{
	<#list g.cases as c>
<@cc_lexerCase i=c.rule p=c.pattern indent="\t\t\t\t" single=true/>
	</#list>
				default:
					throw new IOException ("Internal error in ${ccclass} lexer.");
			}
		}
		while (false);
		m_yyNoToken = true;
		return 0;
	}
</#list>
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

	<#if debug>
	protected boolean debugParser (int fromState, int toState, int reduceState, int symbol)
	{
		if (toState == 0)
			System.err.println ("parser: " + fromState + " -> " + toState + " on " + getSymbolName (symbol) + ", error");
		else if (toState < 0)
			System.err.println ("parser: " + fromState + " -> " + toState + " on " + getSymbolName (symbol) + ", reduce " + getSymbolName (YYParserSymbols.s_yyReverseECS[reduceState]));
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
		char[] yyEcs = YYParserTables.s_yyEcs;
<@cc_parserTables/>
		char[] yyRule = YYParserTables.s_yyRule;
		char[] yyLhs = YYParserTables.s_yyLhs;
<#if actions.passed??>
		char[] yyPass = YYParserTables.s_yyPass;
</#if>

		int[] yyStates = m_yyStates;
		int[] yySymbols = m_yySymbols;
		Object[] yyValues = m_yyValues;
		int yyTop = m_yyTop;

		if (yyTop < 0)
		{
<#if positions>
			m_yyStarts[0] = yyNextStart ();
			m_yyEnds[0] = m_yyStarts[0];
</#if>
			// the start state, which has no value
			yyTop = 0;
			yyStates[0] = 0;
			yySymbols[0] = 0;
			yyValues[0] = null;
<#if parser.captureList>
			m_yyCaptures[0] = null;
</#if>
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
<#if parser.recovery>
			else if (!m_yyLookaheads.isEmpty ())
			{
				yyCh = yyGetGroup (m_yyLookaheads.get (m_yyLookaheads.size () - 1));
			}
</#if>
			else
			{
<#if lexer?has_content>
				_yyValue = null;
				int yyVal = yyLex ();
<#else>
				int yyVal = yyLex ();
				_yyValue = yyValue ();
</#if>
				// a token value that the grammar does not know is unhandled (2)
				yyCh = (yyVal >= 0 && yyVal <= ${parser.maxTerminal}) ? yyEcs[yyVal] : 2;
				// so is one that the parser uses itself, such as 1 for error
				if (yyVal > 0 && yyVal <= 4)
				{
					yyCh = 2;
				}
<#if parser.ignoreList>
				if (yyCh == 3)	// Ignore List
				{
					continue;
				}
</#if>
<#if parser.captureList>
				else if (yyCh == 4)	// Capture List
				{
					// not in a local variable, since yyLex () can throw an exception
					// before the next token and yyParse () can be called again
					if (m_yyTokenCaptures == null)
					{
						m_yyTokenCaptures = new ArrayList<Object[]> ();
					}
					m_yyTokenCaptures.add (new Object[] { yyGetInteger (yyVal), _yyValue });
					continue;
				}
</#if>
				m_yyToken = yyVal;
				m_yyTokenGroup = yyCh;
				m_yyTokenValue = _yyValue;
<#if positions>
				yyFindEnd ();
				m_yyTokenStart = m_yyStart.copy ();
				m_yyTokenEnd = m_yyEnd.copy ();
</#if>
				m_yyHasToken = true;
			}

			yyFromState = yyStates[yyTop];
<@cc_parserAction/>

<#if debug>
			debugParser (yyFromState<#if parserPremul> / ${parserWidth}</#if>, <#if parserPremul>yyToState > 0 ? yyToState / ${parserWidth} : </#if>yyToState, yyToState < 0 ? YYParserTables.s_yyLhs[-yyToState] : 0, <#if parser.recovery>m_yyHasToken ? m_yyToken : m_yyLookaheads.get (m_yyLookaheads.size () - 1).token<#else>m_yyToken</#if>);
</#if>

			//
			// check the value of toState and determine what to do
			// with it
			//
			if (yyToState > 0)
			{
<#if parser.recovery>
				if (!m_yyHasToken && yyTakeLookahead (yyFromState))
				{
					return 1;
				}
</#if>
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
<#if parser.captureList>
				m_yyCaptures[yyTop] = m_yyTokenCaptures;
</#if>
<#if positions>
				m_yyStarts[yyTop] = m_yyTokenStart;
				m_yyEnds[yyTop] = m_yyTokenEnd;
</#if>
				m_yyTop = yyTop;
				m_yyHasToken = false;
				m_yyTokenValue = null;
<#if parser.captureList>
				m_yyTokenCaptures = null;
</#if>
<#if positions>
				m_yyTokenStart = null;
				m_yyTokenEnd = null;
</#if>
				continue;
			}
			else if (yyToState == 0)
			{
<#if parser.recovery>
				// error
				if (yyRecover ())
				{
					return 1;	// can't do much we exit the parser
				}
				yyTop = m_yyTop;
				continue;
<#else>
				return 1;
</#if>
			}
<#if parser.recovery>
			// If the lookahead is the error token, the recovery is not over yet.
			if (yyCh != 1)
			{
				_yyInError = false;
			}
</#if>
			// now the reduce action
			int yyRuleState = -yyToState;

<#if actions.passed??>
			if (yyPass[yyRuleState] != 0)
			{
				// The rule only passes the value of its symbol, or has no value.
				// It replaces the symbol on top of the stack.
				_yyArgStart = yyTop - 1;
				yyFromState = yyStates[_yyArgStart];
<@cc_parserGoto/>
<#if positions>
				yyFindRule ();
</#if>
				yyStates[yyTop] = yyToState;
				yySymbols[yyTop] = -yyRuleState;
<#if actions.passingNull>
				if (yyPass[yyRuleState] == 2)
				{
					yyValues[yyTop] = null;
				}
</#if>
<#if parser.captureList>
				m_yyCaptures[yyTop] = null;
</#if>
				_yyValue = null;
				continue;
			}

</#if>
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
<@cc_parserGoto/>
			}

			_yyValue = null;

<#if positions>
			yyFindRule ();

</#if>
			switch (yyRuleState)
			{
				case 1:					// accept
					return 0;
<#list actions.inline as c>
<@cc_case c.grammar c.rhs c.index actions.divided/>
</#list>
				default:
<#if actions.groups?has_content>
				{
					// The other actions are in methods of their own, since HotSpot
					// does not compile a method that is too large.
<#list actions.groups as g>
<#if g_has_next>
					<#if g_index != 0>else </#if>if (yyRuleState <= ${g.last})
<#elseif g_index != 0>
					else
</#if>
					{
<#if g.returnsValue>
						Integer yyResult = yyActions${g_index + 1} (yyRuleState);
						if (yyResult != null)
						{
							return yyResult;
						}
<#else>
						yyActions${g_index + 1} (yyRuleState);
</#if>
					}
</#list>
				}
<#else>
					throw new IOException ("Internal error in ${ccclass} parser.");
</#if>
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
<#if parser.captureList>
				m_yyCaptures[m_yyTop] = null;
</#if>
<#if positions>
				m_yyStarts[m_yyTop] = null;
				m_yyEnds[m_yyTop] = null;
</#if>
			}
			yyStates[yyTop] = yyToState;
			yySymbols[yyTop] = -yyRuleState;
			yyValues[yyTop] = _yyValue;
<#if parser.captureList>
			m_yyCaptures[yyTop] = null;
</#if>
<#if positions>
			m_yyStarts[yyTop] = m_yyRuleStart;
			m_yyEnds[yyTop] = m_yyRuleEnd;
</#if>
			m_yyTop = yyTop;
			_yyValue = null;
		}
	}
<#list actions.groups as g>

	// The actions of the rules ${g.first} to ${g.last} that are not in yyParse ().
<#if g.returnsValue>
	// If one returns a value, so does yyParse ().  null goes on with the parser.
</#if>
<#if parser.getProperty("SuppressUnCheckWarning")?has_content && parser.getProperty("SuppressUnCheckWarning")?string == 'true'>
	@SuppressWarnings ("unchecked")
</#if>
	private ${g.returnsValue?string ("Integer", "void")} yyActions${g_index + 1} (int yyRuleState) throws IOException
	{
			switch (yyRuleState)
			{
<#list g.cases as c>
<@cc_case c.grammar c.rhs c.index true/>
</#list>
				default:
					throw new IOException ("Internal error in ${ccclass} parser.");
			}
<#if g.returnsValue>
			return null;
</#if>
	}
</#list>

	// Makes the stack of the parser larger.
<#if parser.captureList>
	@SuppressWarnings ("unchecked")
</#if>
	private void yyGrowStack ()
	{
		int size = m_yyStates.length;
		int[] states = new int[size * 2];
		int[] symbols = new int[size * 2];
		Object[] values = new Object[size * 2];
		System.arraycopy (m_yyStates, 0, states, 0, size);
		System.arraycopy (m_yySymbols, 0, symbols, 0, size);
		System.arraycopy (m_yyValues, 0, values, 0, size);
<#if parser.captureList>
		ArrayList<Object[]>[] captures = (ArrayList<Object[]>[])new ArrayList<?>[size * 2];
		System.arraycopy (m_yyCaptures, 0, captures, 0, size);
		m_yyCaptures = captures;
</#if>
<#if positions>
		YYPosition[] starts = new YYPosition[size * 2];
		YYPosition[] ends = new YYPosition[size * 2];
		System.arraycopy (m_yyStarts, 0, starts, 0, size);
		System.arraycopy (m_yyEnds, 0, ends, 0, size);
		m_yyStarts = starts;
		m_yyEnds = ends;
</#if>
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

<#if parser.recovery>
	// Gets the column of a token in the parser table.  An action can change the
	// token, so it is not stored.
	private static char yyGetGroup (YYParserState lookahead)
	{
		int token = lookahead.token;
		return token >= 0 && token <= ${parser.maxTerminal} && !lookahead.reserved ? YYParserTables.s_yyEcs[token] : 2;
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
	<#if debug>
			System.err.println ("parser: inject error token as lookahead");
	</#if>
			YYParserState error = new YYParserState (1, _yyValue);
<#if positions>
			// it covers nothing yet
			error.start = lookahead.start;
			error.end = lookahead.start;
</#if>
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
<#if positions>
			lookahead.cover (m_yyStarts[m_yyTop], m_yyEnds[m_yyTop], true);
</#if>
			m_yyValues[m_yyTop] = null;
<#if parser.captureList>
			m_yyCaptures[m_yyTop] = null;
</#if>
<#if positions>
			m_yyStarts[m_yyTop] = null;
			m_yyEnds[m_yyTop] = null;
</#if>
			--m_yyTop;
			return false;
		}

		// this means that we need to dump the lookahead.
		if (group == 0)		// can't do much with EOF;
		{
			return true;
		}
<#if positions>
		// the error token, if it is on top of the stack, covers it
		if (m_yySymbols[m_yyTop] == 1)
		{
			if (m_yyStarts[m_yyTop] == m_yyEnds[m_yyTop])
			{
				m_yyStarts[m_yyTop] = lookahead.start;
			}
			m_yyEnds[m_yyTop] = lookahead.end;
		}
</#if>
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
<#if positions>
				lookahead.cover (failed.start, failed.end, false);
</#if>
				m_yyLookaheads.remove (--last);
			}
		}
		m_yyLookaheads.remove (last);
		m_yyToken = lookahead.token;
		m_yyTokenValue = lookahead.value;
<#if parser.captureList>
		m_yyTokenCaptures = lookahead.captureList;
</#if>
<#if positions>
		m_yyTokenStart = lookahead.start;
		m_yyTokenEnd = lookahead.end;
</#if>
		return false;
	}

</#if>
<#if positions>
	// Finds where the rule being reduced starts and ends.  The start is that of
	// the first symbol that is not empty.  If there is none, the rule is the
	// empty spot after the symbol before it.
	private void yyFindRule ()
	{
		m_yyRuleEnd = m_yyEnds[m_yyTop];
		m_yyRuleStart = m_yyRuleEnd;
		for (int i = _yyArgStart + 1; i <= m_yyTop; ++i)
		{
			if (m_yyStarts[i] != m_yyEnds[i])
			{
				m_yyRuleStart = m_yyStarts[i];
				break;
			}
		}
	}

	private YYPosition yyGetStart (int arg)
	{
		return arg == 0 ? m_yyRuleStart : m_yyStarts[yyGetIndex (arg)];
	}

	private YYPosition yyGetEnd (int arg)
	{
		return arg == 0 ? m_yyRuleEnd : m_yyEnds[yyGetIndex (arg)];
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
		if (m_yyHasToken)
		{
			YYParserState lookahead = new YYParserState (m_yyToken, m_yyTokenValue);
			lookahead.reserved = m_yyToken > 0 && m_yyToken <= 4;
			m_yyTokenValue = null;
<#if parser.captureList>
			lookahead.captureList = m_yyTokenCaptures;
			m_yyTokenCaptures = null;
</#if>
<#if positions>
			lookahead.start = m_yyTokenStart;
			lookahead.end = m_yyTokenEnd;
			m_yyTokenStart = null;
			m_yyTokenEnd = null;
</#if>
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
<#if parser.captureList>
			m_yyTokenCaptures = null;
</#if>
<#if positions>
			m_yyTokenStart = null;
			m_yyTokenEnd = null;
</#if>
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
		return terminal < 0 || terminal > ${parser.maxTerminal} || (terminal > 1 && terminal <= 4) || YYParserTables.s_yyEcs[terminal] == 2;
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
<@cc_parserTables/>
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
<@cc_parserAction/>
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
<@cc_parserGoto/>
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
		int[] tokens = new int[${parser.maxTerminal} + 1];
		int count = 0;
		if (m_yyTop >= 0)
		{
			for (int i = 0; i <= ${parser.maxTerminal}; ++i)
			{
				char ch = YYParserTables.s_yyEcs[i];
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
		YYPosition position = !m_yyHasToken && m_yyLookaheads.isEmpty () ? m_yyStart : yyPeekLookahead ().start;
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
		else if (terminal == 1)		// a character, not the error token
			buffer.append ("'\\x1'");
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
		if (m_yyErrorToken != yyPeekLookahead ())
		{
			m_yyErrorToken = yyPeekLookahead ();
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
<#if parser.captureList>
		return m_yyCaptures[yyGetIndex (arg)];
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
			return Integer.valueOf (symbol);
		if (_yySymbolArray[symbol] == null)
			_yySymbolArray[symbol] = Integer.valueOf (symbol);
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
<#if lexer.dfa.default?has_content>
 * default = ${lexer.dfa.default?size}
</#if>
<#if lexer.dfa.meta?has_content>
 * meta = ${lexer.dfa.meta?size}
</#if>
 * compressed table = ${lexer.eof + 1 + lexer.dfa.totalSize}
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
