#!/usr/bin/env python3
#
# Writes the same SQL parser for each tool, three times: "none" only checks the
# syntax, "tree" also builds a tree, and "text" is "tree" together with a lexer.
# The first two get their tokens from an array.
#
# Usage: gen.py output_dir

import os
import re
import sys

import grammar


def token (word):
    # JavaCC has a constant with the name DEFAULT
    return 'DEFAULT_' if word == 'default' else word.upper ()


HERE = os.path.dirname (os.path.abspath (__file__))
OUT = sys.argv[1]

KEYWORDS = grammar.TOKENS
# the token numbers of Tokens.java: 0 is the end of the input.  No rule uses
# OTHER, which is any character that starts no other token.
NAMES = [token (word) for word in KEYWORDS] + [name for name, _ in grammar.PUNCTUATION] + grammar.VALUES + ['OTHER']
# the tokens with a text, for CookCC and JFlex
PATTERNS = [('ID', '[a-zA-Z_][a-zA-Z0-9_]*'), ('INT', '[0-9]+'), ('DEC', '[0-9]+"."[0-9]*([eE][+-]?[0-9]+)?'),
            ('STR', r'\x27([^\x27\n]|\x27\x27)*\x27')]
RULES = grammar.rules ()
LEFTS = list (dict.fromkeys (rule[0] for rule in RULES))
# the parser of each tool that gets its tokens from an array
VARIANTS = ('none', 'tree')
# the table formats of CookCC
TABLES = ('ecs', 'compressed')


def write (path, text):
    path = os.path.join (OUT, path)
    os.makedirs (os.path.dirname (path), exist_ok=True)
    with open (path, 'w', encoding='utf-8', newline='\n') as f:
        f.write (text)


def read (name):
    with open (os.path.join (HERE, 'src', name), encoding='utf-8') as f:
        return f.read ()


def without_tree (text):
    """Replaces each call that builds a part of the tree with null."""
    text = re.sub (r'Tree\.statement \([^;]*\);', '', text)
    while True:
        match = re.search (r'\bTree\.\w+ \(', text)
        if not match:
            return text
        end, depth = match.end (), 1
        while depth:
            depth += {'(': 1, ')': -1}.get (text[end], 0)
            end += 1
        text = text[:match.start ()] + 'null' + text[end:]


def code (rule, value):
    """The code of a rule.  value (n) is the code for the symbol n, without a cast."""
    def replace (match):
        n = int (match.group (1))
        kind = 'String' if rule[1][n - 1] in grammar.VALUES else 'Node'
        return '((%s)%s)' % (kind, value (n))
    return re.sub (r'\$(\d+)', replace, rule[3])


def number_table (name, end, prefix):
    write ('java/bench/%s.java' % name, 'package bench;\n\nclass %s\n{\n    /** The numbers that the tool gives to the tokens. */\n'
           '    final static int[] TABLE =\n    {\n        %s\n    };\n}\n' % (name, ', '.join ([end] + [prefix + n for n in NAMES])))


def cookcc ():
    lexer = '<lexer>\n'
    for word in KEYWORDS:
        lexer += '<rule><pattern>"%s"</pattern><action>return %s;</action></rule>\n' % (word, token (word))
    for name, text in grammar.PUNCTUATION:
        lexer += '<rule><pattern><![CDATA["%s"]]></pattern><action>return %s;</action></rule>\n' % (text, name)
    for name, pattern in PATTERNS:
        lexer += '<rule><pattern><![CDATA[%s]]></pattern><action>_yyValue = yyText (); return %s;</action></rule>\n' % (pattern, name)
    lexer += '<rule><pattern><![CDATA["--"[^\\n]*]]></pattern><pattern><![CDATA[[ \\t\\r\\n]+]]></pattern><action></action></rule>\n'
    lexer += '<rule><pattern>.</pattern><action>return OTHER;</action></rule>\n'
    lexer += '<rule><pattern><![CDATA[<<EOF>>]]></pattern><action>return 0;</action></rule>\n</lexer>\n'
    for variant in ('none', 'tree', 'text'):
        text = '<?xml version="1.0" encoding="UTF-8"?>\n<cookcc main="false">\n<tokens>%s</tokens>\n' % ' '.join (
            n for n in NAMES if n not in ' '.join (names for _, names in grammar.PRECEDENCE).split ())
        for kind, names in grammar.PRECEDENCE:
            text += '<tokens type="%s">%s</tokens>\n' % (kind, names)
        if variant == 'text':
            text += lexer
        text += '<parser start="start">\n<grammar rule="start"><rhs>script</rhs><action>return 0;</action></grammar>\n'
        for left in LEFTS:
            text += '<grammar rule="%s">\n' % left
            for rule in RULES:
                if rule[0] == left:
                    text += '<rhs%s>%s</rhs>' % (' precedence="%s"' % rule[2] if rule[2] else '', ' '.join (rule[1]))
                    if variant != 'none':
                        value = code (rule, lambda n: '$%d' % n) or ('$1' if rule[1] else 'null')
                        text += '<action>$$ = %s;</action>' % value
                    text += '\n'
            text += '</grammar>\n'
        text += '</parser>\n<code name="classheader">import bench.*;</code>\n</cookcc>\n'
        write ('grammars/cookcc%s.xcc' % variant, text)
    for table in TABLES:
        cookcc_classes ('CookCC', table, 'cookcc%s' + table + '.Sql')


def cookcc_classes (name, table, parser):
    """Writes the classes that run a parser of CookCC.  parser has %s for the variant."""
    name += table.capitalize ()
    files = [('', 'CookCC'), ('_text', 'CookCCText')] + [('_' + variant, 'CookCCTokens') for variant in VARIANTS]
    for suffix, source in files:
        text = read (source + '.java.in').replace ('@NAME@', name).replace ('@PARSER@', parser.replace ('%s', suffix[1:]))
        text = text.replace ('@VARIANT@', suffix[1:]).replace ('@NUMBERS@', ', '.join (['0'] + NAMES))
        write ('java/bench/%s%s.java' % (name, suffix), text)


def annotations ():
    """The same grammar as cookcc (), as Java annotations.  Each rule needs a method there."""
    def lex (patterns, method):
        return '    @Lexs (patterns = {\n        %s\n    })\n    %s\n\n' % (',\n        '.join (
            '@Lex (pattern = "%s"%s)' % (pattern.replace ('\\', '\\\\').replace ('"', '\\"'), ', token = "%s"' % name if name else '')
            for name, pattern in patterns), method)

    def annotation (rule, args=''):
        text = '@Rule (lhs = "%s", rhs = "%s"' % (rule[0], ' '.join (rule[1]))
        return text + (', args = "%s"' % args if args else '') + (', precedence = "%s"' % rule[2] if rule[2] else '') + ')'

    def shared (entries, method):
        return '    @Rules (rules = {\n        %s\n    })\n    %s\n\n' % (',\n        '.join (entries), method)

    first = [n for n in NAMES if n not in ' '.join (names for _, names in grammar.PRECEDENCE).split ()]
    tokens = '    @CookCCToken\n    static enum Token\n    {\n        @TokenGroup\n        ' + ', '.join (first)
    for kind, names in grammar.PRECEDENCE:
        tokens += ',\n        @TokenGroup (type = TokenType.%s)\n        %s' % (kind.upper (), ', '.join (names.split ()))
    tokens += '\n    }\n\n'
    lexer = lex ([(token (word), '"%s"' % word) for word in KEYWORDS] + [(name, '"%s"' % text) for name, text in grammar.PUNCTUATION],
                 'protected Object parseKeyword ()\n    {\n        return null;\n    }')
    lexer += lex (PATTERNS, 'protected String parseText ()\n    {\n        return yyText ();\n    }')
    lexer += lex ([(None, '"--"[^\\n]*'), (None, '[ \\t\\r\\n]+')], 'protected void ignore ()\n    {\n    }')
    lexer += lex ([('OTHER', '.')], 'protected Object parseOther ()\n    {\n        return null;\n    }')
    lexer += lex ([('$', '<<EOF>>')], 'protected void parseEOF ()\n    {\n    }')
    start = '    @Rule (lhs = "start", rhs = "script")\n    protected int parseStart ()\n    {\n        return 0;\n    }\n\n'
    # the rules without code share a method, and so do those that only pass a value
    tree = ''
    for i, rule in enumerate (RULES):
        if rule[3]:
            args = sorted (set (map (int, re.findall (r'\$(\d+)', rule[3]))))
            parameters = ', '.join ('%s a%d' % ('String' if rule[1][n - 1] in grammar.VALUES else 'Node', n) for n in args)
            tree += '    %s\n    protected Node rule%d (%s)\n    {\n        return %s;\n    }\n\n' % (
                annotation (rule, ' '.join (map (str, args))), i + 1, parameters, re.sub (r'\$(\d+)', r'a\1', rule[3]))
    tree += shared ([annotation (rule, '1') for rule in RULES if rule[1] and not rule[3]],
                    'protected Node parsePassed (Node node)\n    {\n        return node;\n    }')
    tree += shared ([annotation (rule) for rule in RULES if not rule[1] and not rule[3]], 'protected void parseEmpty ()\n    {\n    }')
    none = shared ([annotation (rule) for rule in RULES], 'protected void parseRule ()\n    {\n    }')
    for table in TABLES:
        for variant in ('none', 'tree', 'text'):
            package = 'annotations%s%s' % (variant, table)
            # CookCC replaces this class
            write ('java/%s/Sql.java' % package, 'package %s;\n\nimport org.yuanheng.cookcc.CookCCChar;\n\npublic class Sql extends CookCCChar\n{\n}\n' % package)
            write ('java/%s/SqlGrammar.java' % package, 'package %s;\n\nimport org.yuanheng.cookcc.*;\n\nimport bench.*;\n\n'
                   '@CookCCOption (unicode = true, lexerTable = "%s", parserTable = "%s", start = "start")\n'
                   'public class SqlGrammar extends Sql\n{\n' % (package, table, table)
                   + tokens + (lexer if variant == 'text' else '') + start + (none if variant == 'none' else tree) + '}\n')
        cookcc_classes ('CookCCAnnotations', table, 'annotations%s' + table + '.SqlGrammar')


def cup ():
    for variant in VARIANTS:
        text = 'package cup%s;\nimport bench.*;\n' % variant
        text += 'terminal %s;\n' % ', '.join ([n for n in NAMES if n not in grammar.VALUES] + ['UMINUS'])
        text += 'terminal String %s;\n' % ', '.join (grammar.VALUES)
        text += 'non terminal Node %s;\n' % ', '.join (left + '_' for left in LEFTS)
        for kind, names in grammar.PRECEDENCE:
            text += 'precedence %s %s;\n' % (kind, ', '.join (names.split ()))
        text += 'start with script_;\n'
        for left in LEFTS:
            alternatives = []
            for rule in [r for r in RULES if r[0] == left]:
                value = code (rule, lambda n: 'a%d' % n) if variant == 'tree' else ''
                if variant == 'tree' and not value and rule[1]:
                    value = 'a1'
                symbols = [s + ('' if s.isupper () else '_') + (':a%d' % (i + 1) if re.search (r'\ba%d\b' % (i + 1), value) else '')
                           for i, s in enumerate (rule[1])]
                alternatives.append (' '.join (symbols) + (' {: RESULT = %s; :}' % value if value else '')
                                     + (' %prec ' + rule[2] if rule[2] else ''))
            text += '%s_ ::= %s;\n' % (left, '\n    | '.join (alternatives))
        write ('grammars/cup%s.cup' % variant, text)
        write ('java/bench/Cup_%s.java' % variant, read ('CupTokens.java.in').replace ('@VARIANT@', variant))
    number_table ('CupNumbers', 'cuptree.sym.EOF', 'cuptree.sym.')


def yacc_rules (variant):
    text = '%%\n'
    for left in LEFTS:
        alternatives = []
        for rule in [r for r in RULES if r[0] == left]:
            line = ' '.join (rule[1]) + (' %prec ' + rule[2] if rule[2] else '')
            if variant == 'tree':
                line += ' { $$ = %s; }' % (code (rule, lambda n: '$%d' % n) or ('$1' if rule[1] else 'null'))
            alternatives.append (line)
        text += '%s: %s\n    ;\n' % (left, '\n    | '.join (alternatives))
    return text + '%%\n'


def yacc_tokens ():
    text = ''.join ('%%token %s\n' % n for n in NAMES)
    return text + ''.join ('%%%s %s\n' % entry for entry in grammar.PRECEDENCE)


def bison ():
    for variant in VARIANTS:
        write ('grammars/bison%s.y' % variant, '%%language "Java"\n%%define api.package {bison%s}\n%%define api.parser.class {Parser}\n'
               '%%define api.parser.public\n%%define api.value.type {Object}\n%%code imports { import bench.*; }\n' % variant
               + yacc_tokens () + yacc_rules (variant))
        write ('java/bench/Bison_%s.java' % variant, read ('BisonTokens.java.in').replace ('@VARIANT@', variant))
    number_table ('BisonNumbers', 'bisontree.Parser.Lexer.YYEOF', 'bisontree.Parser.Lexer.')


def byacc ():
    for variant in VARIANTS:
        write ('grammars/byacc%s.y' % variant, '%{\nimport bench.*;\n%}\n' + yacc_tokens () + yacc_rules (variant) + read ('ByaccCode.java.in'))
    number_table ('ByaccNumbers', '0', 'byacctree.Parser.')


def jflex ():
    # name, options, the code for a token, and for one with a text
    tools = [('Cup', '%implements java_cup.runtime.Scanner\n%type java_cup.runtime.Symbol\n%function next_token\n',
              'return new java_cup.runtime.Symbol (cuptree.sym.%s);', 'return new java_cup.runtime.Symbol (cuptree.sym.%s, yytext ());', 'EOF'),
             ('Bison', '%implements bisontree.Parser.Lexer\n%int\n%function yylex\n%{\n    private Object m_value;\n'
              '    public Object getLVal ()\n    {\n        return m_value;\n    }\n    public void yyerror (String message)\n    {\n    }\n%}\n',
              'm_value = null; return %s;', 'm_value = yytext (); return %s;', 'YYEOF'),
             ('Byacc', '%implements bench.ByaccLexer\n%int\n%function next\n%{\n    private Object m_value;\n'
              '    public Object value ()\n    {\n        return m_value;\n    }\n%}\n',
              'm_value = null; return byacctree.Parser.%s;', 'm_value = yytext (); return byacctree.Parser.%s;', None)]
    for tool, options, plain, value, end in tools:
        text = 'package jflexsql;\n%%\n%public\n%class ' + tool + 'Lexer\n%unicode\n' + options + '%%\n'
        for word in KEYWORDS:
            text += '"%s" { %s }\n' % (word, plain % token (word))
        for name, chars in grammar.PUNCTUATION:
            text += '"%s" { %s }\n' % (chars, plain % name)
        for name, pattern in PATTERNS:
            text += '%s { %s }\n' % (pattern, value % name)
        text += '"--"[^\\n]* | [ \\t\\r\\n]+ { }\n[^] { %s }\n' % (plain % 'OTHER')
        text += '<<EOF>> { %s }\n' % (plain % end if end else 'return 0;')
        write ('grammars/%sLexer.flex' % tool, text)


def antlr ():
    text = 'lexer grammar SqlLexer;\n'
    for word in KEYWORDS:
        text += "%s : '%s';\n" % (token (word), word)
    for name, chars in grammar.PUNCTUATION:
        text += "%s : '%s';\n" % (name, chars)
    text += "ID : [a-zA-Z_] [a-zA-Z0-9_]*;\nINT : [0-9]+;\nDEC : [0-9]+ '.' [0-9]* ([eE] [+\\-]? [0-9]+)?;\n"
    text += "STR : '\\'' (~['\\n] | '\\'\\'')* '\\'';\nCOMMENT : '--' ~[\\n]* -> skip;\nWS : [ \\t\\r\\n]+ -> skip;\nOTHER : .;\n"
    write ('grammars/SqlLexer.g4', text)
    tree = read ('SqlParser.g4.in')
    write ('grammars/SqlTree.g4', tree.replace ('@NAME@', 'SqlTree'))
    # the same rules, without the code, the results and the labels
    header, _, rest = tree.partition ('// rules\n')
    rest = re.sub (r'\{[^{}]*\}', '', rest)
    rest = re.sub (r'\b(returns|locals) \[[^\]]*\]', '', rest)
    rest = re.sub (r'\b\w+=', '', rest)
    write ('grammars/SqlNone.g4', re.sub (r'@members\n\{.*?\n\}\n', '', header, flags=re.S).replace ('@NAME@', 'SqlNone') + rest)
    number_table ('AntlrNumbers', 'org.antlr.v4.runtime.Token.EOF', 'antlrsql.SqlLexer.')


def javacc ():
    tokens = ['<%s: "%s">' % (token (word), word) for word in KEYWORDS]
    tokens += ['<%s: "%s">' % entry for entry in grammar.PUNCTUATION]
    tokens += ['<ID: ["a"-"z","A"-"Z","_"] (["a"-"z","A"-"Z","0"-"9","_"])*>', '<INT: (["0"-"9"])+>',
               '<DEC: (["0"-"9"])+ "." (["0"-"9"])* (["e","E"] (["+","-"])? (["0"-"9"])+)?>',
               '<STR: "\'" (~["\'","\\n"] | "\'\'")* "\'">', '<OTHER: ~[]>']
    # the first of two matches of the same length wins
    skip = 'SKIP :\n{\n    <"--" (~["\\n"])*>\n  | <([" ","\\t","\\r","\\n"])+>\n}\n'
    for variant in ('none', 'tree', 'text'):
        text = read ('SqlParser.jj.in').replace ('@VARIANT@', variant)
        if variant == 'none':
            text = without_tree (text)
        text = text.replace ('@USER@', 'false' if variant == 'text' else 'true')
        write ('grammars/javacc%s.jj' % variant, text.replace ('@TOKENS@', skip + 'TOKEN :\n{\n    ' + '\n  | '.join (tokens) + '\n}\n'))
        if variant != 'text':
            write ('java/bench/JavaCC_%s.java' % variant, read ('JavaCCTokens.java.in').replace ('@VARIANT@', variant))
    number_table ('JavaCCNumbers', 'javacctree.SqlConstants.EOF', 'javacctree.SqlConstants.')


def handwritten ():
    tree = read ('Handwritten.java.in')
    for variant in VARIANTS:
        text = without_tree (tree) if variant == 'none' else tree
        write ('java/hand%s/Sql.java' % variant, text.replace ('@VARIANT@', variant))


def tokens ():
    text = 'package bench;\n\n/** The numbers of the tokens, before a tool gives them its own. */\npublic class Tokens\n{\n    public final static int EOF = 0;\n'
    for i, name in enumerate (NAMES):
        text += '    public final static int %s = %d;\n' % (name, i + 1)
    write ('java/bench/Tokens.java', text + '\n    public final static String[] KEYWORDS =\n    {\n        %s\n    };\n}\n'
           % ', '.join ('"%s"' % word for word in KEYWORDS))


print (len (NAMES), 'tokens,', len (RULES), 'rules')
for step in (cookcc, annotations, cup, bison, byacc, jflex, antlr, javacc, handwritten, tokens):
    step ()
