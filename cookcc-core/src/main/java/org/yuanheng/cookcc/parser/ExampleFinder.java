/*
 * Copyright (c) 2026, Heng Yuan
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
package org.yuanheng.cookcc.parser;

import java.util.*;

/**
 * Finds example inputs for grammar conflicts.
 * <p>
 * The search starts in the state with the conflict.  It follows both choices at the same time,
 * each on its own copy of the parser stack, and tries symbols that both can read next.  The stack
 * below the conflict is not known at first: when a rule needs more symbols than there are, the
 * search goes back through the states that lead to the conflict.  If both copies end with the
 * same symbol, that symbol has two parse trees for the same input, so the grammar is ambiguous.
 * <p>
 * Whether a grammar is ambiguous is undecidable, so the number of steps is limited.  If no such
 * input is found, each choice can be searched alone.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class ExampleFinder
{
    /** the most steps in the search for one example */
    private final static int MAX_STEPS = 10000;
    /** the most steps in all searches for a grammar */
    private final static int MAX_TOTAL_STEPS = 500000;
    /** a shorter example is better than one with fewer reductions */
    private final static int SYMBOL_COST = 10;
    private final static int REDUCE_COST = 1;
    /** for a symbol that starts a new rule, instead of continuing one that is already started */
    private final static int NEW_RULE_COST = 20;

    /**
     * An input with two parse trees.
     */
    static class Example
    {
        /** the input, with a dot where the conflict is */
        final String m_input;
        /** the input with the rules in brackets, for each choice */
        final String[] m_trees;

        Example (String input, String[] trees)
        {
            m_input = input;
            m_trees = trees;
        }
    }

    /**
     * A node of a parse tree.
     */
    private static class Tree
    {
        private final int m_symbol;
        /** the right side of the rule, or null for a symbol of the input */
        private final Tree[] m_children;
        /** whether this is the token with the conflict, or the rule that is reduced in it */
        private final boolean m_conflict;

        Tree (int symbol, Tree[] children, boolean conflict)
        {
            m_symbol = symbol;
            m_children = children;
            m_conflict = conflict;
        }
    }

    /**
     * An element of a parser stack.
     */
    private static class Node
    {
        private final Node m_below;
        private final int m_state;
        private final Tree m_tree;
        private final int m_size;

        Node (Node below, int state, Tree tree)
        {
            m_below = below;
            m_state = state;
            m_tree = tree;
            m_size = below == null ? 1 : below.m_size + 1;
        }
    }

    /**
     * The parser stack of one choice: the first symbols of the path to the conflict, and the
     * elements added since.
     */
    private static class Side
    {
        /** the rule that this choice reduces, until that is done; null if it shifts */
        private final Production m_reduce;
        private final int m_pathSize;
        private final Node m_top;

        Side (Production reduce, int pathSize, Node top)
        {
            m_reduce = reduce;
            m_pathSize = pathSize;
            m_top = top;
        }

        int getTopSize ()
        {
            return m_top == null ? 0 : m_top.m_size;
        }
    }

    /**
     * A step of the search.
     */
    private static class Step implements Comparable<Step>
    {
        private final int m_cost;
        private final int m_order;
        /** the states that lead to the conflict */
        private final int[] m_path;
        /** the symbols between the states */
        private final Tree[] m_symbols;
        private final Side[] m_sides;
        /** whether the token with the conflict is read */
        private final boolean m_shifted;
        /** the tokens that can be next after the reductions so far, or null for any */
        private final BitSet m_next;

        Step (int cost, int order, int[] path, Tree[] symbols, Side[] sides, boolean shifted, BitSet next)
        {
            m_cost = cost;
            m_order = order;
            m_path = path;
            m_symbols = symbols;
            m_sides = sides;
            m_shifted = shifted;
            m_next = next;
        }

        int getState (int index)
        {
            Side side = m_sides[index];
            return side.m_top == null ? m_path[side.m_pathSize] : side.m_top.m_state;
        }

        Object getKey ()
        {
            List<Integer> key = new ArrayList<Integer> ();
            for (int state : m_path)
            {
                key.add (state);
            }
            for (Side side : m_sides)
            {
                key.add (-1);
                key.add (side.m_reduce == null ? 0 : (int)side.m_reduce.getId ());
                key.add (side.m_pathSize);
                for (Node node = side.m_top; node != null; node = node.m_below)
                {
                    key.add (node.m_state);
                }
            }
            return Arrays.<Object>asList (key, m_shifted, m_next);
        }

        @Override
        public int compareTo (Step o)
        {
            return m_cost != o.m_cost ? Integer.compare (m_cost, o.m_cost) : Integer.compare (m_order, o.m_order);
        }
    }

    private final Parser m_parser;
    private final int[] m_usedSymbols;
    private final int m_terminalCount;
    /** for each state, the states before it */
    private final List<List<Integer>> m_previous = new ArrayList<List<Integer>> ();
    /** for each state, the rules it can reduce and the tokens for which it can */
    private final List<Map<Production, BitSet>> m_reduces = new ArrayList<Map<Production, BitSet>> ();
    /** for each state, the columns of the symbols that continue a rule that is already started */
    private final List<BitSet> m_continue = new ArrayList<BitSet> ();
    /** for each symbol, the tokens it can start with, or null if it can be empty */
    private final BitSet[] m_first;
    private int m_totalSteps;

    // the current search
    private int m_token;
    private PriorityQueue<Step> m_queue;
    private Set<Object> m_visited;
    private int m_order;

    /**
     * @param   parser      the parser, with its tables.
     * @param   noReduces   for each state, the columns of the tokens on which precedence rules out
     *                      a reduction.
     */
    ExampleFinder (Parser parser, Map<Integer, BitSet> noReduces)
    {
        m_parser = parser;
        m_usedSymbols = parser.getUsedSymbols ();
        m_terminalCount = parser.getUsedTerminalCount ();

        int stateCount = parser._DFAStates.size ();
        for (int i = 0; i < stateCount; ++i)
        {
            m_previous.add (new ArrayList<Integer> ());
        }
        for (int i = 0; i < stateCount; ++i)
        {
            for (int j = 0; j < m_usedSymbols.length; ++j)
            {
                int next = getNext (i, j);
                if (next > 0)
                {
                    m_previous.get (next).add (i);
                }
            }
            m_reduces.add (getReduces (parser._DFAStates.get (i), noReduces.get (i)));
            m_continue.add (getContinue (parser._DFAStates.get (i)));
        }

        m_first = new BitSet[m_usedSymbols.length];
        for (int i = 0; i < m_first.length; ++i)
        {
            if (i < m_terminalCount)
            {
                m_first[i] = new BitSet ();
                m_first[i].set (i);
                continue;
            }
            TokenSet first = parser.getFirst (m_usedSymbols[i]);
            if (!first.hasEpsilon ())
            {
                m_first[i] = getColumns (first);
            }
        }
    }

    private BitSet getColumns (TokenSet tokenSet)
    {
        BitSet columns = new BitSet ();
        for (int i = 0; i < m_terminalCount; ++i)
        {
            if (tokenSet.hasSymbol (m_usedSymbols[i]))
            {
                columns.set (i);
            }
        }
        return columns;
    }

    private Map<Production, BitSet> getReduces (ItemSet itemSet, BitSet noReduces)
    {
        Map<Production, BitSet> reduces = new TreeMap<Production, BitSet> ();
        for (Item item : itemSet.getItems ())
        {
            Production production = item.getProduction ();
            // the first rule is the one that CookCC adds to accept the input
            if (item.getPosition () < production.size () || production.getId () == 1)
            {
                continue;
            }
            BitSet columns = getColumns (item.getLookahead ());
            if (noReduces != null)
            {
                columns.andNot (noReduces);
            }
            reduces.put (production, columns);
        }
        return reduces;
    }

    private BitSet getContinue (ItemSet itemSet)
    {
        BitSet columns = new BitSet ();
        for (Item item : itemSet.getItems ())
        {
            int position = item.getPosition ();
            if (position > 0 && position < item.getProduction ().size ())
            {
                columns.set (getColumn (item.getProduction ().getProduction ()[position]));
            }
        }
        return columns;
    }

    private int getColumn (int symbol)
    {
        return m_parser.getSymbolGroups ()[symbol];
    }

    /**
     * Gets the state after a symbol.
     *
     * @param   state   the state.
     * @param   column  the column of the symbol.
     * @return  the next state, or 0 or less if the state does not shift the symbol.
     */
    private int getNext (int state, int column)
    {
        if (column < m_terminalCount)
        {
            return m_parser.getDFA ().getRow (state).getStates ()[column];
        }
        return m_parser.getGoto ().get (state)[column - m_terminalCount];
    }

    /**
     * Finds an input with two parse trees.
     *
     * @param   state   the state with the conflict.
     * @param   token   the token with the conflict.
     * @param   first   the rule that the first choice reduces, or null if it shifts the token.
     * @param   second  the rule that the second choice reduces.
     * @return  the example, or null if none was found.
     */
    Example findAmbiguous (int state, int token, Production first, Production second)
    {
        Step step = search (state, token, first, second);
        if (step == null)
        {
            return null;
        }
        boolean shift = first == null;
        Tree tree1 = step.m_sides[0].m_top.m_tree;
        Tree tree2 = step.m_sides[1].m_top.m_tree;
        return new Example (getText (tree1, shift, false),
                            new String[] { getText (tree1, shift, true), getText (tree2, false, true) });
    }

    /**
     * Finds an input for one of the choices.
     *
     * @param   state   the state with the conflict.
     * @param   token   the token with the conflict.
     * @param   reduce  the rule to reduce, or null to shift the token.
     * @return  the input with the rules in brackets, or null if none was found.
     */
    String find (int state, int token, Production reduce)
    {
        Step step = search (state, token, reduce);
        return step == null ? null : getText (step.m_sides[0].m_top.m_tree, reduce == null, true);
    }

    private Step search (int state, int token, Production... reduces)
    {
        m_token = token;
        m_queue = new PriorityQueue<Step> ();
        m_visited = new HashSet<Object> ();
        m_order = 0;

        Side[] sides = new Side[reduces.length];
        for (int i = 0; i < sides.length; ++i)
        {
            sides[i] = new Side (reduces[i], 0, null);
        }
        BitSet next = new BitSet ();
        next.set (getColumn (token));
        add (0, new int[] { state }, new Tree[0], sides, false, next);

        for (int count = 0; count < MAX_STEPS && m_totalSteps < MAX_TOTAL_STEPS; ++count)
        {
            Step step = m_queue.poll ();
            if (step == null)
            {
                return null;
            }
            ++m_totalSteps;
            if (isDone (step))
            {
                return step;
            }
            expand (step);
        }
        return null;
    }

    private void add (int cost, int[] path, Tree[] symbols, Side[] sides, boolean shifted, BitSet next)
    {
        Step step = new Step (cost, m_order++, path, symbols, sides, shifted, next);
        if (m_visited.add (step.getKey ()))
        {
            m_queue.add (step);
        }
    }

    private boolean isDone (Step step)
    {
        for (Side side : step.m_sides)
        {
            if (side.m_reduce != null || side.getTopSize () != 1)
            {
                return false;
            }
        }
        Side side = step.m_sides[0];
        int symbol = side.m_top.m_tree.m_symbol;
        if (step.m_sides.length > 1)
        {
            Side other = step.m_sides[1];
            return side.m_pathSize == other.m_pathSize && symbol == other.m_top.m_tree.m_symbol;
        }
        if (m_token == Parser.FINISH)
        {
            // only a complete input has the end of input next
            int start = m_parser.getProductions ().get (0).getProduction ()[0];
            return step.m_path[0] == 0 && side.m_pathSize == 0 && symbol == start;
        }
        return step.m_shifted && side.m_top.m_tree.m_children != null;
    }

    private void expand (Step step)
    {
        for (int i = 0; i < step.m_sides.length; ++i)
        {
            if (step.m_sides[i].m_reduce != null)
            {
                reduce (step, i, step.m_sides[i].m_reduce, step.m_next);
                return;
            }
        }

        for (int i = 0; i < step.m_sides.length; ++i)
        {
            if (step.m_sides[i].m_top == null)
            {
                // this choice is to shift the token
                continue;
            }
            for (Map.Entry<Production, BitSet> entry : m_reduces.get (step.getState (i)).entrySet ())
            {
                BitSet next = entry.getValue ();
                if (step.m_next != null)
                {
                    next = (BitSet)next.clone ();
                    next.and (step.m_next);
                }
                if (!next.isEmpty ())
                {
                    reduce (step, i, entry.getKey (), next);
                }
            }
        }

        if (step.m_shifted)
        {
            for (int i = 0; i < m_usedSymbols.length; ++i)
            {
                if (step.m_next == null || m_first[i] == null || m_first[i].intersects (step.m_next))
                {
                    shift (step, i);
                }
            }
        }
        else if (m_token != Parser.FINISH)
        {
            shift (step, getColumn (m_token));
        }
    }

    private void shift (Step step, int column)
    {
        Side[] sides = new Side[step.m_sides.length];
        Tree tree = new Tree (m_usedSymbols[column], null, !step.m_shifted);
        int cost = step.m_cost + SYMBOL_COST;
        for (int i = 0; i < sides.length; ++i)
        {
            int state = getNext (step.getState (i), column);
            if (state <= 0)
            {
                return;
            }
            if (!m_continue.get (step.getState (i)).get (column))
            {
                cost += NEW_RULE_COST;
            }
            Side side = step.m_sides[i];
            sides[i] = new Side (null, side.m_pathSize, new Node (side.m_top, state, tree));
        }
        add (cost, step.m_path, step.m_symbols, sides, true, null);
    }

    private void reduce (Step step, int index, Production production, BitSet next)
    {
        Side side = step.m_sides[index];
        int size = production.size ();
        if (size > side.m_pathSize + side.getTopSize ())
        {
            addPrevious (step);
            return;
        }

        Tree[] children = new Tree[size];
        Node top = side.m_top;
        int pathSize = side.m_pathSize;
        for (int i = size - 1; i >= 0; --i)
        {
            if (top != null)
            {
                children[i] = top.m_tree;
                top = top.m_below;
            }
            else
            {
                --pathSize;
                children[i] = step.m_symbols[pathSize];
            }
        }
        int state = getNext (top == null ? step.m_path[pathSize] : top.m_state, getColumn (production.getSymbol ()));
        if (state <= 0)
        {
            return;
        }
        Tree tree = new Tree (production.getSymbol (), children, side.m_reduce != null);
        Side[] sides = step.m_sides.clone ();
        sides[index] = new Side (null, pathSize, new Node (top, state, tree));
        // an empty rule costs more, since the stack can grow with them without any input
        int cost = step.m_cost + (size == 0 ? SYMBOL_COST : REDUCE_COST);
        add (cost, step.m_path, step.m_symbols, sides, step.m_shifted, next);
    }

    /**
     * Adds each state that can come before the path to the conflict.
     */
    private void addPrevious (Step step)
    {
        Side[] sides = new Side[step.m_sides.length];
        for (int i = 0; i < sides.length; ++i)
        {
            Side side = step.m_sides[i];
            sides[i] = new Side (side.m_reduce, side.m_pathSize + 1, side.m_top);
        }
        for (int state : m_previous.get (step.m_path[0]))
        {
            int[] path = new int[step.m_path.length + 1];
            path[0] = state;
            System.arraycopy (step.m_path, 0, path, 1, step.m_path.length);
            Tree[] symbols = new Tree[step.m_symbols.length + 1];
            symbols[0] = new Tree (getSymbol (state, step.m_path[0]), null, false);
            System.arraycopy (step.m_symbols, 0, symbols, 1, step.m_symbols.length);
            add (step.m_cost + SYMBOL_COST, path, symbols, sides, step.m_shifted, step.m_next);
        }
    }

    /**
     * Gets the symbol between two states.
     */
    private int getSymbol (int state, int next)
    {
        for (int i = 0; i < m_usedSymbols.length; ++i)
        {
            if (getNext (state, i) == next)
            {
                return m_usedSymbols[i];
            }
        }
        throw new IllegalArgumentException ("no symbol from state " + state + " to " + next);
    }

    /**
     * Gets the input of a tree.
     *
     * @param   tree        the tree.
     * @param   shift       whether the choice is to shift the token, so the dot is before it.
     *                      Otherwise it is at the end of the rule that is reduced.
     * @param   brackets    whether to put the rules in the tree in brackets.
     */
    private String getText (Tree tree, boolean shift, boolean brackets)
    {
        List<String> words = new ArrayList<String> ();
        addWords (tree, shift, brackets, words);
        StringBuilder buffer = new StringBuilder ();
        for (String word : words)
        {
            if (buffer.length () > 0)
            {
                buffer.append (' ');
            }
            buffer.append (word);
        }
        return buffer.toString ();
    }

    private void addWords (Tree tree, boolean shift, boolean brackets, List<String> words)
    {
        if (brackets && tree.m_children.length == 0)
        {
            words.add ("/* empty */");
        }
        for (Tree child : tree.m_children)
        {
            String name = m_parser.getDisplayName (child.m_symbol);
            if (child.m_children == null)
            {
                if (child.m_conflict && shift)
                {
                    words.add (".");
                }
                words.add (name);
                continue;
            }
            int start = words.size ();
            addWords (child, shift, brackets, words);
            if (brackets)
            {
                words.set (start, "[" + name + ": " + words.get (start));
                int end = words.size () - 1;
                words.set (end, words.get (end) + "]");
            }
        }
        if (tree.m_conflict)
        {
            words.add (".");
        }
    }
}
