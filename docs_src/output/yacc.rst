Yacc
====

``-lang yacc`` writes the parser grammar in `yacc
<https://en.wikipedia.org/wiki/Yacc>`__ format. Use it to share a grammar with
other tools, or to check what CookCC made of a grammar. The output can be
read back by CookCC's :doc:`yacc input <../grammars/yacc>`. The output file is
written in UTF-8.

.. code-block:: bash

   java -jar cookcc-1.0.0.jar -lang yacc -o calc.y Calc.xcc

Options
-------

.. list-table::
   :header-rows: 1
   :widths: 25 75

   * - Option
     - Description
   * - ``-o <file>``
     - The output file. Without it, the output goes to the console. (Since
       0.3.2.)

What is exported
----------------

Extended grammar
~~~~~~~~~~~~~~~~

The :doc:`extended grammar operators <../parser/extended-grammar>` (``?``,
``*``, ``+`` and ``|``) are expanded into plain yacc rules, named
``cc_ebnf_1``, ``cc_ebnf_2``, and so on (with ``_`` appended if the name is
already used by a rule or token). Their actions build
``org.yuanheng.cookcc.ASTNode`` and ``org.yuanheng.cookcc.ASTListNode`` values,
just as the generated Java parser does. Parentheses without an operator are
flattened, as in the generated parser.

These rules are at the end. If the grammar has a reduce/reduce conflict, they
come right after the rule that uses them instead, and a rule can be written in
several parts, so that yacc uses the same rule in the conflict as CookCC.

Tokens
~~~~~~

The first ``<tokens>`` group without a type is written as ``%token``. Any
later group without a type is written as ``%nonassoc``, which keeps its
precedence level. Groups with a type keep ``%left``, ``%right`` or
``%nonassoc``.

:ref:`Readable token names <parser-token-names>` are written as strings after
the tokens. For ``%token``, this is bison syntax, which other versions of yacc may
reject. In ``%left``, ``%right`` and ``%nonassoc``, bison reads the string as another
token: the one with this name in ``%token``, or else a new one that no rule uses. Bison
also rejects a name that two tokens share.

Types
~~~~~

A ``<type>`` whose format is ``((X){0})`` (where ``X`` contains no ``)``) is
written as ``%type <X> sym1 sym2 ...``. Other formats have no yacc equivalent
and are written as a comment:

.. code-block:: text

   /* type format "FORMAT": sym1 sym2 */

Ignore and capture lists
~~~~~~~~~~~~~~~~~~~~~~~~

An ``<ignore>`` list is written in the first section, after the token and type
directives and before ``%start``:

.. code-block:: text

   %ignore COMMENT SPACE
   %capture COMMENT

These are CookCC extensions: CookCC's yacc input reads them, but yacc and
bison reject them.

Lexer
~~~~~

Yacc has no lexer section, so a ``<lexer>`` is not exported.
