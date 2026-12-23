#!/usr/bin/env python3
#
# Draws the SVG bar charts of the documentation from the results of run.sh.  It
# uses the last input that was measured.
#
# Usage: charts.py work_directory results_name output_directory

import os
import sys

from results import Results

work, name, out = sys.argv[1:4]
results = Results (work, name)
source = results.inputs[-1]

NAMES = {'cookcc-char-ecs': 'CookCC (ecs)', 'cookcc-char-compressed': 'CookCC (compressed)', 'jflex-char': 'JFlex',
         're2c-char': 're2c', 'antlr-char': 'ANTLR 4', 'javacc-char': 'JavaCC', 'regex-char': 'java.util.regex',
         'handwritten-char': 'Handwritten'}
FORMATS = {'cookcc-byte-ecs': 'Bytes, ecs', 'cookcc-byte-full': 'Bytes, full', 'cookcc-byte-compressed': 'Bytes, compressed',
           'cookcc-char-ecs': 'Characters, ecs', 'cookcc-char-compressed': 'Characters, compressed'}

WIDTH, LEFT, RIGHT, TOP, ROW, BAR = 720, 170, 60, 44, 30, 16


def step (top):
    unit = 1
    while True:
        for s in (unit, 2 * unit, 5 * unit):
            if top / s <= 5:
                return s
        unit *= 10


def label (value, digits):
    text = '%.*f' % (digits, value)
    return '&lt;1' if value > 0 and float (text) == 0 else text


def chart (file_name, title, unit, rows, digits=0, longer=False):
    """rows: name, whether it is highlighted, and the value"""
    rows = sorted (rows, key=lambda row: row[2], reverse=longer)
    bottom = TOP + ROW * len (rows)
    largest = max (row[2] for row in rows)
    scale = (WIDTH - LEFT - RIGHT) / largest
    svg = ['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 %d %d" width="%d" height="%d"'
           ' font-family="system-ui, \'Segoe UI\', Helvetica, Arial, sans-serif" font-size="13" fill="#191919">'
           % (WIDTH, bottom + 26, WIDTH, bottom + 26),
           '<title>%s (%s)</title>' % (title, unit),
           '<rect width="100%" height="100%" fill="#ffffff"/>',
           '<text x="0" y="18" font-size="15" font-weight="600">%s<tspan font-weight="400" font-size="13" fill="#666666" dx="8">'
           '%s, %s is better</tspan></text>' % (title, unit, 'longer' if longer else 'shorter')]
    tick = 0
    while tick <= largest:
        x = LEFT + tick * scale
        svg.append ('<line x1="%.1f" x2="%.1f" y1="%d" y2="%d" stroke="%s"/>' % (x, x, TOP, bottom, '#e7e7e7' if tick else '#c2c2c2'))
        svg.append ('<text x="%.1f" y="%d" text-anchor="middle" font-size="12" fill="#666666">%d</text>' % (x, bottom + 18, tick))
        tick += step (largest)
    for i, (name, own, value) in enumerate (rows):
        y = TOP + ROW * i + (ROW - BAR) // 2
        weight = ' font-weight="600"' if own else ''
        width = value * scale
        corner = min (4, width)
        svg.append ('<text x="%d" y="%.1f" text-anchor="end"%s>%s</text>' % (LEFT - 10, y + 12.5, weight, name))
        if width >= 0.5:
            svg.append ('<path fill="%s" d="M%d %dh%.1fq%.1f 0 %.1f %.1fv%.1fq0 %.1f -%.1f %.1fh-%.1fz"/>'
                        % ('#257de0' if own else '#b4b4b4', LEFT, y, width - corner, corner, corner, corner,
                           BAR - 2 * corner, corner, corner, corner, width - corner))
        svg.append ('<text x="%.1f" y="%.1f"%s>%s</text>' % (LEFT + width + 7, y + 12.5, weight, label (value, digits)))
    svg.append ('</svg>')
    os.makedirs (out, exist_ok=True)
    with open (os.path.join (out, 'performance-%s.svg' % file_name), 'w', encoding='utf-8', newline='\n') as f:
        f.write ('\n'.join (svg) + '\n')
    # for the alternative texts of the images
    print (file_name + ':', ', '.join ('%s %s' % (name, label (value, digits).replace ('&lt;', 'less than ')) for name, own, value in rows))


def rows (value):
    return [(NAMES[lexer], lexer.startswith ('cookcc'), value (lexer)) for lexer in NAMES]


def speed (mode, lexer):
    # characters per ms, to millions of characters (MB) per second
    return results.lengths[source] / results.time (mode, source, lexer)[0] / 1000


chart ('tokens', 'Tokens only', 'MB per second', rows (lambda lexer: speed ('scan', lexer)), longer=True)
chart ('text', 'With the text of each token', 'MB per second', rows (lambda lexer: speed ('scanText', lexer)), longer=True)
chart ('memory', 'Memory allocated for 8 MB of input', 'MB', rows (lambda lexer: results.memory['scan', source, lexer] / 1048576))
chart ('short', 'One short statement', 'microseconds', rows (lambda lexer: results.time ('small', '', lexer)[0] / 1000), digits=2)
chart ('startup', 'First statement in a new JVM', 'milliseconds', rows (lambda lexer: results.starts[lexer] / 1000), digits=1)
chart ('formats-speed', 'Speed of each table format', 'MB per second',
       [(FORMATS[lexer], True, speed ('scan', lexer)) for lexer in FORMATS], longer=True)
chart ('formats-size', 'Class size of each table format', 'KB', [(FORMATS[lexer], True, results.size (lexer)[0] / 1024) for lexer in FORMATS])
chart ('size', 'Size of the classes', 'KB, with the runtime library', rows (lambda lexer: sum (results.size (lexer)) / 1024))
