#
# Reads the results of run.sh, for report.py and charts.py.

import glob
import json
import os
import re
import statistics

RUNTIMES = {'antlr-char': 'antlr4-runtime-*.jar'}
PACKAGES = {'re2c-byte': 're2cbyte', 're2c-char': 're2cchar', 'handwritten-byte': 'handbyte', 'handwritten-char': 'handchar',
            'jflex-char': 'jflexsql', 'antlr-char': 'antlrsql', 'javacc-char': 'javaccsql'}


class Results:
    """Everything is a dictionary by lexer, or by (benchmark, input, lexer)."""

    def __init__ (self, work, name):
        base = os.path.join (work, 'results', name)
        self.work = work
        self.times = {}         # benchmark, input, lexer -> the average time in each JVM
        self.memory = {}        # benchmark, input, lexer -> bytes
        self.starts = {}        # lexer -> the median time in microseconds
        self.lengths = {}       # input -> characters
        self.lexers = []

        for path in sorted (glob.glob (base + '-time-*.json')):
            for r, key in self._read (path):
                self.times.setdefault (key, []).append (r['primaryMetric']['score'])
                if key[2] not in self.lexers:
                    self.lexers.append (key[2])
        with open (base + '-memory.txt', encoding='utf-8') as f:
            for line in f:
                mode, source, lexer, size = line.rstrip ('\n').split ('\t')
                self.memory[mode, os.path.basename (source), lexer] = int (size)
        starts = {}
        with open (base + '-startup.txt') as f:
            for line in f:
                lexer, time = line.split ()
                starts.setdefault (lexer, []).append (int (time))
        self.starts = {lexer: statistics.median (times) for lexer, times in starts.items ()}
        # such as "corpus.txt: 100 tokens, 900 of 900 characters, ..."
        with open (base + '-verify.txt', encoding='utf-8') as f:
            for source, length in re.findall (r'^(.*): \d+ tokens, (\d+) of', f.read (), re.M):
                self.lengths[os.path.basename (source)] = int (length)
        self.inputs = [i for i in self.lengths if any (key[:2] == ('scan', i) for key in self.times)]

    @staticmethod
    def _read (path):
        with open (path, encoding='utf-8') as f:
            for r in json.load (f):
                mode = r['benchmark'].split ('.')[-1]
                source = '' if mode == 'small' else os.path.basename (r['params']['input'])
                yield r, (mode, source, r['params']['lexer'])

    def time (self, *key):
        """The average of all JVMs, and how far the JVM that differs most is from it."""
        times = self.times[key]
        average = statistics.mean (times)
        return average, max (abs (time - average) for time in times)

    def size (self, lexer):
        """The size of the classes, and of the runtime library that they need, in bytes."""
        if lexer == 'regex-char':
            files = [os.path.join (self.work, 'classes', 'bench', 'RegexSql.class')]
        else:
            files = glob.glob (os.path.join (self.work, 'classes', PACKAGES.get (lexer, lexer.replace ('-', '')), '*.class'))
        runtime = glob.glob (os.path.join (self.work, 'lib', RUNTIMES[lexer])) if lexer in RUNTIMES else []
        return sum (map (os.path.getsize, files)), sum (map (os.path.getsize, runtime))
