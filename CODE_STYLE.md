# CookCC code style

This is the house style for hand-written Java in CookCC, inferred from the existing code. It applies
to every code change, whoever writes it (people, Claude, Gemini Neon or any other agent). When this
file and a surrounding file disagree, follow this file for new and changed lines, and do not
reformat untouched code.

Generated code is exempt: the lexers and parsers that CookCC generates for itself (`CCLParser`,
`CCLScanner`, `PatternParser`, `PatternScanner`, `YaccParser`, `YaccLexer`, `ProductionParser`,
`ProductionScanner`, `FileHeaderLexer`, `FileHeaderScanner`, `TokenParser` and similar) are
regenerated, never hand-edited. Edit their grammar instead.

## Required on every change

1. **Update the copyright year.** Every file you change gets the end of its header year range set
   to the current year, meaning the year the change is made, not a fixed year. Check the date
   instead of copying a year from this guide. With 2027 as the current year, for example:
   - `Copyright (c) 2008-2013, Heng Yuan` becomes `Copyright (c) 2008-2027, Heng Yuan`
   - `Copyright (c) 2015, Heng Yuan` becomes `Copyright (c) 2015-2027, Heng Yuan`
   - `Copyright (c) 2026, Heng Yuan` becomes `Copyright (c) 2026-2027, Heng Yuan`
   - `CookCC Copyright (c) 2008, Heng Yuan` becomes `CookCC Copyright (c) 2008-2027, Heng Yuan`
     (keep the `CookCC` prefix where a file has it)
   - A range that already ends in the current year stays as is. A single year equal to the
     current year also stays as is (no `2027-2027`).
   - Exception: a retroactive reformat that brings existing files in line with a style rule, and
     changes nothing else, leaves the copyright years as they are.
   - A changed file with no header gets the standard header below, with the range starting at the
     year of its first commit (`git log --follow --format=%ad --date=format:%Y <file> | tail -1`)
     and ending in the current year.
2. **Always use braces**, even for a one-statement `if`, `else`, `for`, `while` or `do` body. Older
   code often omits them; new and changed code does not.

   ```java
   if (m_table == null)
   {
       return null;
   }
   ```

## License header

New files start with this header, with `<YEAR>` replaced by the current year, then `package` on
the very next line (no blank line between):

```java
/*
 * Copyright (c) <YEAR>, Heng Yuan
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.yuanheng.cookcc.example;
```

## Formatting

- **Spaces only, never tabs.** Indent with 4 spaces per level, and use spaces for any alignment
  inside a line or a comment. Source files contain no tab characters at all; write a tab inside
  a string or char literal as `\t`.
- **Whitespace in other files** depends on the file type:
  - Yacc grammars (`.y`): spaces only, like Java. Align continuation lines (`|`, `;`) with spaces.
  - XML files (`pom.xml`, `cookcc.pom`, `.xcc` grammars, Ant `build.xml`): tab indentation.
  - Scripts and Makefiles: tab indentation. This covers shell scripts (`make.sh`, `deploy.sh`,
    `tests/**/*.sh`), Windows batch files (`make.cmd`, `docs_src/make.bat`) and Makefiles. Text
    inside a here-document, such as the `make.sh` usage message, is output and uses spaces.
  - Everything else (FreeMarker templates, test inputs and expected outputs): no rule yet, so keep
    whatever the file already uses. Tabs in templates end up in generated code.
- **Braces on their own line** (Allman style) for classes, methods, control statements, `try`,
  `catch`, `finally`, `static` blocks and anonymous classes. The closing brace is also alone on its
  line, so `else` and `catch` start a new line after `}`.

  ```java
  public int[][] getTable ()
  {
      if (m_table == null)
      {
          m_table = build ();
      }
      else
      {
          check ();
      }
      return m_table;
  }
  ```

- **A space before every opening parenthesis**: method declarations, method calls, constructors
  and annotations with arguments, and keywords. `getName ()`, `new ArrayList<String> ()`,
  `if (x)`, `for (int i = 0; i < n; ++i)`, `catch (Exception ex)`. Enum constants with
  arguments follow the same rule: `LEFT ("left")`.
- No space after a cast: `(char)ch`, `(short)state`.
- Spaces around binary operators and after commas and `for` semicolons.
- Prefer prefix increment in loops: `++i`.
- `switch`: `case` labels one level inside the `switch` braces, statements one level further.
- Keep lines readable, roughly under 100 columns; wrap long argument lists in calls with
  continuation lines indented by one extra level (declarations: see below).
- **Wrapped parameter lists: one parameter per line, aligned.** When a method or constructor
  declaration does not fit on one line, put the first parameter on the declaration line and each
  further parameter on its own line. Line the types up in one column and the names in another,
  both on 4-column boundaries (columns counted from the start of the line). If the first type
  would not start on a 4-column boundary, add spaces after the `(` until it does. The names
  start at the first 4-column boundary that leaves at least one space after the longest type.
  Continuation lines are indented with spaces up to the type column.

  ```java
      public static int parseTerminals (  Map<String, Token>  terminals,
                                          Map<Integer, Token> terminalMap,
                                          ArrayList<Token>    tokens)
  ```

- One blank line between members; no trailing whitespace on new lines.
- Keep the line endings the file already has (most are LF; a few in `parser/ast` are CRLF).

## Naming

| Kind | Convention | Example |
|---|---|---|
| Classes, interfaces, enums | UpperCamelCase, no `I` prefix | `ParserDoc`, `CodeGen`, `TokenType` |
| Instance fields | `m_` + lowerCamelCase | `m_grammarList`, `m_defaultReduce` |
| Static (non-constant) fields | `s_` + lowerCamelCase | `s_codeGen`, `s_stringCounter` |
| Constants | UPPER_SNAKE_CASE | `MAX_ARRAY_LEN`, `PROP_TABLE_TYPE` |
| Methods, parameters, locals | lowerCamelCase | `getGrammar (String term)` |
| Enum constants | UPPER_SNAKE_CASE | `LEFT`, `NONASSOC` |
| Test classes | `<Thing>Test` | `TypeBITest` |

- Modifier order for constants: `private final static` (the form used in most of the codebase).
- Getters and setters: `getX ()` / `setX (x)`; boolean getters also use `getX ()` or `hasX ()`,
  following the class around them.
- Exception variables are usually `ex`.

## Language

- **Java 8 language level** (see CLAUDE.md): no `var`, records, switch expressions, text blocks or
  post-8 APIs.
- Generic instantiation spells out the type arguments, no diamond:
  `new HashMap<String, GrammarDoc> ()`.
- Use `@Override` on overriding methods.
- **One class per file.** Avoid nested classes, since a class is easier to find by its file name. Put a
  helper class in its own file with package scope, and give it a name that is clear in the whole
  package. Anonymous classes are fine. Exceptions are generated code, the `Token` enum of a grammar,
  and nested classes that are already part of the public API, such as `Task.Option`.
- Make fields `final` when they are assigned only in the constructor.
- Generated output (templates, codegen) must stay free of runtime dependencies.

## Imports

- Groups in this order, separated by one blank line: `import static ...`, `java.*`, `javax.*`,
  third-party (`freemarker.*`, `org.apache.*`, `org.junit.*`, ...), then `org.yuanheng.*`.
- Alphabetical within a group.
- **More than 4 classes from one package: use a wildcard.** When a file imports 5 or more classes
  from the same package, replace them with one `package.*` import; with 4 or fewer, import each
  class. Count each package separately (`java.util` and `java.util.regex` are different packages)
  and count `import static` members of a class separately from normal imports. This is a
  readability rule: imports are resolved at compile time, so either form produces the same
  bytecode. If a wildcard makes a simple name ambiguous (for example `java.util.*` and
  `java.awt.*` both have `List`), add a single-class import for that name. Apply the rule to the
  import block of every file you change; do not touch import blocks of files you otherwise leave
  alone.

## Comments and javadoc

- Every class has a javadoc with `@author Heng Yuan` (add `@since <version>` for new public API):

  ```java
  /**
   * Utility class that computes the full table.
   *
   * @author Heng Yuan
   * @since 0.4
   */
  public class ECSTable
  ```

- Public methods that are not trivial getters get a javadoc: a sentence describing what it does,
  a blank ` *` line, then `@param`, `@return`, `@throws` as needed.
- **Align block tags and their text, using spaces.** Inside a javadoc comment, everything is
  aligned with spaces. Columns are counted from the start of the line, and every aligned column
  is a multiple of 4:
  - The text after each block tag (`@param`, `@return`, `@throws`, `@since`, `@author`, `@see`,
    ...) starts at the same column for all tags in the comment: the first multiple of 4 that
    leaves at least one space after the longest tag. For the usual tags this is 12 columns past
    the `/**`.
  - The tag text is a name column for `@param` (the parameter name), `@throws` (the exception
    name) and an `@return` that lists its values by case (the value, such as `0` or `null`).
    The description follows on the same line, in a description column shared by all of these
    tags in the comment: the first multiple of 4 that leaves at least one space after the
    longest name or value.
  - An `@return` that lists cases puts each case on its own line, with the value in the name
    column and its description in the description column. A plain `@return` with no cases
    just has its text in the name column.
  - A continuation line is ` *` followed by spaces up to the column of the text it continues.

  ```java
  /**
   * Input buffer for the generated lexer.
   *
   * @author  Heng Yuan
   * @since   1.0.0
   */
  public class InputBuffer
  {
      /**
       * Reads the next block of input.
       *
       * @param   input       the user action code.
       * @param   bufferSize  the size of the buffer, which must be larger
       *                      than the longest token.
       * @return  0           if everything is okay, or
       *          1           if an error occurred.
       * @throws  IOException in case of error
       */
  ```

- Short constant and enum descriptions can use one-line javadoc: `/** left associative */`.
- Inline comments use `//`, start lowercase and describe why, not what:
  `// we use linked list to keep the state being used in order`.
- Do not leave commented-out code in new changes.
