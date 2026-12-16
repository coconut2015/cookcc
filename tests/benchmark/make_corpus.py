#!/usr/bin/env python3
#
# Builds a benchmark input from real text files: Python scripts, Markdown and
# Java code, about a third of the size each.  Only ASCII files are used, and
# never a file with a \0, since lexer input is text.  Files are taken in sorted
# order, and repeated if a source has too little text, so the output is the
# same on every run with the same sources.
#
# Usage: make_corpus.py out.txt size_mb python_dir markdown_dir java_dir

import os
import sys


def read_sources (root, ext):
    files = []
    for folder, dirs, names in os.walk (root):
        dirs.sort ()
        for name in sorted (names):
            if name.endswith (ext):
                path = os.path.join (folder, name)
                try:
                    with open (path, 'rb') as f:
                        data = f.read ()
                except OSError:
                    continue
                if data and all (0 < b < 0x80 for b in data):
                    files.append (data)
    return files


def take (files, size):
    out = []
    total = 0
    while total < size:
        for data in files:
            out.append (data)
            total += len (data)
            if total >= size:
                break
    return b''.join (out)[:size]


def main ():
    out, size_mb = sys.argv[1], int (sys.argv[2])
    part = size_mb * 1024 * 1024 // 3
    chunks = []
    for root, ext in ((sys.argv[3], '.py'), (sys.argv[4], '.md'), (sys.argv[5], '.java')):
        files = read_sources (root, ext)
        if not files:
            sys.exit ('no ASCII ' + ext + ' files in ' + root)
        print (ext, len (files), 'files,', sum (len (f) for f in files) // 1024, 'KB')
        chunks.append (take (files, part))
    with open (out, 'wb') as f:
        for chunk in chunks:
            f.write (chunk)


main ()
