package org.yuanheng.cookcc.lexer;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.io.FileInputStream;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Stack;

@org.yuanheng.cookcc.Generated
abstract class PatternScanner
{
	////////////////////////////////////////////////////////////////////////
	//
	// Terminal Definitions
	//
	////////////////////////////////////////////////////////////////////////
	protected final static int SLASH = 256;
	protected final static int OR = 257;
	protected final static int LQUOTE = 258;
	protected final static int RQUOTE = 259;
	protected final static int LPAREN = 260;
	protected final static int LGROUP = 261;
	protected final static int LFLAGS = 262;
	protected final static int RPAREN = 263;
	protected final static int DOT = 264;
	protected final static int CCADD = 265;
	protected final static int CCMINUS = 266;
	protected final static int DOLLAR = 267;
	protected final static int CHARCLASS = 268;
	protected final static int CHAR = 269;
	protected final static int EOF = 270;
	protected final static int STAR = 271;
	protected final static int PLUS = 272;
	protected final static int QUESTION = 273;
	protected final static int REPEAT = 274;


	////////////////////////////////////////////////////////////////////////
	//
	// Lexer States
	//
	////////////////////////////////////////////////////////////////////////
	protected final static int INITIAL = 0;
	protected final static int SQUOTE = 104;
	protected final static int DQUOTE = 143;
	protected final static int CCLSTATE = 182;

	// an internal class for lazy initiation
	@org.yuanheng.cookcc.Generated
	private final static class YYLexerTables
	{
		private final static char[] s_yyAccept = ("\000\000\054\053\006\052\014\015\002\003\013\007\054\005\030\043\051\004\036\036\055\001\022\000\042\031\041\040\037\036\000\000\000\000\000\000\023\023\023\016\023\023\023\023\024\024\000\031\000\000\000\032\010\000\011\000\000\045\044\000\017\000\027\000\000\025\000\000\026\000\000\031\000\000\000\032\000\046\000\047\021\000\020\000\000\000\000\035\000\050\000\033\033\000\012\000\000\000\000\000\000\000\000\034\000\000\062\061\043\036\036\063\042\031\040\037\036\031\000\000\000\032\031\000\000\000\032\000\000\000\035\033\033\000\000\000\000\000\000\000\000\000\034\000\000\062\064\043\036\036\063\042\031\040\037\036\031\000\000\000\032\031\000\000\000\032\000\000\000\035\033\033\000\000\000\000\000\000\000\000\000\034\000\000\070\073\066\073\065\071\071\063\000\000\067\071\000\000\000\072\074").toCharArray ();
		// transitions on a \0 in the input, since in the DFA tables \0 leads
		// from every state to the end-of-buffer state
		private final static char[] s_yyNul = ("\002\002\000\000\000\000\000\000\000\000\000\000\000\000\000\030\000\000\000\000\000\000\044\000\000\000\000\000\000\000\000\000\000\000\000\000\000\073\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\073\000\073\000\000\000\000\102\102\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\152\152\000\000\160\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\u0091\u0091\000\000\u0097\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\u00b8\u00b8\u00b8\000\000\u00c2\000\000\000\000\000\000\000\000\000\000\000\000\000").toCharArray ();
		// runs of characters of the same class: the length of each run, then the class
		private final static char[] s_yyEcs = expand (("\001\000\010\001\001\002\001\003\002\001\001\004\022\001\001\002\001\005\001\006\001\007\001\010\002\001\001\011\001\012\001\013\001\014\001\015\001\016\001\017\001\020\001\021\010\022\002\023\001\024\001\001\001\025\001\005\001\026\001\027\001\001\002\030\001\031\001\032\001\033\001\034\010\035\001\036\001\037\002\035\001\040\003\035\001\040\003\035\001\041\001\042\001\043\001\044\001\045\001\001\002\030\001\031\001\032\002\031\002\035\001\046\011\035\001\047\001\035\001\050\001\035\001\040\001\051\002\035\001\052\001\053\001\054\ud782\001\u0400\055\u0400\056\u2000\001\001\057").toCharArray ());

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

		private final static char[] s_yyBase = ("\171\000\005\000\000\000\005\000\000\000\000\000\016\000\000\106\u00b8\000\031\000\000\000\u0096\020\000\136\000\u010d\006\000\101\042\000\044\017\117\000\003\u0136\000\u00d4\064\112\057\067\000\111\165\171\003\u0086\u0160\000\006\000\u009a\070\000\000\000\000\000\000\000\000\000\004\u014e\000\000\115\000\u016b\u0176\u00ec\000\u00a5\000\012\000\000\104\000\137\u0181\u018c\u0197\000\u00ae\000\150\000\136\u01a2\000\145\u01ad\165\u01b8\u00dc\153\u01c3\u01ce\000\006\000\000\000\024\156\000\000\000\u00b6\u0118\u01d9\000\u00c8\u01e4\077\u01ef\u01fa\000\u0205\u0210\u00f7\000\u021b\u0226\u0231\000\000\u0087\u023c\u0091\u0247\u00a1\u0252\u00e7\u0096\u025d\u0268\000\012\000\000\000\027\u009f\000\000\000\u00f9\u0123\u0273\000\u00fb\u027e\120\u0289\u0294\000\u029f\u02aa\u0102\000\u02b5\u02c0\u02cb\000\000\u00c1\u02d6\u00c1\u02e1\u00fc\u02ec\u012d\u00eb\u02f7\u0302\000\111\000\000\000\u0105\001\000\u00f3\000\000\000\u0307\000\u00f4\001\u0100\u0109\000\000\u0157\172\u017f\u018a\u0138\u0331\u00cc\u0336\u00e2\u033b\007\u00e8\u0340").toCharArray ();
		private final static char[] s_yyNext = ("\u00c8\u00c8\040\u00c8\u00c8\u00c8\u00c8\u00b8\114\000\u00c8\000\130\000\074\153\u0092\067\065\065\u00c8\u00c6\111\u00c8\063\063\120\111\026\070\063\063\063\063\063\027\025\000\161\161\154\u0098\u0098\056\u0093\u00c0\u00c3\u00be\075\121\115\155\156\157\131\u0094\u0095\u0096\070\071\162\163\100\u0099\u009a\164\156\036\u009b\u0095\u00c8\023\076\u00c8\116\116\u00b9\u00b9\064\040\066\000\174\042\042\105\105\174\031\031\077\077\000\000\000\104\032\043\043\u00a3\117\044\032\106\u00a3\123\u00ba\u00bb\u00bc\032\033\034\057\057\102\035\023\132\u00bd\u00be\u00bf\u00c8\030\072\030\030\136\003\137\004\005\006\007\010\011\107\107\012\013\110\110\141\014\143\015\110\110\110\110\110\u00c8\127\112\112\016\017\156\045\112\112\112\112\112\020\021\046\022\023\024\u0086\047\050\000\000\051\051\051\051\051\051\051\052\051\000\000\u0088\036\u008a\053\053\051\051\000\000\u0082\054\055\037\040\041\165\165\042\042\160\u0095\160\160\043\043\043\043\043\043\043\043\043\101\172\172\102\043\043\043\043\043\u0097\u00ad\u0097\u0097\102\102\u00c2\u00af\u00c2\u00c2\103\103\103\103\103\103\103\103\103\145\145\145\145\102\103\103\103\103\126\126\u008c\u008c\u008c\u008c\126\126\126\126\126\u0081\u0081\u009c\u009c\u00a1\u00a1\u0081\u0081\u0081\u0081\u0081\u00a8\u00a8\u00b1\u00a9\127\u00c1\u00a8\u00a8\u00a8\u00a8\u00a8\060\060\u00b8\u00c2\u0082\000\060\060\061\060\060\166\166\u00c7\000\u00a9\000\166\166\167\166\166\u009d\u009d\062\102\102\102\u009d\u009d\u009e\u009d\u009d\000\076\170\000\000\077\u00b3\u00b3\u00b3\u00b3\047\000\000\u009f\077\077\077\077\077\077\077\077\077\002\002\002\002\002\100\100\077\077\103\103\000\000\122\000\103\103\103\103\103\103\103\103\103\000\000\000\113\113\103\103\103\103\113\113\113\113\113\124\124\044\044\044\044\124\124\124\124\124\125\125\073\073\073\073\125\125\125\125\125\133\133\000\000\000\000\133\133\133\133\133\134\134\000\000\000\000\134\134\134\134\134\135\135\000\000\000\000\135\135\135\135\135\140\140\000\000\000\000\140\140\140\140\140\142\142\000\000\000\000\142\142\142\142\142\144\144\000\000\000\000\144\144\144\144\144\146\146\000\000\000\000\146\146\146\146\146\147\147\000\000\000\000\147\147\147\147\147\171\171\000\000\000\000\171\171\171\171\171\173\173\000\000\000\000\173\173\173\173\173\175\175\000\000\000\000\175\175\175\175\175\176\176\000\000\000\000\176\176\176\176\176\177\177\000\000\000\000\177\177\177\177\177\u0080\u0080\000\000\000\000\u0080\u0080\u0080\u0080\u0080\u0083\u0083\000\000\000\000\u0083\u0083\u0083\u0083\u0083\u0084\u0084\000\000\000\000\u0084\u0084\u0084\u0084\u0084\u0085\u0085\000\000\000\000\u0085\u0085\u0085\u0085\u0085\u0087\u0087\000\000\000\000\u0087\u0087\u0087\u0087\u0087\u0089\u0089\000\000\000\000\u0089\u0089\u0089\u0089\u0089\u008b\u008b\000\000\000\000\u008b\u008b\u008b\u008b\u008b\u008d\u008d\000\000\000\000\u008d\u008d\u008d\u008d\u008d\u008e\u008e\000\000\000\000\u008e\u008e\u008e\u008e\u008e\u00a0\u00a0\000\000\000\000\u00a0\u00a0\u00a0\u00a0\u00a0\u00a2\u00a2\000\000\000\000\u00a2\u00a2\u00a2\u00a2\u00a2\u00a4\u00a4\000\000\000\000\u00a4\u00a4\u00a4\u00a4\u00a4\u00a5\u00a5\000\000\000\000\u00a5\u00a5\u00a5\u00a5\u00a5\u00a6\u00a6\000\000\000\000\u00a6\u00a6\u00a6\u00a6\u00a6\u00a7\u00a7\000\000\000\000\u00a7\u00a7\u00a7\u00a7\u00a7\u00aa\u00aa\000\000\000\000\u00aa\u00aa\u00aa\u00aa\u00aa\u00ab\u00ab\000\000\000\000\u00ab\u00ab\u00ab\u00ab\u00ab\u00ac\u00ac\000\000\000\000\u00ac\u00ac\u00ac\u00ac\u00ac\u00ae\u00ae\000\000\000\000\u00ae\u00ae\u00ae\u00ae\u00ae\u00b0\u00b0\000\000\000\000\u00b0\u00b0\u00b0\u00b0\u00b0\u00b2\u00b2\000\000\000\000\u00b2\u00b2\u00b2\u00b2\u00b2\u00b4\u00b4\000\000\000\000\u00b4\u00b4\u00b4\u00b4\u00b4\u00b5\u00b5\000\000\000\000\u00b5\u00b5\u00b5\u00b5\u00b5\u00c4\u00c4\u00c4\u00c4\u00c4\u00c4\u00c4\u00c4\u00c4\000\000\000\u00c5\000\u00c4\u00c4\u00c4\u00c4\152\152\152\152\152\u0091\u0091\u0091\u0091\u0091\u00b8\u00b8\u00b8\u00b8\u00b8\000\000\000\000\000").toCharArray ();
		private final static char[] s_yyCheck = ("\u00b8\u00bb\040\045\102\002\150\u00d3\065\u00d5\u008f\u00d5\116\u00d5\045\150\u008f\042\040\040\154\u00c4\061\u0093\034\034\102\061\006\042\034\034\034\034\034\014\001\u00c4\154\154\150\u0093\u0093\027\u008f\u00b8\u00bb\u00bb\045\102\065\150\150\150\116\u008f\u008f\u008f\070\042\154\154\053\u0093\u0093\154\154\036\u0093\u0093\017\022\051\u00b6\070\070\u00b6\u00b6\037\036\041\043\167\036\036\053\053\167\017\017\051\051\043\043\043\052\017\043\043\u009e\070\054\017\056\u009e\106\u00b6\u00b6\u00b6\017\017\017\031\031\121\017\017\123\u00b6\u00b6\u00b6\000\u00ca\043\u00ca\u00ca\132\000\134\000\000\000\000\000\000\057\057\000\000\060\060\137\000\141\000\060\060\060\060\060\026\144\062\062\000\000\155\026\062\062\062\062\062\000\000\026\000\000\000\u0084\026\026\067\067\026\026\026\026\026\026\026\026\026\114\114\u0086\020\u0088\026\026\026\026\130\130\u008b\026\026\020\020\020\161\161\020\020\u00cf\u0094\u00cf\u00cf\020\020\020\020\020\020\020\020\020\050\165\165\050\020\020\020\020\020\u00d1\u00ab\u00d1\u00d1\050\050\u00d4\u00ad\u00d4\u00d4\050\050\050\050\050\050\050\050\050\143\143\143\143\050\050\050\050\050\112\112\u008a\u008a\u008a\u008a\112\112\112\112\112\175\175\u0098\u0098\u009c\u009c\175\175\175\175\175\u00a4\u00a4\u00af\u00b2\112\u00ba\u00a4\u00a4\u00a4\u00a4\u00a4\033\033\u00bd\u00c3\175\u00c5\033\033\033\033\033\162\162\u00c6\u00d5\u00a4\u00d5\162\162\162\162\162\u0099\u0099\033\u00cd\u00cd\u00cd\u0099\u0099\u0099\u0099\u0099\u00d5\046\162\u00d5\u00d5\046\u00b1\u00b1\u00b1\u00b1\046\u00d5\u00d5\u0099\046\046\046\046\046\046\046\046\046\u00c9\u00c9\u00c9\u00c9\u00c9\046\046\046\046\103\103\u00d5\u00d5\103\u00d5\103\103\103\103\103\103\103\103\103\u00d5\u00d5\u00d5\063\063\103\103\103\103\063\063\063\063\063\110\110\u00cb\u00cb\u00cb\u00cb\110\110\110\110\110\111\111\u00cc\u00cc\u00cc\u00cc\111\111\111\111\111\124\124\u00d5\u00d5\u00d5\u00d5\124\124\124\124\124\125\125\u00d5\u00d5\u00d5\u00d5\125\125\125\125\125\126\126\u00d5\u00d5\u00d5\u00d5\126\126\126\126\126\135\135\u00d5\u00d5\u00d5\u00d5\135\135\135\135\135\140\140\u00d5\u00d5\u00d5\u00d5\140\140\140\140\140\142\142\u00d5\u00d5\u00d5\u00d5\142\142\142\142\142\145\145\u00d5\u00d5\u00d5\u00d5\145\145\145\145\145\146\146\u00d5\u00d5\u00d5\u00d5\146\146\146\146\146\163\163\u00d5\u00d5\u00d5\u00d5\163\163\163\163\163\166\166\u00d5\u00d5\u00d5\u00d5\166\166\166\166\166\170\170\u00d5\u00d5\u00d5\u00d5\170\170\170\170\170\171\171\u00d5\u00d5\u00d5\u00d5\171\171\171\171\171\173\173\u00d5\u00d5\u00d5\u00d5\173\173\173\173\173\174\174\u00d5\u00d5\u00d5\u00d5\174\174\174\174\174\177\177\u00d5\u00d5\u00d5\u00d5\177\177\177\177\177\u0080\u0080\u00d5\u00d5\u00d5\u00d5\u0080\u0080\u0080\u0080\u0080\u0081\u0081\u00d5\u00d5\u00d5\u00d5\u0081\u0081\u0081\u0081\u0081\u0085\u0085\u00d5\u00d5\u00d5\u00d5\u0085\u0085\u0085\u0085\u0085\u0087\u0087\u00d5\u00d5\u00d5\u00d5\u0087\u0087\u0087\u0087\u0087\u0089\u0089\u00d5\u00d5\u00d5\u00d5\u0089\u0089\u0089\u0089\u0089\u008c\u008c\u00d5\u00d5\u00d5\u00d5\u008c\u008c\u008c\u008c\u008c\u008d\u008d\u00d5\u00d5\u00d5\u00d5\u008d\u008d\u008d\u008d\u008d\u009a\u009a\u00d5\u00d5\u00d5\u00d5\u009a\u009a\u009a\u009a\u009a\u009d\u009d\u00d5\u00d5\u00d5\u00d5\u009d\u009d\u009d\u009d\u009d\u009f\u009f\u00d5\u00d5\u00d5\u00d5\u009f\u009f\u009f\u009f\u009f\u00a0\u00a0\u00d5\u00d5\u00d5\u00d5\u00a0\u00a0\u00a0\u00a0\u00a0\u00a2\u00a2\u00d5\u00d5\u00d5\u00d5\u00a2\u00a2\u00a2\u00a2\u00a2\u00a3\u00a3\u00d5\u00d5\u00d5\u00d5\u00a3\u00a3\u00a3\u00a3\u00a3\u00a6\u00a6\u00d5\u00d5\u00d5\u00d5\u00a6\u00a6\u00a6\u00a6\u00a6\u00a7\u00a7\u00d5\u00d5\u00d5\u00d5\u00a7\u00a7\u00a7\u00a7\u00a7\u00a8\u00a8\u00d5\u00d5\u00d5\u00d5\u00a8\u00a8\u00a8\u00a8\u00a8\u00ac\u00ac\u00d5\u00d5\u00d5\u00d5\u00ac\u00ac\u00ac\u00ac\u00ac\u00ae\u00ae\u00d5\u00d5\u00d5\u00d5\u00ae\u00ae\u00ae\u00ae\u00ae\u00b0\u00b0\u00d5\u00d5\u00d5\u00d5\u00b0\u00b0\u00b0\u00b0\u00b0\u00b3\u00b3\u00d5\u00d5\u00d5\u00d5\u00b3\u00b3\u00b3\u00b3\u00b3\u00b4\u00b4\u00d5\u00d5\u00d5\u00d5\u00b4\u00b4\u00b4\u00b4\u00b4\u00c1\u00c1\u00c1\u00c1\u00c1\u00c1\u00c1\u00c1\u00c1\u00d5\u00d5\u00d5\u00c1\u00d5\u00c1\u00c1\u00c1\u00c1\u00ce\u00ce\u00ce\u00ce\u00ce\u00d0\u00d0\u00d0\u00d0\u00d0\u00d2\u00d2\u00d2\u00d2\u00d2\u00d5\u00d5\u00d5\u00d5\u00d5").toCharArray ();
		private final static char[] s_yyDefaults = ("\u00c9\000\u00d5\002\002\002\002\002\002\002\002\002\002\002\002\u00ca\002\002\002\002\002\002\u00cb\002\002\002\002\002\002\022\002\002\002\002\036\020\002\u00cc\002\002\002\046\051\046\002\002\002\002\002\060\002\002\002\040\002\042\002\002\002\045\002\045\002\051\046\002\u00cd\102\002\053\002\002\002\002\002\002\065\002\070\002\002\002\002\002\002\002\112\002\116\002\002\002\002\112\002\002\112\002\112\002\002\002\002\002\u00ce\150\002\002\u00cf\002\002\002\002\002\002\002\155\002\002\166\002\002\002\002\002\002\002\002\002\175\002\002\002\175\002\175\002\175\002\002\002\002\002\u00d0\u008f\002\002\u00d1\002\002\002\002\002\002\002\u0094\002\002\u009d\002\002\002\002\002\002\002\002\002\u00a4\002\002\002\u00a4\002\u00a4\002\u00a4\002\002\002\002\002\u00d2\u00b6\u00d3\002\002\u00d4\002\002\002\002\u00bd\002\002\002\u00c1\u00c1\002\002\u00d5\u00d5\u00d5\u00d5\u00d5\u00d5\u00d5\u00d5\u00d5\u00d5\u00d5\u00d5\u00d5\u00d5").toCharArray ();
		private final static char[] s_yyMeta = ("\000\000\000\001\002\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\002\002\002\000\000\000\000\000\000\000\000\000\000\003\004").toCharArray ();
	}

	// an internal class for lazy initiation
	@org.yuanheng.cookcc.Generated
	private final static class YYParserTables
	{
		private final static char[] s_yyRule = ("\000\001\001\001\002\003\004\001\002\003\001\002\003\003\003\003\003\001\001\002\002\002\002\001\001\003\003").toCharArray ();
		private final static char[] s_yyEcs = ("\000\001\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\002\003\004\005\006\007\010\011\012\013\014\015\016\017\020\021\022\023\024\025").toCharArray ();
		private final static char[] s_yyBase = ("\023\003\000\000\000\000\000\000\001\004\012\002\037\023\021\003\027\037\026\000\057\065\044\000\000\000\000\000\000\000\000\000\000\072\003\010\000\000\073\074\046\075\076\052\077\100\101\102\103\104\105\106\107\053\056\110\000\000\000\130\106\067").toCharArray ();
		private final static char[] s_yyNext = ("\000\ufff9\ufffd\ufffb\uffff\022\023\023\ufff4\000\ufffe\ufff4\ufff4\036\ufff4\006\024\046\ufff4\025\000\023\ufff4\035\001\ufff4\002\003\004\000\005\033\034\037\006\007\010\000\uffe8\041\uffe8\040\uffe9\uffe6\uffe9\uffe6\uffe7\ufffc\uffe7\027\030\031\032\ufff8\027\030\031\032\ufff7\ufffa\uffee\uffef\ufff6\ufff5\uffed\uffec\uffeb\uffea\ufff0\ufff3\ufff2\ufff1\000\000\000\000\000\000\000\000\000\026\044\045\026\026\026\026\000\016\017\020\021\000\000\000\000\000\000\000\000\000\000\000\026\026\042\043").toCharArray ();
		private final static char[] s_yyCheck = ("\033\010\013\042\011\013\013\042\043\017\012\043\043\017\043\033\013\042\043\013\001\016\043\016\000\043\000\000\000\020\000\015\015\020\000\000\000\021\050\022\050\021\053\065\053\065\066\024\066\014\014\014\014\025\026\026\026\026\041\046\047\051\052\054\055\056\057\060\061\062\063\064\067\067\067\067\067\067\067\067\067\074\075\075\074\074\074\074\076\073\073\073\073\076\076\076\076\076\076\076\076\076\076\076\074\074\073\073").toCharArray ();
		private final static char[] s_yyDefaults = ("\067\000\001\001\001\047\050\051\067\067\067\000\052\053\001\016\016\016\000\001\067\067\054\055\056\057\060\010\033\061\062\063\064\067\001\000\065\066\067\067\067\067\067\067\067\067\067\067\067\067\067\067\067\067\067\067").toCharArray ();
		private final static char[] s_yyMeta = ("\000\001\001\000\000\000\000\000\000\000\000\000\002\002\000\000\000\000\000\000\000\000").toCharArray ();
		private final static char[] s_yyGotoDefault = ("\000\011\012\013\014\015").toCharArray ();
		private final static char[] s_yyLhs = ("\000\026\027\030\030\030\030\030\030\030\031\031\031\032\032\032\032\032\032\032\032\032\032\032\033\033\033").toCharArray ();
	}

	@org.yuanheng.cookcc.Generated
	private final static class YYParserSymbols
	{
		private final static String[] s_yySymbols =
		{
			"SLASH","OR","LQUOTE","RQUOTE","LPAREN","LGROUP","LFLAGS","RPAREN","DOT","CCADD","CCMINUS","DOLLAR","CHARCLASS","CHAR","EOF","STAR","PLUS","QUESTION","REPEAT","@start","Start","LexerPattern","Patterns","Pattern","CharGroup"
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
					if (yyToState >= 201)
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
					if (yyToState >= 201)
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
			// end-of-buffer state, which accepts case 60.
			while (true)
			{
				yySymbol = yyEcs[yyBuffer[yyLookahead]];
				yyToState = yyMatchedState;
				while (yyCheck[yySymbol + yyBase[yyToState]] != yyToState)
				{
					yyToState = yyDefault[yyToState];
					if (yyToState >= 201)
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
					case 60:	// end of buffer, or a \0 in the input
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
					case 1:	// ^'^'
					{
						m_this.scanBOL ();
					}
					case 61: break;
					case 2:	// '*'
					{
						m_this.scanSymbol (); return STAR;
					}
					case 62: break;
					case 3:	// '+'
					{
						m_this.scanSymbol (); return PLUS;
					}
					case 63: break;
					case 4:	// '|'
					{
						m_this.scanSymbol (); return OR;
					}
					case 64: break;
					case 5:	// '?'
					{
						m_this.scanSymbol (); return QUESTION;
					}
					case 65: break;
					case 6:	// '$'
					{
						m_this.scanSymbol (); return DOLLAR;
					}
					case 66: break;
					case 7:	// '/'
					{
						m_this.scanSymbol (); return SLASH;
					}
					case 67: break;
					case 8:	// '{+}'
					{
						m_this.scanSymbol (); return CCADD;
					}
					case 68: break;
					case 9:	// '{-}'
					{
						m_this.scanSymbol (); return CCMINUS;
					}
					case 69: break;
					case 10:	// '<<EOF>>'
					{
						m_this.scanSymbol (); return EOF;
					}
					case 70: break;
					case 11:	// '.'
					{
						_yyValue = m_this.scanDot (); return DOT;
					}
					case 71: break;
					case 12:	// '('
					{
						m_this.scanLeftParen (); return LPAREN;
					}
					case 72: break;
					case 13:	// ')'
					{
						m_this.scanRightParen (); return RPAREN;
					}
					case 73: break;
					case 14:	// '(?'[is]*('-'[is]*)?':'
					{
						_yyValue = m_this.scanFlagsStart (); return LFLAGS;
					}
					case 74: break;
					case 15:	// '(?#'([^)]|[\ud800-\udfff])*')'
					{
						yyCheckNewLine ();
						m_this.scanComment ();
					}
					case 75: break;
					case 16:	// '(?<'[a-zA-Z][a-zA-Z0-9]*'>'
					{
						_yyValue = m_this.scanGroupStart (); return LGROUP;
					}
					case 76: break;
					case 17:	// '(?<'[a-zA-Z0-9_$][^>]*'>'
					{
						yyCheckNewLine ();
						m_this.scanBadGroupName ();
					}
					case 77: break;
					case 18:	// '(?'
					{
						m_this.scanUnsupportedGroup ();
					}
					case 78: break;
					case 19:	// '(?'(.|\n)
					{
						yyCheckNewLine ();
						m_this.scanUnsupportedGroup ();
					}
					case 79: break;
					case 20:	// '(?'[\ud800-\udfff]
					{
						m_this.scanUnsupportedGroup ();
					}
					case 80: break;
					case 21:	// '(?<'[=!]
					{
						m_this.scanUnsupportedGroup ();
					}
					case 81: break;
					case 22:	// '(?P<'
					{
						m_this.scanUnsupportedGroup ();
					}
					case 82: break;
					case 23:	// '(?'[a-zA-Z\-]+[:)]
					{
						m_this.scanUnsupportedGroup ();
					}
					case 83: break;
					case 24:	// '['
					{
						m_this.scanCCLStart ();
					}
					case 84: break;
					case 25:	// '\\'([0-9]{1,3})
					{
						_yyValue = m_this.scanOct (); return CHAR;
					}
					case 85: break;
					case 26:	// '\\x'[a-fA-F0-9]{1,2}
					{
						_yyValue = m_this.scanHex (); return CHAR;
					}
					case 86: break;
					case 27:	// '\\u'[a-fA-F0-9]{4}
					{
						_yyValue = m_this.scanUnicode (); return CHAR;
					}
					case 87: break;
					case 28:	// '\\u'[dD][89abAB][a-fA-F0-9]{2}'\\u'[dD][c-fC-F][a-fA-F0-9]{2}
					{
						_yyValue = m_this.scanUnicodePair (); return CHAR;
					}
					case 88: break;
					case 29:	// '\\u{'[a-fA-F0-9]{1,6}'}'
					{
						_yyValue = m_this.scanCodePoint (); return CHAR;
					}
					case 89: break;
					case 30:	// '\\'?([\ud800-\udbff][\udc00-\udfff]|[\ud800-\udfff])
					{
						_yyValue = m_this.scanSupplementary (); return CHAR;
					}
					case 90: break;
					case 31:	// '\\x'
					{
						m_this.scanEscapeError (); return 1;  // token = error
					}
					case 91: break;
					case 32:	// '\\u'
					{
						m_this.scanEscapeError (); return 1;  // token = error
					}
					case 92: break;
					case 33:	// '\\'[dDsSwW]
					{
						_yyValue = m_this.scanEscapeClass (); return CHARCLASS;
					}
					case 93: break;
					case 34:	// '\\'.
					{
						_yyValue = m_this.scanEscape (); return CHAR;
					}
					case 94: break;
					case 35:	// '\\'
					{
						m_this.scanEscapeError2 (); return 1;  // token = error
					}
					case 95: break;
					case 36:	// '{'[a-zA-Z_][a-zA-Z0-9_]*'}'
					{
						m_this.scanShortCut ();
					}
					case 96: break;
					case 37:	// '{'{ws}*([0-9]+){ws}*'}'
					{
						_yyValue = m_this.scanRepeat (); return REPEAT;
					}
					case 97: break;
					case 38:	// '{'{ws}*,{ws}*([0-9]+){ws}*'}'
					{
						_yyValue = m_this.scanRepeat2 (); return REPEAT;
					}
					case 98: break;
					case 39:	// '{'{ws}*([0-9]+){ws}*','{ws}*'}'
					{
						_yyValue = m_this.scanRepeat3 (); return REPEAT;
					}
					case 99: break;
					case 40:	// '{'{ws}*([0-9]+){ws}*','{ws}*([0-9]+){ws}*'}'
					{
						_yyValue = m_this.scanRepeat4 (); return REPEAT;
					}
					case 100: break;
					case 41:	// '{'
					{
						m_this.scanRepeatError (); return 1;  // token = error
					}
					case 101: break;
					case 42:	// [']
					{
						m_this.scanSQStringStart (); return LQUOTE;
					}
					case 102: break;
					case 43:	// ["]
					{
						m_this.scanDQStringStart (); return LQUOTE;
					}
					case 103: break;
					case 44:	// .|\n
					{
						yyCheckNewLine ();
						_yyValue = m_this.scanChar (); return CHAR;
					}
					case 104: break;
					case 45:	// <<EOF>>
					{
						return m_this.scanEof ();
					}
					case 105: break;
					case 53:	// ']'
					{
						_yyValue = m_this.scanCCLEnd (); return CHARCLASS;
					}
					case 113: break;
					case 54:	// '['
					{
						m_this.scanCCLError ();
					}
					case 114: break;
					case 55:	// \\.
					{
						m_this.scanCCLText ();
					}
					case 115: break;
					case 56:	// [^\\\r\n\[\]]+
					{
						m_this.scanCCLText ();
					}
					case 116: break;
					case 57:	// '\\'?[\ud800-\udfff]
					{
						m_this.scanCCLText ();
					}
					case 117: break;
					case 58:	// '[:'('^'?)([a-zA-Z]+)':]'
					{
						m_this.scanCCLText ();
					}
					case 118: break;
					case 59:	// .|\n
					{
						yyCheckNewLine ();
						m_this.scanInvalidCCLText ();
					}
					case 119: break;
					case 49:	// [']
					{
						m_this.scanQuoteEnd (); return RQUOTE;
					}
					case 109: break;
					case 52:	// ["]
					{
						m_this.scanQuoteEnd (); return RQUOTE;
					}
					case 112: break;
					case 50:	// .|\n
					{
						yyCheckNewLine ();
						_yyValue = m_this.scanQuoteChar (); return CHAR;
					}
					case 110: break;
					case 51:	// <<EOF>>
					{
						m_this.scanEofError (); return 1;  // token = error
					}
					case 111: break;
					case 46:	// .|\n
					{
						yyCheckNewLine ();
						echo ();			// default character action
					}
					case 106: break;
					case 47:	// [\ud800-\udfff]
					{
						echo ();			// default character action
					}
					case 107: break;
					case 48:	// <<EOF>>
					{
						return 0;			// default EOF action
					}
					case 108: break;
					default:
						throw new IOException ("Internal error in PatternScanner lexer.");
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
				yyCh = (yyVal >= 0 && yyVal <= 274) ? yyEcs[yyVal] : 2;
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
				if (yyToState >= 39)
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
				int yyLeft = yyLhs[yyRuleState] + 34;
				int yyPos = yyBase[yyLeft] + yyFromState;
				yyToState = yyCheck[yyPos] == yyLeft ? yyNext[yyPos] : yyGotoDefault[yyLeft - 56];
			}

			_yyValue = null;

			switch (yyRuleState)
			{
				case 1:					// accept
					return 0;
				case 2:	// Start : LexerPattern

				{
					return m_this.parseStart ((org.yuanheng.cookcc.lexer.LexerPattern)yyGetValue (1));
				}
				case 28: break;
				case 3:	// LexerPattern : Patterns

				{
					_yyValue = m_this.parseLexerPattern ((org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (1));
				}
				case 29: break;
				case 4:	// LexerPattern : Patterns DOLLAR

				{
					_yyValue = m_this.parseLexerPatternEol ((org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (1));
				}
				case 30: break;
				case 5:	// LexerPattern : Patterns SLASH Patterns

				{
					_yyValue = m_this.parseLexerPattern ((org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (1), (org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (3));
				}
				case 31: break;
				case 6:	// LexerPattern : Patterns SLASH Patterns DOLLAR

				{
					_yyValue = m_this.parseLexerPatternEol ((org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (1), (org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (3));
				}
				case 32: break;
				case 7:	// LexerPattern : EOF

				{
					_yyValue = m_this.parseEOFLexerPattern ();
				}
				case 33: break;
				case 8:	// LexerPattern : Patterns EOF

				{
					_yyValue = m_this.parseEOFLexerPattern ((org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (1));
				}
				case 34: break;
				case 9:	// LexerPattern : Patterns SLASH EOF

				{
					_yyValue = m_this.parseEOFTrailLexerPattern ((org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (1));
				}
				case 35: break;
				case 10:	// Patterns : Pattern

				{
					_yyValue = m_this.parsePatterns ((org.yuanheng.cookcc.lexer.Pattern)yyGetValue (1));
				}
				case 36: break;
				case 11:	// Patterns : Patterns Pattern

				{
					_yyValue = m_this.parsePatterns ((org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (1), (org.yuanheng.cookcc.lexer.Pattern)yyGetValue (2));
				}
				case 37: break;
				case 12:	// Patterns : Patterns OR Patterns

				{
					_yyValue = m_this.parseOrPattern ((org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (1), (org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (3));
				}
				case 38: break;
				case 13:	// Pattern : LPAREN Patterns RPAREN

				{
					_yyValue = m_this.parseParenPattern ((org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (2));
				}
				case 39: break;
				case 14:	// Pattern : LGROUP Patterns RPAREN

				{
					_yyValue = m_this.parseGroupPattern ((java.lang.String)yyGetValue (1), (org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (2));
				}
				case 40: break;
				case 15:	// Pattern : LFLAGS Patterns RPAREN

				{
					_yyValue = m_this.parseFlagsPattern ((java.lang.Boolean)yyGetValue (1), (org.yuanheng.cookcc.lexer.ChainPattern)yyGetValue (2));
				}
				case 41: break;
				case 16:	// Pattern : LQUOTE Patterns RQUOTE

				{
					_yyValue = m_this.parseQuotePattern ((org.yuanheng.cookcc.lexer.Pattern)yyGetValue (2));
				}
				case 42: break;
				case 17:	// Pattern : CHAR

				{
					_yyValue = m_this.parseCharPattern ((java.lang.Integer)yyGetValue (1));
				}
				case 43: break;
				case 18:	// Pattern : DOT

				{
					_yyValue = m_this.parseDotPattern ((boolean[])yyGetValue (1));
				}
				case 44: break;
				case 19:	// Pattern : Pattern STAR

				{
					_yyValue = m_this.parseStarPattern ((org.yuanheng.cookcc.lexer.Pattern)yyGetValue (1));
				}
				case 45: break;
				case 20:	// Pattern : Pattern PLUS

				{
					_yyValue = m_this.parsePlusPattern ((org.yuanheng.cookcc.lexer.Pattern)yyGetValue (1));
				}
				case 46: break;
				case 21:	// Pattern : Pattern QUESTION

				{
					_yyValue = m_this.parseQuestionPattern ((org.yuanheng.cookcc.lexer.Pattern)yyGetValue (1));
				}
				case 47: break;
				case 22:	// Pattern : Pattern REPEAT

				{
					_yyValue = m_this.parseRepeatPattern ((org.yuanheng.cookcc.lexer.Pattern)yyGetValue (1), (org.yuanheng.cookcc.lexer.Repeat)yyGetValue (2));
				}
				case 48: break;
				case 23:	// Pattern : CharGroup

				{
					_yyValue = m_this.parseCCLPattern ((boolean[])yyGetValue (1));
				}
				case 49: break;
				case 24:	// CharGroup : CHARCLASS

				{
					_yyValue = m_this.parseCharGroup ((boolean[])yyGetValue (1));
				}
				case 50: break;
				case 25:	// CharGroup : CharGroup CCMINUS CharGroup

				{
					_yyValue = m_this.parseCharGroupMinus ((boolean[])yyGetValue (1), (boolean[])yyGetValue (3));
				}
				case 51: break;
				case 26:	// CharGroup : CharGroup CCADD CharGroup

				{
					_yyValue = m_this.parseCharGroupMerge ((boolean[])yyGetValue (1), (boolean[])yyGetValue (3));
				}
				case 52: break;
				default:
					throw new IOException ("Internal error in PatternScanner parser.");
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
		return token >= 0 && token <= 274 && !lookahead.reserved ? YYParserTables.s_yyEcs[token] : 2;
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
		return terminal < 0 || terminal > 274 || (terminal > 1 && terminal <= 4) || YYParserTables.s_yyEcs[terminal] == 2;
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
				if (yyToState >= 39)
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
				int yyLeft = yyLhs[yyRuleState] + 34;
				int yyPos = yyBase[yyLeft] + yyFromState;
				yyToState = yyCheck[yyPos] == yyLeft ? yyNext[yyPos] : yyGotoDefault[yyLeft - 56];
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
		int[] tokens = new int[274 + 1];
		int count = 0;
		if (m_yyTop >= 0)
		{
			for (int i = 0; i <= 274; ++i)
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
		else if (terminal < 0 || terminal > 274)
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


	private final org.yuanheng.cookcc.lexer.PatternParser m_this = (org.yuanheng.cookcc.lexer.PatternParser)this;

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
		if ("SQUOTE".equals (state))
		{
			begin (SQUOTE);
			return;
		}
		if ("DQUOTE".equals (state))
		{
			begin (DQUOTE);
			return;
		}
		if ("CCLSTATE".equals (state))
		{
			begin (CCLSTATE);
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
		if ("SQUOTE".equals (state))
		{
			yyPushLexerState (SQUOTE);
			return;
		}
		if ("DQUOTE".equals (state))
		{
			yyPushLexerState (DQUOTE);
			return;
		}
		if ("CCLSTATE".equals (state))
		{
			yyPushLexerState (CCLSTATE);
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
 * cases = 59
 * table = compressed
 * ecs = 48
 * states = 201
 * max symbol value = 65536
 *
 * memory usage:
 * full table = 13172937
 * ecs table = 75185
 * next = 837
 * check = 837
 * default = 214
 * meta = 48
 * compressed table = 67687
 *
 * parser properties:
 * symbols = 25
 * max terminal = 274
 * used terminals = 22
 * non-terminals = 6
 * rules = 26
 * shift/reduce conflicts = 0
 * reduce/reduce conflicts = 0
 *
 * memory usage:
 * ecs table = 1367
 * compressed table = 637
 */
}
