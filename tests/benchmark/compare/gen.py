#!/usr/bin/env python3
#
# Writes the same SQL lexer for each tool.  The keywords are those of
# ../sql.xcc.  All of the lexers number the tokens in the same way: 0 for the
# end of the input, then the keywords, then the tokens in OTHERS.
#
# Usage: gen.py output_dir

import os
import re
import sys

HERE = os.path.dirname (os.path.abspath (__file__))
OUT = sys.argv[1]

with open (os.path.join (HERE, '..', 'sql.xcc'), encoding='utf-8') as f:
    KEYWORDS = re.findall (r'<pattern><!\[CDATA\["([a-z]+)"\]\]>', f.read ())

# name, then the pattern for CookCC, JFlex, ANTLR, JavaCC and re2c
OTHERS = [
    ('ID', '[a-zA-Z_][a-zA-Z0-9_]*', '[a-zA-Z_][a-zA-Z0-9_]*', '[a-zA-Z_] [a-zA-Z0-9_]*',
     '["a"-"z","A"-"Z","_"] (["a"-"z","A"-"Z","0"-"9","_"])*', '[a-zA-Z_][a-zA-Z0-9_]*'),
    ('INT', '[0-9]+', '[0-9]+', '[0-9]+', '(["0"-"9"])+', '[0-9]+'),
    ('DEC', '[0-9]+"."[0-9]*([eE][+-]?[0-9]+)?', '[0-9]+"."[0-9]*([eE][+-]?[0-9]+)?',
     "[0-9]+ '.' [0-9]* ([eE] [+\\-]? [0-9]+)?",
     '(["0"-"9"])+ "." (["0"-"9"])* (["e","E"] (["+","-"])? (["0"-"9"])+)?',
     '[0-9]+"."[0-9]*([eE][+-]?[0-9]+)?'),
    ('STR', r'\x27([^\x27\n]|\x27\x27)*\x27', r'\x27([^\x27\n]|\x27\x27)*\x27',
     r"'\'' (~['\n] | '\'\'')* '\''", r'''"'" (~["'","\n"] | "''")* "'"''', r'''['] ([^'\n] | "''")* [']'''),
    ('COMMENT', r'"--"[^\n]*', r'"--"[^\n]*', r"'--' ~[\n]*", r'"--" (~["\n"])*', r'"--"[^\n]*'),
    ('WS', r'[ \t\r\n]+', r'[ \t\r\n]+', r'[ \t\r\n]+', r'([" ","\t","\r","\n"])+', r'[ \t\r\n]+'),
]
for name, text in (('LE', '<='), ('GE', '>='), ('NE1', '<>'), ('NE2', '!='), ('CONCAT', '||'), ('CAST', '::')):
    quoted = '"' + text + '"'
    OTHERS.append ((name, quoted, quoted, "'" + text + "'", quoted, quoted))
OTHERS.append (('OTHER', '.', '[^\\n]', '~[\\n]', '~["\\n"]', '[^\\n]'))

FIRST_OTHER = len (KEYWORDS) + 1


def write (path, text):
    path = os.path.join (OUT, path)
    os.makedirs (os.path.dirname (path), exist_ok=True)
    with open (path, 'w', encoding='utf-8', newline='\n') as f:
        f.write (text)


def rules (column, keyword, other):
    lines = [keyword % (word, i + 1) for i, word in enumerate (KEYWORDS)]
    lines += [other % (o[column], FIRST_OTHER + i) for i, o in enumerate (OTHERS)]
    return '\n'.join (lines) + '\n'


def cookcc ():
    rule = '<rule><pattern><![CDATA[%s]]></pattern><action>return %d;</action></rule>'
    write ('grammars/sql.xcc', '<?xml version="1.0" encoding="UTF-8"?>\n<cookcc main="false">\n<lexer>\n'
           + rules (1, rule.replace ('%s', '"%s"'), rule)
           + '<rule><pattern><![CDATA[<<EOF>>]]></pattern><action>return 0;</action></rule>\n</lexer>\n</cookcc>\n')


def jflex ():
    write ('grammars/Sql.flex', 'package jflexsql;\n%%\n%public\n%class Sql\n%unicode\n%type int\n%function next\n%%\n'
           + rules (2, '"%s" { return %d; }', '%s { return %d; }')
           + '<<EOF>> { return 0; }\n')


def antlr ():
    # ANTLR numbers the tokens in the order of the rules
    text = 'lexer grammar AntlrSql;\n'
    for word in KEYWORDS:
        text += "K_%s : '%s';\n" % (word.upper (), word)
    for o in OTHERS:
        text += '%s : %s;\n' % (o[0], o[3])
    write ('grammars/AntlrSql.g4', text)


def javacc ():
    # JavaCC numbers the tokens in the order of the declarations
    tokens = ['<K_%s: "%s">' % (word.upper (), word) for word in KEYWORDS]
    tokens += ['<%s: %s>' % (o[0], o[4]) for o in OTHERS]
    write ('grammars/Sql.jj', 'options\n{\n    STATIC = false;\n    UNICODE_INPUT = true;\n'
           '    KEEP_LINE_COLUMN = false;\n    JDK_VERSION = "1.8";\n}\n'
           'PARSER_BEGIN (Sql)\npackage javaccsql;\npublic class Sql\n{\n}\nPARSER_END (Sql)\n'
           'TOKEN :\n{\n    ' + '\n  | '.join (tokens) + '\n}\n')


def template (name, package, char):
    with open (os.path.join (HERE, 'src', name), encoding='utf-8') as f:
        text = f.read ()
    text = text.replace ('@PACKAGE@', package)
    if char:
        subst = {'@TYPE@': 'char', '@INPUT@': 'Reader', '@GET@': '@', '@TEXT@': 'new String (m_buffer, m_start, m_end - m_start)'}
    else:
        subst = {'@TYPE@': 'byte', '@INPUT@': 'InputStream', '@GET@': '(@ & 0xff)',
                 '@TEXT@': 'new String (m_buffer, m_start, m_end - m_start, StandardCharsets.ISO_8859_1)'}
    get = subst.pop ('@GET@')
    text = text.replace ('@GETBUF@', get.replace ('@', 'buffer[pos]'))
    text = re.sub (r'@GET\(([^()]*)\)', lambda m: get.replace ('@', 'm_buffer[' + m.group (1) + ']'), text)
    for key, value in subst.items ():
        text = text.replace (key, value)
    return text


def handwritten ():
    for package, char in (('handbyte', False), ('handchar', True)):
        text = template ('Handwritten.java.in', package, char)
        for i, o in enumerate (OTHERS):
            text = text.replace ('@%s@' % o[0], str (FIRST_OTHER + i))
        write ('java/%s/Sql.java' % package, text)


def re2c ():
    # With the keywords as rules, the method for this grammar is larger than the
    # 64 KB that a Java method can have, so they are looked up in a table.
    for package, char in (('re2cbyte', False), ('re2cchar', True)):
        text = template ('Re2c.re.in', package, char)
        lines = rules (5, '"%s" %d', '%s { m_end = yycursor; return %d; }').splitlines ()[len (KEYWORDS):]
        lines[0] = lines[0].replace ('return %d;' % FIRST_OTHER, 'return KeywordTable.find (m_buffer, m_start, m_end);')
        text = text.replace ('@RULES@', '\n'.join ('            ' + line for line in lines))
        write ('grammars/%s.re' % package, text)
        os.makedirs (os.path.join (OUT, 'java', package), exist_ok=True)


def keywords ():
    write ('java/bench/Keywords.java', 'package bench;\n\npublic class Keywords\n{\n    public final static String[] WORDS =\n    {\n        '
           + ', '.join ('"%s"' % word for word in KEYWORDS) + '\n    };\n}\n')


# name, generated class, the input it reads, and the calls for the next token,
# its length and its text
BYTES = 'new ByteArrayInputStream (bytes)'
CHARS = 'new StringReader (text)'
COOKCC = ('m_lexer.yyLex ()', 'm_lexer.yyLength ()', 'm_lexer.yyText ()')
OWN = ('m_lexer.next ()', 'm_lexer.length ()', 'm_lexer.text ()')
ADAPTERS = [
    ('cookcc-byte-ecs', 'cookccbyteecs.Sql', BYTES) + COOKCC,
    ('cookcc-byte-full', 'cookccbytefull.Sql', BYTES) + COOKCC,
    ('cookcc-byte-compressed', 'cookccbytecompressed.Sql', BYTES) + COOKCC,
    ('re2c-byte', 're2cbyte.Sql', BYTES) + OWN,
    ('handwritten-byte', 'handbyte.Sql', BYTES) + OWN,
    ('cookcc-char-ecs', 'cookcccharecs.Sql', CHARS) + COOKCC,
    ('cookcc-char-compressed', 'cookcccharcompressed.Sql', CHARS) + COOKCC,
    ('jflex-char', 'jflexsql.Sql', CHARS, 'm_lexer.next ()', 'm_lexer.yylength ()', 'm_lexer.yytext ()'),
    ('re2c-char', 're2cchar.Sql', CHARS) + OWN,
    ('antlr-char', 'antlrsql.AntlrSql', 'org.antlr.v4.runtime.CharStreams.fromReader (new StringReader (text))',
     'Math.max (0, (m_token = m_lexer.nextToken ()).getType ())',
     'm_token.getStopIndex () - m_token.getStartIndex () + 1', 'm_token.getText ()', 'org.antlr.v4.runtime.Token'),
    ('javacc-char', 'javaccsql.SqlTokenManager', 'new javaccsql.SimpleCharStream (new StringReader (text))',
     '(m_token = m_lexer.getNextToken ()).kind', 'm_token.image.length ()', 'm_token.image', 'javaccsql.Token'),
    ('regex-char', 'bench.RegexSql', 'text') + OWN,
    ('handwritten-char', 'handchar.Sql', CHARS) + OWN,
]


def adapters ():
    cases = ''
    for name, lexer, source, next_call, length, text, *token in ADAPTERS:
        adapter = 'Lexer_' + name.replace ('-', '_')
        cases += '            case "%s":\n                return new %s (bytes, text);\n' % (name, adapter)
        write ('java/bench/%s.java' % adapter, '''package bench;

import java.io.*;

class %s extends BenchLexer
{
    private final %s m_lexer;
%s
    %s (byte[] bytes, String text) throws IOException
    {
        m_lexer = new %s (%s);%s
    }

    public int next () throws IOException
    {
        return %s;
    }

    public int length ()
    {
        return %s;
    }

    public String text ()
    {
        return %s;
    }
}
''' % (adapter, lexer, '    private %s m_token;\n' % token[0] if token else '', adapter, lexer,
       '' if lexer.startswith ('cookcc') else source,
       '\n        m_lexer.setInput (%s);' % source if lexer.startswith ('cookcc') else '',
       next_call, length, text))
    write ('java/bench/Lexers.java', '''package bench;

import java.io.IOException;

public class Lexers
{
    public final static String[] NAMES =
    {
        %s
    };

    /** Creates a lexer that reads the bytes or the text, which are the same. */
    public static BenchLexer create (String name, byte[] bytes, String text) throws IOException
    {
        switch (name)
        {
%s            default:
                throw new IllegalArgumentException (name);
        }
    }

    public static void main (String[] args)
    {
        System.out.println (String.join (",", NAMES));
    }
}
''' % (', '.join ('"%s"' % a[0] for a in ADAPTERS), cases))


print (len (KEYWORDS), 'keywords,', len (OTHERS), 'other tokens')
cookcc ()
jflex ()
antlr ()
javacc ()
handwritten ()
re2c ()
keywords ()
adapters ()
