# AGENTS.md

Rules for coding agents working in CookCC (a lexer and LALR(1) parser generator in Java). Antigravity
(`agy`, Gemini Neon) and Codex (GPT) load this file on every run. These rules apply to every task,
even when the prompt does not repeat them. A task prompt can add rules but does not relax these.

A task is either **implementing** (change the code) or **reviewing** (find problems). "Must follow"
applies to every line you write in both. For a review, see also "Reviewing".

## Must follow

1. **Java 8 language level.** No `var`, records, switch expressions, text blocks or post-8 APIs.
   Generated output (templates, codegen) must stay free of runtime dependencies.
2. **Follow [CODE_STYLE.md](CODE_STYLE.md)** for every line you write or change: 4 spaces per
   indentation level and no tab characters anywhere (`.y` grammars too; XML files keep tabs),
   braces on their own line, a space before every `(`, `m_`/`s_` field prefixes, no diamond
   `<>`, import order, javadoc with `@author Heng Yuan` on new classes, and javadoc block tags
   (`@param`, `@return`, `@since`, ...) and their text aligned with spaces on 4-column
   boundaries, the description of `@param` and `@throws` on the line after the name and in the
   same column as the name, and wrapped declaration parameters one per line with types and names
   aligned on 4-column boundaries (see CODE_STYLE.md).
3. **Always use braces** on `if`, `else`, `for`, `while` and `do` bodies, even a single statement.
4. **Update the copyright year** in the header of every file you change: set the end of the year
   range to the current year. Check today's date; do not assume or copy a year. For example, in
   2027, `2008-2013` becomes `2008-2027` and `2015` becomes `2015-2027`. New files get the Apache
   2.0 header from CODE_STYLE.md.
5. **Never hand-edit generated parsers and lexers** (`CCLParser`, `PatternParser`, `YaccParser`,
   `ProductionParser`, `FileHeaderScanner`, `TokenParser` and the like). Change the grammar
   (annotations or `.xcc`) only, and say so in your report: the reviewer then rebuilds
   `tool/cookcc-latest.jar` and regenerates all of them with it. Do not replace that jar.
6. **You may run commands**: builds, tests, the generator, and git commands that only read. Do not
   commit, push, switch branches or discard changes that are not yours. If your tools cannot run
   commands, work without them. Never claim you verified, built or tested anything that you did not
   run, and say what you could not run.
7. Change only the files the task needs. Do not reformat untouched code, and keep each file's
   existing line endings.
8. **Wildcard imports above 4 classes.** When a file you change imports more than 4 classes from
   the same package, use one `package.*` import instead; with 4 or fewer, import single classes.
   See the Imports section of CODE_STYLE.md for the details.
9. **Write negative tests too**, not only the cases that work: input that must be an error (a
   `grammars/errors/*.xcc` with the expected message, or an `assertThrows`), input that must not
   match, and edge cases such as empty parts, the end of the input and buffer boundaries.
10. **List behavior changes.** If your change can make an existing grammar, command line or build
    behave differently (bug fixes and new errors included), add it to
    `docs_src/reference/upgrading.rst` with the old behavior, the new one and what users should do.
11. When done, list the files you changed.

## Reviewing

1. **Load the bug-hunter skills first**: read these files and follow them. They are in
   `C:\workspace\bug-hunter` (https://github.com/coconut2015/bug-hunter). If you cannot read them, say
   so in the report.
   - `skills/bug-hunter/SKILL.md`: prove each bug and find its root cause.
   - `skills/find-potential-problems/SKILL.md`: where to look.
   - `skills/write-good-tests/SKILL.md`: for the tests in the change, and for your proving cases.
2. **Prove each bug by running a case**: a small grammar or test, its input, the expected and the
   actual result. If you cannot run it, report it as a suspect, not as a bug.
3. Put your cases and the generated files in `target/review/`, which git ignores. Do not change the
   project's own files in a review unless the task asks for a fix.
4. Check `docs_src/` before you report something: it may be documented or deliberate, and
   `docs_src/reference/upgrading.rst` lists the intended changes since the last release.
5. For each finding give the file and line, the root cause, the case, and whether it is proven or a
   suspect. Put the most serious first, and say what you did not check. No findings is a fine result.

## More detail

- [CODE_STYLE.md](CODE_STYLE.md): the full code style, with examples.
- [CLAUDE.md](CLAUDE.md): module layout, generated code, tests (`<module>/src/test/java` and
  `tests/`), docs (`docs_src/*.rst`), build commands.
