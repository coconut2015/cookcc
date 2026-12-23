#!/usr/bin/env python3
#
# Prints the results of run.sh as Markdown tables.
#
# Usage: report.py work_directory results_name

import sys

from results import Results

sys.stdout.reconfigure (encoding='utf-8')
results = Results (*sys.argv[1:3])


def table (header, rows):
    print ('| ' + ' | '.join (header) + ' |')
    print ('|---' * len (header) + '|')
    for row in rows:
        print ('| ' + ' | '.join (row) + ' |')
    print ()


def memory (key, unit, divisor):
    return '%.1f %s' % (results.memory[key] / divisor, unit)


def size (lexer):
    classes, runtime = results.size (lexer)
    return '%.0f KB' % (classes / 1024) + (' + %.0f KB' % (runtime / 1024) if runtime else '')


print ('Each time is the average of all JVMs, and ± the distance of the JVM that differs most.\n')
first = results.inputs[0]
table (['Lexer'] + ['%s, %s (ms)' % (source, mode) for source in results.inputs for mode in ('tokens', 'with text')],
       [[lexer] + ['%.1f ± %.1f' % results.time (mode, source, lexer) for source in results.inputs for mode in ('scan', 'scanText')]
        for lexer in results.lexers])
table (['Lexer', 'Short statement (ns)', 'Memory for it', 'Memory for ' + first, 'First statement in a new JVM', 'Classes'],
       [[lexer, '%.0f ± %.0f' % results.time ('small', '', lexer), memory (('small', '', lexer), 'KB', 1024),
         memory (('scan', first, lexer), 'MB', 1048576), '%.1f ms' % (results.starts[lexer] / 1000), size (lexer)]
        for lexer in results.lexers])
