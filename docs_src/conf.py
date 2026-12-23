# Sphinx configuration for the CookCC documentation.
#
# Build with "./make.sh docs" from the repository root, or directly with
#   sphinx-build -W --keep-going -b html docs_src docs_src/_build/html
#
# Copyright (c) 2017-2026, Heng Yuan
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

import os
import posixpath

# -- Project information -----------------------------------------------------

project = 'CookCC'
copyright = '2008-2026, Heng Yuan'
author = 'Heng Yuan'

# The released version that the examples refer to.  The documentation workflow
# sets COOKCC_DOCS_RELEASE to label the development build (for example
# "1.0.0-SNAPSHOT"), and COOKCC_DOCS_GIT_REF to the branch or tag it was built
# from, for the "Edit on GitHub" links.
version = '0.4.3'
release = os.environ.get('COOKCC_DOCS_RELEASE') or version

# -- General configuration ---------------------------------------------------

extensions = ['sphinx.ext.githubpages']

templates_path = ['_templates']
source_suffix = {'.rst': 'restructuredtext'}
root_doc = 'index'
language = 'en'
exclude_patterns = ['_build', 'Thumbs.db', '.DS_Store']

# -- HTML output -------------------------------------------------------------

html_theme = 'sphinx_rtd_theme'
html_title = 'CookCC %s documentation' % release
html_static_path = ['_static']
html_css_files = [
    'theme_overrides.css',    # wrap text in wide tables in the RTD theme
]
html_theme_options = {
    'navigation_depth': 3,
    'collapse_navigation': False,
}
html_context = {
    'display_github': True,
    'github_user': 'coconut2015',
    'github_repo': 'cookcc',
    'github_version': os.environ.get('COOKCC_DOCS_GIT_REF') or 'master',
    'conf_py_path': '/docs_src/',
}
html_show_sourcelink = False
html_copy_source = False

# -- Redirects for the old page names ----------------------------------------
#
# The documentation used to be a flat list of pages.  Links to the old names
# (from search engines, README files, the Maven plugin, ...) are kept working
# by small HTML pages that forward to the new location.

redirects = {
    'TOC': 'index',
    'Command-Line': 'build/command-line',
    'Maven': 'build/maven',
    'Ant-Task': 'build/ant',
    'Lexer': 'lexer/overview',
    'Lexer-Patterns': 'lexer/patterns',
    'Lexer-Warnings': 'lexer/warnings',
    'Parser': 'parser/overview',
    'Parser-Error-Recovery': 'parser/error-recovery',
    'Input-Java': 'grammars/java-annotations',
    'Input-Java-Overview': 'grammars/java-annotations',
    'Input-Java-Lexer': 'grammars/java-annotations',
    'Input-Java-Parser': 'grammars/java-annotations',
    'Input-XML': 'grammars/xml',
    'Input-XML-Lexer': 'grammars/xml',
    'Input-XML-Parser': 'grammars/xml',
    'Input-Yacc': 'grammars/yacc',
    'Input-Encoding-Detection': 'reference/encoding-detection',
    'Output-Java': 'output/java',
    'Output-Plain': 'output/plain',
    'Output-XML': 'output/xcc',
    'output/xml': 'output/xcc',
    'Output-Yacc': 'output/yacc',
    'Troubleshooting': 'reference/troubleshooting',
    'reference/legacy': 'index',
}

REDIRECT_PAGE = '''<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Moved</title>
<link rel="canonical" href="{target}">
<meta http-equiv="refresh" content="0; url={target}">
<script>window.location.replace("{target}" + window.location.hash);</script>
</head>
<body>
<p>This page has moved to <a href="{target}">{target}</a>.</p>
</body>
</html>
'''


def write_redirects(app, exception):
    if exception is not None or app.builder.format != 'html':
        return
    for old, new in redirects.items():
        path = os.path.join(app.outdir, old + '.html')
        # the target is relative to the folder of the old page
        target = posixpath.relpath(new, posixpath.dirname(old) or '.') + '.html'
        with open(path, 'w', encoding='utf-8') as f:
            f.write(REDIRECT_PAGE.format(target=target))


def setup(app):
    app.connect('build-finished', write_redirects)
