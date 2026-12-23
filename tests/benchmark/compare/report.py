#!/usr/bin/env python3
#
# Prints the results of run.sh as Markdown tables.
#
# Usage: report.py work_directory results_name

import glob
import json
import os
import statistics
import sys

sys.stdout.reconfigure (encoding='utf-8')
work, name = sys.argv[1:3]
base = os.path.join (work, 'results', name)

RUNTIMES = {'antlr-char': 'antlr4-runtime-*.jar'}
PACKAGES = {'re2c-byte': 're2cbyte', 're2c-char': 're2cchar', 'handwritten-byte': 'handbyte', 'handwritten-char': 'handchar',
            'jflex-char': 'jflexsql', 'antlr-char': 'antlrsql', 'javacc-char': 'javaccsql'}


def size (lexer):
    if lexer == 'regex-char':
        files = [os.path.join (work, 'classes', 'bench', 'RegexSql.class')]
    else:
        package = PACKAGES.get (lexer, lexer.replace ('-', ''))
        files = glob.glob (os.path.join (work, 'classes', package, '*.class'))
    text = '%d KB' % round (sum (os.path.getsize (f) for f in files) / 1024)
    if lexer in RUNTIMES:
        jar = glob.glob (os.path.join (work, 'lib', RUNTIMES[lexer]))[0]
        text += ' + %d KB' % round (os.path.getsize (jar) / 1024)
    return text


def table (header, rows):
    print ('| ' + ' | '.join (header) + ' |')
    print ('|---' * len (header) + '|')
    for row in rows:
        print ('| ' + ' | '.join (row) + ' |')
    print ()


def memory (value, unit, divisor):
    return '-' if value is None else '%.1f %s' % (value / divisor, unit)


results = {}
lexers = []
inputs = []
for part in ('scan', 'small'):
    with open ('%s-%s.json' % (base, part), encoding='utf-8') as f:
        for r in json.load (f):
            lexer = r['params']['lexer']
            source = os.path.basename (r['params'].get ('input', ''))
            if lexer not in lexers:
                lexers.append (lexer)
            if part == 'scan' and source not in inputs:
                inputs.append (source)
            alloc = [m['score'] for k, m in r['secondaryMetrics'].items () if k.endswith ('gc.alloc.rate.norm')]
            # on JDK 8, JMH does not see what the measured thread allocates
            if r['jdkVersion'].startswith ('1.8'):
                alloc = []
            results[(r['benchmark'].split ('.')[-1], source, lexer)] = (
                r['primaryMetric']['score'], r['primaryMetric']['scoreError'], alloc[0] if alloc else None)

starts = {}
with open (base + '-startup.txt') as f:
    for line in f:
        lexer, time = line.split ()
        starts.setdefault (lexer, []).append (int (time))


def score (key):
    value, error, alloc = results[key]
    return '%.1f ± %.1f' % (value, float (error))


header = ['Lexer'] + ['%s, %s (ms)' % (source, mode) for source in inputs for mode in ('tokens', 'with text')]
table (header, [[lexer] + [score ((mode, source, lexer)) for source in inputs for mode in ('scan', 'scanText')] for lexer in lexers])

small_input = [k[1] for k in results if k[0] == 'small'][0]
rows = []
for lexer in lexers:
    value, error, alloc = results[('small', small_input, lexer)]
    rows.append ([lexer, '%.0f ± %.0f' % (value, float (error)), memory (alloc, 'KB', 1024),
                  memory (results[('scan', inputs[0], lexer)][2], 'MB', 1048576),
                  '%.1f ms' % (statistics.median (starts[lexer]) / 1000), size (lexer)])
table (['Lexer', 'Short statement (ns)', 'Memory for it', 'Memory for ' + inputs[0], 'First statement in a new JVM', 'Classes'], rows)
