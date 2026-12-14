---
name: multiagent-workflow
description: Architect/reviewer (Claude) + implementer (Gemini 4 Neon via Google Antigravity `agy`) + escalation model (Claude Opus 5.5 Medium via `agy`) for CookCC. Use when planning, delegating, reviewing, or escalating coding work in this repo through the agy CLI.
---

# Multi-agent workflow for CookCC: architect, implementer, escalation

Three roles, one repo. The aim is to spend the expensive reviewer's (Claude Code's) tokens on design
and verification, and let Antigravity do the typing.

| Role | Who | Runs as | Does |
|---|---|---|---|
| Architect + reviewer | Claude (Claude Code) | this session | Designs, breaks work into tasks, writes the handoff prompt, reviews diffs, runs the build and tests, commits and pushes. |
| Implementer ("Neo") | Gemini 4 Neon in Google Antigravity | `agy --model gemini-4-neon-high` | Edits files to satisfy one task spec. Does not run commands. |
| Spec writer + bug escalation | Claude Opus 5.5, Medium, through Antigravity | `agy --model claude-opus-5-5-medium` | Writes in-repo specs for larger features; takes over bugs the implementer failed twice. |

Model ids come from `agy models` (checked Dec 13 2026). Effort is part of the model id
(`-low/-medium/-high/-xhigh`); `agy --effort` also exists but the model id is the reliable switch.
Use `gemini-4-neon-medium` for small mechanical edits to save quota, `-high` by default.

agy is installed on the MSI machine, so run it there (from a cloud session, through Remote Control in
`C:\workspace\cookcc`).

## One-time setup and known limits

- **Sign in once:** run `agy` interactively (or `agy login`) and complete the Google sign-in. Headless
  `agy -p` fails until this is done. `agy usage` shows remaining quota.
- **agy can't run shell commands headless.** Tool calls that run commands are auto-denied in print
  mode, and `--dangerously-skip-permissions` is blocked; `--mode auto` isn't available on this
  account. So AGENTS.md tells every run "edit files only, do not run commands", and **the reviewer
  runs every build, test and generator run.**
- Always use `--mode accept-edits` so edits land without prompts, and run from the repo root.
- **Quota fallback:** when Gemini 4 Neon's usage limit is reached (a 429 / quota error; `agy usage`
  shows it), don't wait for the reset. Rerun the same prompt on Antigravity's Claude model,
  `--model claude-opus-5-5-medium`, and keep using it for implementation until Neon's quota resets.
  A run that fails on quota leaves no edits, so the same prompt can be resent as is.
- **Second fallback:** if Antigravity's Claude model also hits its limit, the architect (Claude
  Code) implements the task directly until Neon's quota resets, then hands implementation back.
- **agy auto-loads `AGENTS.md`** (and `GEMINI.md`) from the repo root on every run; it does not load
  CLAUDE.md. CookCC's `AGENTS.md` holds the must-follow rules for every agy run: Java 8, follow
  CODE_STYLE.md, always braces, copyright year, never hand-edit generated parsers, edit files only
  and run no commands, list changed files. **Prompts do not repeat those rules**; keep them in
  AGENTS.md, and add a rule there (not to each prompt) when Neon keeps missing it.

## Specs live in the repo

- Small task (one area, under ~1 hour): the spec is the agy prompt itself; no file.
- Larger feature: a spec file at `specs/<yyyy-mm-dd>-<slug>.md`, committed with the work. Sections:
  **Goal**, **Rules** (exact behaviour, option names, grammar syntax, error messages),
  **Files to touch**, **Out of scope**, **Acceptance** (unit tests, `tests/` integration cases,
  generated output to compare), **Doc updates** (`docs_src/*.rst`, README.md).
- The architect decides scope and rules; Opus 5.5 Medium may draft the spec file from those notes:
  ```
  agy -p "Read CLAUDE.md, CODE_STYLE.md and README.md. Draft specs/<file>.md for: <architect notes>. Use these sections: Goal, Rules, Files to touch, Out of scope, Acceptance, Doc updates. Edit only that file." --model claude-opus-5-5-medium --mode accept-edits
  ```
  The architect reviews and edits the draft before any code is written. The spec, not the chat, is
  the source of truth; update it when a decision changes.

## The loop

1. **Plan (architect).** Read the request, CLAUDE.md and the relevant code. Split into tasks that
   each touch a coherent set of files and can be verified alone (for example: grammar change and
   regeneration, then codegen/template change, then tests, then docs). Write or commission the spec.
2. **Hand off (architect to Neo).** One task per run:
   ```
   agy -p "<task prompt>" --model gemini-4-neon-high --mode accept-edits
   ```
   The prompt contains only what is specific to the task: the spec path (or the full rules), the
   exact files to change, any CLAUDE.md conventions that apply beyond AGENTS.md, the tests to add
   (JUnit under `<module>/src/test/java`, integration cases under `tests/`), and "update the
   docs_src page if user-visible behaviour changes". The standing rules (style, braces, copyright
   year, Java 8, generated parsers, no commands, list changed files) come from AGENTS.md.
   If a grammar changes, Neo edits the grammar only; the architect regenerates the parser.
3. **Verify (architect).** Checklist below. If it fails, send Neo a fix prompt with the exact failure
   (test output, file:line, what's wrong) using `agy -c` to continue the same conversation.
4. **Escalate** when the same bug survives two fix rounds, or the fix needs cross-cutting reasoning
   (DFA/LALR table construction, table compression, state/ordering bugs, performance of generated
   code):
   ```
   agy -p "Bug: <symptom>. Repro: <test or grammar>. Failing output: <paste>. Already tried: <what Neo changed and why it failed>. Find the root cause and fix it. Explain the cause in 3 lines." --model claude-opus-5-5-medium --mode accept-edits
   ```
   If Opus 5.5 Medium also fails twice, the architect fixes it directly.
5. **Ship (architect).** When verification passes, show the user the changed files and a short diff
   summary, and **ask before each commit and each push to CookCC, and wait for their OK** (standing rule).
   After approval, commit on a branch, push, and open a pull request to master; CI must pass before
   merge. Report the result in one short reply.

## Verification checklist (reviewer)

- [ ] `git diff` read in full; only expected files changed; no stray debug output, temp files, or
      build output (`dist/`, `target/`, `docs_src/_build/`).
- [ ] Matches the spec, CLAUDE.md and CODE_STYLE.md: Java 8 language level, tabs, Allman braces,
      a space before `(`, braces on every if/else/for/while body, copyright year updated to the
      current year in every changed file, license header on new files, no runtime dependency added
      to generated code.
- [ ] Generated lexers/parsers regenerated from their grammar with the `cookcc-core/build.xml`
      target, not hand-edited.
- [ ] Unit tests added for new behaviour; build and unit tests pass: `make.cmd package` on Windows
      (`./make.sh package` elsewhere).
- [ ] Integration tests pass: `./make.sh test` (Git Bash or WSL on Windows; otherwise confirm on CI).
- [ ] For template or codegen changes: generate a sample lexer/parser and compile it with JDK 8 to
      confirm the output still builds.
- [ ] Docs updated for user-visible changes; `./make.sh docs` passes when `.rst` files changed.

## Lessons learned

- agy needs the one-time Google sign-in before headless runs work.
- agy cannot run builds, tests or the CookCC generator headless; never ask it to, and never trust a
  claim that it "verified" anything. The reviewer runs everything.
- Give agy exact file paths, option names and expected output; vague prompts produce broad,
  off-spec diffs.
- One task per run keeps diffs reviewable; continue with `agy -c` for fixes instead of starting over.
- Neon does not know the house style unless told. AGENTS.md now tells it on every run; if it still
  slips on a rule, strengthen that rule in AGENTS.md. Fix style slips in the fix round, not by hand.
- Check `agy models` rather than guessing model flags; ids change.
