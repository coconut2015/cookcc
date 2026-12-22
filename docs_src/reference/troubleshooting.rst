Troubleshooting
===============

If your problem is not listed here, search or ask in `GitHub Discussions
<https://github.com/coconut2015/cookcc/discussions>`__, or open an `issue
<https://github.com/coconut2015/cookcc/issues>`__.

``pattern: /, parse error``
---------------------------

``/`` is the :ref:`trailing context <lexer-trailing-context>` operator. To
match a slash, write ``[/]``, ``\/`` or ``"/"`` (``"\\/"`` in a Java
annotation).

A pattern does not match what you expect in a Java annotation
---------------------------------------------------------------

Java processes escape sequences in string literals before CookCC sees the
pattern, so every backslash must be doubled: ``"[ \\t\\r\\n]+"``. A single
``"\n"`` puts a real newline character into the pattern.

``Unsupported escape sequence``
-------------------------------

Since 1.0, a backslash before a letter that has no meaning in CookCC is an
error, as in ``\p`` or ``\h``; before, it was the letter itself. If you want the
letter, leave out the backslash. :ref:`lexer-escape-differences` lists what to
write for the escapes of other regular expressions.

Tokens contain new lines after upgrading to 1.0
-----------------------------------------------

``\s`` now matches any white space, ``\r`` and ``\n`` included; before, it matched
only a space. Write a space, or ``[ \t]`` for white space within a line. See
:doc:`upgrading` for all the changes.

``the lexer has more than 65536 states``
----------------------------------------

The patterns need more states than the lexer tables can hold, usually because
of a large repeat count such as ``a{100000}`` or nested counts such as
``a{500}{500}``. The message names the pattern. Use ``a+`` and check the length
in the action instead, or split the pattern. See :ref:`lexer-state-limit`. The
same goes for ``the lexer needs more than 1000000 NFA states``.

``The following states do not have patterns that cover all character sets``
---------------------------------------------------------------------------

Some characters are not matched by any rule in the listed states, and the
lexer would copy them to standard output. Add a catch-all rule such as
``.|\n`` (or ``.`` and ``\n`` separately) at the end of each state. See
:doc:`../lexer/warnings`.

``The following states have no <<EOF>> rule``
---------------------------------------------

The input can end while the lexer is in one of the listed states, and the
lexer would then end the input as if nothing were wrong, even inside a
comment that is never closed. Add an ``<<EOF>>`` rule to each state, which
returns ``0`` where the input may end and reports an error elsewhere. See
:ref:`lexer-warnings-eof`.

The lexer never stops at the end of the input
---------------------------------------------

The ``<<EOF>>`` action must end the lexer: return ``0``, or the ``$`` token in
a Java annotation (``@Lex (pattern = "<<EOF>>", token = "$")``). Otherwise
the lexer matches ``<<EOF>>`` again and again.

``$`` does not match in files with Windows (CRLF) line endings
--------------------------------------------------------------

``$`` matches just before ``\n`` and does not treat ``\r`` as part of the line
ending. Match the ``\r`` yourself, for example with ``\r?$`` at the end of the
pattern, or normalize the line endings before scanning.

The parser stops at a token that the grammar accepts
----------------------------------------------------

A lexer action that returns an ``int`` returns that value as the token. If the
value is not a token that the grammar knows, the parser reports an error.
Return a value with a ``token`` attribute instead, or check the returned
character against the grammar's single-character tokens.

The generated class loses its comments, or is not regenerated, in Maven
-----------------------------------------------------------------------

For annotation grammars, CookCC copies the file and class comments of the
generated class from its source, and ``javac`` skips sources whose class files
are up to date. Run ``mvn clean`` before generating; see :doc:`../build/maven`.

``javac`` cannot find the generated class or ``yyText ()``
----------------------------------------------------------

Before CookCC first runs, the parent class of an annotation grammar does not
exist. Create a placeholder that extends ``CookCCByte`` (or ``CookCCChar``);
see :doc:`../getting-started/quick-start`. When running the processor by
hand, pass ``-proc:only`` and use ``;`` as the class path separator on
Windows.

Conflicts in the grammar
------------------------

The warning shows the rules of each conflict and their line numbers, and
usually an example input; see :ref:`parser-conflicts`. Most expression grammar
conflicts are solved with :ref:`precedence and associativity
<parser-precedence>`. An unresolved shift/reduce conflict is shifted, as in
yacc.

For the states in which a conflict occurs, run CookCC with ``-analysis`` and
look for the lines marked ``due to shift/reduce conflict`` in
``cookcc_parser_analysis.txt``.
