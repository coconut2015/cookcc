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
WORK, NAME = sys.argv[1:3]
BASE = os.path.join (WORK, 'results', NAME)
HUGE = 'cup, no size limit for the JIT compiler'
# the classes for "text", and the runtime library
CLASSES = {'cookcc-ecs': ['cookcctextecs/*'], 'cookcc-compressed': ['cookcctextcompressed/*'],
           'cookcc-annotations-ecs': ['annotationstextecs/*'],
           'cookcc-annotations-compressed': ['annotationstextcompressed/*'],
           'cup': ['cuptree/*', 'jflexsql/CupLexer*'], 'bison': ['bisontree/*', 'jflexsql/BisonLexer*'],
           'byacc': ['byacctree/*', 'jflexsql/ByaccLexer*'], 'antlr': ['antlrsql/SqlLexer*', 'antlrsql/SqlTree*'],
           'javacc': ['javacctext/*'], 'handwritten': ['handtree/*', 'bench/HandLexer*']}
RUNTIMES = {'cup': 'java-cup-runtime-*.jar', 'antlr': 'antlr4-runtime-*.jar'}

times = {}
for kind in ('time', 'huge'):
    for path in sorted (glob.glob ('%s-%s-*.json' % (BASE, kind))):
        with open (path, encoding='utf-8') as f:
            for r in json.load (f):
                metric = r['primaryMetric']
                mode = r['benchmark'].split ('.')[-1]
                if metric['scoreUnit'] != ('ns/op' if mode == 'small' else 'ms/op'):
                    sys.exit ('unexpected unit in %s: %s' % (path, metric['scoreUnit']))
                parser = HUGE if kind == 'huge' else r['params']['parser']
                times.setdefault ((mode, parser), []).append (metric['score'])
memory = {}
with open (BASE + '-memory.txt') as f:
    for line in f:
        mode, parser, size = line.split ()
        memory[mode, parser] = int (size)
starts = {}
with open (BASE + '-startup.txt') as f:
    for line in f:
        parser, time = line.split ()
        starts.setdefault (parser, []).append (int (time))


def table (header, rows):
    print ('| ' + ' | '.join (header) + ' |')
    print ('|---' * len (header) + '|')
    for row in rows:
        print ('| ' + ' | '.join (row) + ' |')
    print ()


def time (mode, parser, digits=0):
    values = times.get ((mode, parser))
    if not values:
        # the syntax alone is not measured without the limit
        if parser == HUGE and mode == 'none':
            return ''
        sys.exit ('no time for %s, %s' % (mode, parser))
    average = statistics.mean (values)
    return '%.*f ± %.*f' % (digits, average, digits, max (abs (value - average) for value in values))


def size (parser):
    files = [path for pattern in CLASSES[parser] for path in glob.glob (os.path.join (WORK, 'classes', pattern))]
    text = '%.0f KB' % (sum (map (os.path.getsize, files)) / 1024)
    if parser in RUNTIMES:
        runtime = glob.glob (os.path.join (WORK, 'lib', RUNTIMES[parser]))
        text += ' + %.0f KB' % (sum (map (os.path.getsize, runtime)) / 1024)
    return text


print ('Each time is the average of all JVMs, and ± the distance of the JVM that differs most.  The time of the first statement is the median.\n')
names = list (CLASSES)
table (['Parser', 'Syntax only (ms)', 'With the tree (ms)', 'Text to tree (ms)', 'Short statement (ns)'],
       [[name] + [time (mode, name) for mode in ('none', 'tree', 'text', 'small')] for name in names + [HUGE]])
table (['Parser', 'Memory: syntax only', 'With the tree', 'Text to tree', 'Short statement', 'First statement in a new JVM', 'Classes'],
       [[name] + ['%.0f MB' % (memory[mode, name] / 1048576) for mode in ('none', 'tree', 'text')]
        + ['%.1f KB' % (memory['small', name] / 1024), '%.1f ms' % (statistics.median (starts[name]) / 1000), size (name)]
        for name in names])
