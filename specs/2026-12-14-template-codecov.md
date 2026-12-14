# Template coverage on Codecov

## Goal

Show the coverage of the code generation templates (`*.ftl`) on Codecov, line by line, next to the
Java coverage, without changing the Java project percentage check.

`make.sh test --coverage` already measures it: `tests/bin/TemplateCoverageJaCoCoReport.java` reads
the `.tcov` runs and writes `template.txt` / `template.md`. Codecov can't read those, so the tool also
writes an lcov file, and CI uploads it under a new `template` flag.

## Rules

### R1. lcov output from TemplateCoverageJaCoCoReport

- New positional argument after `markdownOut`: `lcovOut`. Usage becomes
  `TemplateCoverageJaCoCoReport tcovDir generatedDir siteDir textOut markdownOut lcovOut templateRoot...`
  (template roots now start at index 6; the "at least" argument count becomes 6). Update the class
  javadoc and the usage message.
- Write one lcov record per template, sorted by path:
  ```
  TN:
  SF:<path>
  DA:<line>,<hits>
  ...
  LF:<number of DA lines>
  LH:<number of DA lines with hits > 0>
  end_of_record
  ```
- `SF` is the template file's path relative to the current directory (the repo root when make.sh runs
  it), with `/` separators, e.g. `cookcc-core/src/main/resources/templates/java/class.ftl`. Build it from
  the template root where the file was found plus the template name.
- Which lines: every line of a region (`regionStart` .. `regionEnd`, the same regions the text report
  uses) whose text is not blank (`trim ().length () > 0`). Each line appears once.
- Hits for a line of region `marker`:
  - `0` if the region was never generated (`!info.generated.contains (marker)`).
  - `0` if the region produced executable code that no test executed
    (`info.withCode.contains (marker) && !info.executed.contains (marker)`). That is the same
    "executed" check the Java template's text report uses.
  - `1` otherwise.
- Templates that no run used still appear, so untested templates show as 0%: after the runs are
  read, list every `*.ftl` file under `<root>/templates/` of each template root (recursively). For one
  that has no `TemplateInfo` with markers, write every non-blank line with hits `0`. Template names
  are the path under the root (`templates/yacc/yacc.ftl`), the same form the `.tcov` files use; check
  `readRuns` for the exact form and match it.
- Plain text, UTF-8, `\n` line endings. Java 8 APIs only; the tool stays a single file with no
  dependencies.

### R2. make.sh

- `report_template_coverage` passes `target/site/jacoco-generated/template.lcov` as the new argument
  and echoes its path along with the text report's.
- Update the `--coverage` help text near the top of make.sh to mention `template.lcov`.

### R3. CI (.github/workflows/ci.yml)

- After "Template coverage summary", add "Upload template coverage to Codecov", `if: ${{ !cancelled() }}`,
  `codecov/codecov-action@v7` with the same token, `files: ./target/site/jacoco-generated/template.lcov`,
  `disable_search: true`, `flags: template`, `fail_ci_if_error: false`, and a comment like the others.

### R4. codecov.yml

- `codecov.notify.after_n_builds` and `comment.after_n_builds`: 3 (unit, integration, template).
- `coverage.status.project.default`: add `flags: [unit, integration]`, so the existing project check
  measures the Java code only, as now.
- Add `coverage.status.project.templates`: `target: auto`, `informational: true`, `flags: [template]`.
- `coverage.status.patch.default`: add `flags: [unit, integration]`.
- `flags.template: carryforward: true`.
- Update the header comment ("Wait for the three uploads ...").

### R5. README.md

- Where README describes `test --coverage` / template coverage, add one sentence: the template
  coverage is also uploaded to Codecov under the `template` flag, a line counts as covered when a test
  generated it and, for Java code, ran it.

## Files to touch

- `tests/bin/TemplateCoverageJaCoCoReport.java`
- `make.sh`
- `.github/workflows/ci.yml`
- `codecov.yml`
- `README.md`

## Out of scope

- The `.tcov` format and `TemplateCoverage.java` in cookcc-core.
- The text and markdown reports (unchanged output).
- Cobertura XML.

## Acceptance

- The reviewer runs `make.sh test --coverage` and checks `template.lcov`: one record each for
  `class.ftl`, `plain.ftl`, `javaap.ftl` and `yacc.ftl` (plus any other `.ftl` under the roots);
  `class.ftl` LH/LF close to the executed numbers in `template.txt`; `yacc.ftl` all zero hits (until the
  yacc export tests land); no blank lines; paths relative to the repo root.
- `template.txt` and `template.md` are byte-identical to before.
- The PR's Codecov report shows the `.ftl` files under the `template` flag.

## Doc updates

- README.md (R5) and make.sh help (R2). No docs_src change: this is build tooling.
