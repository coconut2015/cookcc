#!/usr/bin/env python3
#
# Copyright (c) 2026, Heng Yuan
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

"""Adds the version switcher and the "unreleased" banner to a built site.

The site holds one Sphinx build per version: the released version at the site
root and the development version under dev/.  This script

  * copies switcher.js and switcher.css to <site>/_version/,
  * writes the version list to <site>/_version/versions.js, and
  * links them from every HTML page, so that each page shows a version menu,
    and the pages of unreleased versions show a banner and are kept out of
    search engines.

It works on the HTML output, so a version's own Sphinx configuration does not
need to know about the other versions.

Usage:
  inject.py <site> <label>=<path>[:dev] ...

The first version is the default one, at the site root (path "").  Example:
  inject.py site 0.4.3= 1.0.0-SNAPSHOT=dev:dev
"""

import json
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ASSET_DIR = '_version'
MARKER = '<!-- cookcc-version-switcher -->'


def parse_versions(args):
    versions = []
    for arg in args:
        label, _, rest = arg.partition('=')
        path, _, flag = rest.partition(':')
        path = path.strip('/')
        versions.append({
            'label': label,
            'path': path + '/' if path else '',
            'dev': flag == 'dev',
        })
    if not versions or versions[0]['path'] != '':
        sys.exit('The first version must be at the site root (path "").')
    return versions


def head_tags(site, page, dev):
    """Returns the tags to add to the <head> of a page."""
    root = os.path.relpath(site, os.path.dirname(page)).replace(os.sep, '/')
    prefix = root + '/' + ASSET_DIR + '/'
    tags = [MARKER]
    if dev:
        tags.append('<meta name="robots" content="noindex">')
    tags.append('<link rel="stylesheet" href="%sswitcher.css">' % prefix)
    tags.append('<script src="%sversions.js"></script>' % prefix)
    tags.append('<script src="%sswitcher.js" defer></script>' % prefix)
    return '\n'.join(tags) + '\n'


def inject(site, version, others):
    """Adds the tags to every page of one version."""
    top = os.path.join(site, version['path'])
    count = 0
    for directory, subdirs, files in os.walk(top):
        if directory == top:
            # Other versions live under the default version's folder.
            subdirs[:] = [d for d in subdirs
                          if d != ASSET_DIR and d + '/' not in others]
        for name in files:
            if not name.endswith('.html'):
                continue
            page = os.path.join(directory, name)
            with open(page, encoding='utf-8') as f:
                html = f.read()
            # Skip the redirect stubs for old page names, and pages done earlier.
            if 'http-equiv="refresh"' in html or MARKER in html:
                continue
            at = html.find('</head>')
            if at < 0:
                continue
            html = html[:at] + head_tags(site, page, version['dev']) + html[at:]
            with open(page, 'w', encoding='utf-8') as f:
                f.write(html)
            count += 1
    return count


def main():
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    site = sys.argv[1]
    versions = parse_versions(sys.argv[2:])

    assets = os.path.join(site, ASSET_DIR)
    os.makedirs(assets, exist_ok=True)
    for name in ('switcher.js', 'switcher.css'):
        shutil.copy(os.path.join(HERE, name), assets)
    with open(os.path.join(assets, 'versions.js'), 'w', encoding='utf-8') as f:
        f.write('var COOKCC_DOC_VERSIONS = %s;\n' % json.dumps(versions, indent=2))

    others = [v['path'] for v in versions if v['path']]
    for version in versions:
        count = inject(site, version, others)
        print('%s: %d pages' % (version['label'], count))
        if count == 0:
            sys.exit('No pages found for version %s' % version['label'])


if __name__ == '__main__':
    main()
