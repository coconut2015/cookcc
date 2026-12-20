AST Nodes
=========

The operators of the :doc:`extended grammar <extended-grammar>` collect the
values of several symbols in node objects. Their classes are public and are in
the ``org.yuanheng.cookcc`` package of the small ``cookcc-rt`` library (see
:doc:`../getting-started/installation`):

``ASTNode``
   The values of several symbols, such as those of ``(A B)?``.

``ASTListNode``
   The values of a list, ``A*`` or ``A+``. It is a subclass of ``ASTNode``.

``AST``
   The base class of both. It has the name of the symbol and the position.

What each operator gives
------------------------

.. list-table::
   :header-rows: 1
   :widths: 30 70

   * - In the rule
     - Value
   * - ``A?``, ``(A | B)?``
     - The value of the symbol, or ``null`` if it is absent.
   * - ``(A B)?``
     - An ``ASTNode`` with two values, or ``null`` if it is absent.
   * - ``A*``, ``(A B)*``
     - An ``ASTListNode``. It is empty, not ``null``, if there are no
       repetitions.
   * - ``A+``, ``(A B)+``
     - An ``ASTListNode``.
   * - ``(A B)``, ``(A)``
     - No node. Without an operator, the parentheses are flattened, and each
       symbol keeps its own value.
   * - ``(A | B)``
     - The value of the symbol that was there.
   * - ``(A | B C)``
     - The value of ``A``, or an ``ASTNode`` with the values of ``B`` and
       ``C``.

Two rules make the contents predictable:

- Every symbol has a place in the node. A symbol without a value, such as a
  ``','`` token, is in it as ``null``.
- Lists are flat. ``(A B)*`` gives one ``ASTListNode`` with the values of
  ``A``, ``B``, ``A``, ``B`` and so on, not a list of pairs.

Reading a node
--------------

``ASTNode`` is a ``java.util.Collection<Object>``, so it works with ``for``
loops and has ``size ()``, ``isEmpty ()`` and the other methods of a
collection. ``get (int)`` returns one value; the first one is ``0``, unlike in
an action, where the first symbol is ``1``.

This grammar reads settings such as ``sizes : int = 2, 3, 4;``:

.. code-block:: java

   import java.io.FileInputStream;
   import java.util.ArrayList;
   import java.util.List;

   import org.yuanheng.cookcc.*;

   @CookCCOption
   public class Settings extends Parser
   {
       @CookCCToken
       static enum Token
       {
           NAME, NUMBER
       }

       @Lex (pattern = "[a-z]+", token = "NAME")
       String scanName ()
       {
           return yyText ();
       }

       @Lex (pattern = "[0-9]+", token = "NUMBER")
       Integer scanNumber ()
       {
           return Integer.valueOf (yyText ());
       }

       @Lex (pattern = "[ \\t\\r\\n]+")
       void scanSpace ()
       {
       }

       @Lex (pattern = ".")
       int scanSymbol ()
       {
           return yyText ().charAt (0);
       }

       @Lex (pattern = "<<EOF>>", token = "$")
       void scanEof ()
       {
       }

       @Rule (lhs = "file", rhs = "setting*", args = "1")
       void parseFile (ASTListNode settings)
       {
           for (Object setting : settings)
           {
               System.out.println (setting);
           }
       }

       @Rule (lhs = "setting", rhs = "NAME (':' NAME)? '=' NUMBER (',' NUMBER)* ';'", args = "1 2 4 5")
       String parseSetting (String name, ASTNode type, Integer first, ASTListNode rest)
       {
           // type is null, or has the values of ':' and NAME
           String typeName = type == null ? "any" : (String)type.get (1);

           // rest has the values of ',' NUMBER ',' NUMBER ...
           List<Integer> numbers = new ArrayList<Integer> ();
           numbers.add (first);
           for (int i = 1; i < rest.size (); i += 2)
           {
               numbers.add ((Integer)rest.get (i));
           }
           return name + " (" + typeName + ") = " + numbers;
       }

       public static void main (String[] args) throws Exception
       {
           Settings parser = new Settings ();
           parser.setInput (new FileInputStream (args[0]));
           parser.yyParse ();
       }
   }

For the input ``width = 1; sizes : int = 2, 3, 4;``, it prints:

.. code-block:: text

   width (any) = [1]
   sizes (int) = [2, 3, 4]

In the action of an XML or yacc grammar, cast the value first, as in
``((org.yuanheng.cookcc.ASTListNode)$5).size ()``.

A rule that returns an object for each item avoids the counting. With

.. code-block:: java

   @Rule (lhs = "more", rhs = "',' NUMBER", args = "2")
   Integer parseMore (Integer number)
   {
       return number;
   }

``more*`` gives a list that has only the numbers.

Other methods
-------------

.. list-table::
   :header-rows: 1
   :widths: 40 60

   * - Method
     - Returns
   * - ``getLine ()``, ``getColumn ()``, ``getOffset ()``
     - Where the text of the node starts.
   * - ``getEndLine ()``, ``getEndColumn ()``, ``getEndOffset ()``
     - The position right after the text.
   * - ``getInputName ()``
     - The name of the input that the text is in, or ``null``.
   * - ``getSymbol ()``, ``getSymbolName ()``, ``getRule ()``
     - The number and the name of the helper symbol, such as ``@1``, and the
       number of the helper rule.
   * - ``toString ()``
     - The name and the values, such as ``@1 : [a, b]``, for debugging.

The parser sets the position only with the :ref:`position option
<parser-positions>`. Otherwise the lines, columns and offsets are ``0``.

The numbers and the names of helper symbols and rules change when the grammar
changes. Do not write them in your code.

Building your own tree
----------------------

CookCC does not build a tree of the whole input. It creates nodes only for the
operators above, and the value of every other rule is what its action returns.
To build a tree, return an object from each rule:

.. code-block:: java

   @Rule (lhs = "expr", rhs = "expr '+' expr", args = "1 3")
   Expr parseAdd (Expr left, Expr right)
   {
       return new AddExpr (left, right);
   }

Classes of your own are usually the better choice for such a tree: they have
names and types that fit your language, and the code that uses the tree does
not need casts. Take the values out of an ``ASTNode`` or ``ASTListNode`` in the
action, as ``parseSetting`` does above, rather than keeping it in the tree.

Your classes can also extend ``AST`` to get the position methods. The
constructor takes a number and a name of your choice, and ``setPosition`` sets
the position:

.. code-block:: java

   AddExpr expr = new AddExpr (left, right);
   expr.setPosition (yyGetInputName (0), yyGetLine (0), yyGetColumn (0), yyGetOffset (0),
                     yyGetEndLine (0), yyGetEndColumn (0), yyGetEndOffset (0));

Such a program needs ``cookcc-rt`` on its class path, even if its grammar does
not use the extended operators.
