/*
 * Copyright (c) 2008-2026, Heng Yuan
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
package org.yuanheng.cookcc.lexer;

import java.io.*;
import java.text.MessageFormat;
import java.util.*;

import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.dfa.DFARow;
import org.yuanheng.cookcc.dfa.DFATable;
import org.yuanheng.cookcc.doc.*;
import org.yuanheng.cookcc.exception.NoInitialStateException;
import org.yuanheng.cookcc.parser.Token;
import org.yuanheng.cookcc.util.TerminalUtils;

/**
 * @author  Heng Yuan
 */
public class Lexer
{
    /** the section of the lexer's messages with -lang xtx */
    private final static String SECTION_LEXER = "lexer";

    public static MessageFormat WARN_NO_RULES = new MessageFormat ("no rules for state: {0}");
    public static String WARN_INCOMPLETE_STATE = "The following states do not have patterns that cover all character sets:";
    public static String WARN_MULTILINE  = "Following patterns span multiple lines and the lexer is in line mode:";
    public static String WARN_CANNOT_MATCH = "Following patterns can never be matched:";
    public static String WARN_BACKUP = "Following patterns require backup:";
    public static String WARN_EMPTY_HEAD = "Following patterns can match no text before the trailing context, and then the lexer loops forever:";

    private final static String PROP_LEXER = "Lexer";
    private final static String PROP_NFA = "NFA";

    private final static String PROP_START_SET = "START_SET";
    private final static String PROP_BOL_SET = "BOL_SET";

    public static Lexer getLexer (Document doc, OptionMap options) throws IOException
    {
        if (doc == null)
            return null;
        LexerDoc lexerDoc = doc.getLexer ();
        if (lexerDoc == null)
            return null;
        Object obj = lexerDoc.getProperty (PROP_LEXER);
        Lexer lexer;
        if (obj == null || !(obj instanceof Lexer))
        {
            lexer = new Lexer (doc, options);
            lexer.parse ();
            lexerDoc.setProperty (PROP_LEXER, lexer);

            Set<LexerStateDoc> incompleteStates = lexer.getIncompleteStates ();
            if (incompleteStates != null)
            {
                Set<String> names = new TreeSet<String> ();
                for (LexerStateDoc lexerState : incompleteStates)
                {
                    names.add (lexerState.getName ());
                }
                if (Main.isCollectingMessages ())
                {
                    Main.warn (SECTION_LEXER, "incomplete-state", null, WARN_INCOMPLETE_STATE + "\n\t" + names, 0);
                }
                else
                {
                    Main.warn (WARN_INCOMPLETE_STATE);
                    Main.warn ("\t" + names);
                }
            }
            warnPatterns ("multiline", WARN_MULTILINE, lexer.getMultiLinePatterns ());
            warnPatterns ("unreachable", WARN_CANNOT_MATCH, lexer.getUnusedPatterns ());
            warnPatterns ("empty-head", WARN_EMPTY_HEAD, lexer.getEmptyHeadPatterns ());
            if (lexer.hasBackup () && lexerDoc.isWarnBackup ())
            {
                warnPatterns ("backup", WARN_BACKUP, lexer.getBackupPatterns ());
            }
        }
        else
            lexer = (Lexer)obj;
        return lexer;
    }

    private final Document m_doc;
    private final OptionMap m_options;
    private final NFAFactory m_nfaFactory;
    private int m_caseCount;

    private boolean m_bolStates;
    private boolean m_backup;
    private boolean[] m_backupCases;

    private final DFATable m_dfa = new DFATable ();
    private final Vector<ESet> m_dfaStates = new Vector<ESet> ();
    private LexerStateDoc[] m_lexerStates;
    private int[] m_beginLocations;
    private final boolean m_eob;
    private int[] m_nul;

    public Set<Integer> m_multiLineSet;
    private Map<LexerStateDoc, Collection<PatternDoc>> m_multiLinePatterns;
    private Map<LexerStateDoc, Collection<PatternDoc>> m_backupPatterns;
    private Map<LexerStateDoc, Collection<PatternDoc>> m_unusedPatterns;
    private Map<LexerStateDoc, Collection<PatternDoc>> m_emptyHeadPatterns;
    private Set<LexerStateDoc> m_incompleteStates;

    private PrintStream m_out;

    private final RuleDoc m_defaultRule;

    private final PatternParser m_patternParser;

    private Collection<Token> m_tokens;

    private Lexer (Document doc, OptionMap options)
    {
        m_doc = doc;
        m_options = options;
        m_eob = Main.isEob (options, doc.getLexer ().getTable ());
        boolean unicode = doc.isUnicode () || Main.isUnicode (options);
        CCL ccl = unicode ? CCL.getCharacterCCL () : CCL.getByteCCL ();
        m_nfaFactory = new NFAFactory (ccl, m_eob);
        m_patternParser = new PatternParser (this, getCCL ());

        m_defaultRule = RuleDoc.createInternalRule (doc.getLexer (), unicode);
    }

    public Document getDocument ()
    {
        return m_doc;
    }

    public int getCaseCount ()
    {
        return m_caseCount;
    }

    int incCaseCounter ()
    {
        return ++m_caseCount;
    }

    public ECS getECS ()
    {
        return m_nfaFactory.getECS ();
    }

    public CCL getCCL ()
    {
        return m_nfaFactory.getCCL ();
    }

    /**
     * After all the patterns have parsed, call this function to check if the lexer
     * has to be aware of beginning of the line condition.
     *
     * @return  if any of the NFAs has BOL requirements
     */
    public boolean hasBolStates ()
    {
        return m_bolStates;
    }

    /**
     * After all the patterns have parsed, call this function to check if there are
     * backups in the statement (i.e. not all states are accepting states).
     *
     * @return  if backups are required in certain cases.
     */
    public boolean hasBackup ()
    {
        return m_backup;
    }

    public DFATable getDFA ()
    {
        return m_dfa;
    }

    /**
     * Checks if the generated lexer uses <code>\0</code> as the end-of-buffer
     * sentinel.  Only then does the DFA table have the end-of-buffer state.
     *
     * @return  true if the lexer uses the end-of-buffer sentinel.
     */
    public boolean isEob ()
    {
        return m_eob;
    }

    /**
     * Gets the transitions on a literal <code>\0</code> in the input.  In
     * the DFA table, <code>\0</code> leads from every state to the
     * end-of-buffer state, since the generated lexer also uses
     * <code>\0</code> as the end-of-buffer sentinel.  When the end-of-buffer
     * state is reached at a <code>\0</code> that is part of the input, the
     * lexer takes the transition from this array instead.
     *
     * @return  the <code>\0</code> transition of each DFA state, or null
     *          if the lexer does not use the end-of-buffer sentinel.
     */
    public int[] getNulTransitions ()
    {
        return m_nul;
    }

    /**
     * Gets the case value that the end-of-buffer state accepts.  It is one
     * more than the largest pattern case value.
     *
     * @return  the case value of the end-of-buffer state.
     */
    public int getEobCase ()
    {
        return m_caseCount + 1;
    }

    public LexerStateDoc[] getLexerStates ()
    {
        return m_lexerStates;
    }

    public int[] getBeginLocations ()
    {
        return m_beginLocations;
    }

    /**
     * Warns about some patterns.  With <code>-lang xtx</code>, each pattern
     * gets a message of its own, with its id.
     *
     * @param   type
     *          the kind of warning.
     * @param   header
     *          the warning.
     * @param   patterns
     *          the patterns of each lexer state, or null.
     */
    private static void warnPatterns (String type, String header, Map<LexerStateDoc, Collection<PatternDoc>> patterns)
    {
        if (patterns == null)
        {
            return;
        }
        boolean collecting = Main.isCollectingMessages ();
        if (!collecting)
        {
            Main.warn (header);
        }
        for (LexerStateDoc lexerStateDoc : patterns.keySet ())
        {
            for (PatternDoc patternDoc : patterns.get (lexerStateDoc))
            {
                String line = "\t<" + lexerStateDoc.getName () + ">" + patternDoc.getPattern ();
                if (collecting)
                {
                    Main.warn (SECTION_LEXER, type, patternDoc.getCallerId (), header + "\n" + line, patternDoc.getLineNumber ());
                }
                else
                {
                    Main.warn (line);
                }
            }
        }
    }

    /**
     * Prints a warning the same way as {@link Main#warn(String)}: to {@code System.err},
     * unless the {@code -quiet} option is set.
     *
     * @param   msg
     *          the warning message.
     */
    public void warn (String msg)
    {
        Main.warn (msg);
    }

    public void parse () throws IOException
    {
        LexerDoc lexer = m_doc.getLexer ();
        if (lexer == null)
            return;
        if (lexer.getLexerState (LexerDoc.INITIAL_STATE) == null)
            throw new NoInitialStateException ();
        boolean lineMode = lexer.isLineMode ();

        File analysisFile = Main.getLexerAnalysisFile (m_options);
        if (analysisFile != null)
            m_out = new PrintStream (new FileOutputStream (analysisFile));

        try
        {
            LexerStateDoc[] lexerStates = lexer.getLexerStates ();
            for (LexerStateDoc lexerState : lexerStates)
            {
                if (m_out != null)
                {
                    m_out.println ("Lexer State:\t" + lexerState.getName ());
                }
                lexerState.addRule (m_defaultRule);

                RuleDoc[] rules = lexerState.getRules ();
                if (rules.length == 0)
                {
                    String msg = WARN_NO_RULES.format (new Object[]{lexerState.getName ()});
                    if (Main.isCollectingMessages ())
                    {
                        Main.warn (SECTION_LEXER, "no-rules", null, msg, 0);
                    }
                    else
                    {
                        warn (msg);
                    }
                }

                ESet startSet = new ESet ();
                ESet bolSet = new ESet ();

                for (RuleDoc rule : rules)
                {
                    for (PatternDoc pattern : rule.getPatterns ())
                    {
                        NFA nfa;
                        if (pattern.getCaseValue () < 0)
                        {
                            int caseValue = incCaseCounter ();
                            pattern.setCaseValue (caseValue);

                            LexerPattern lp = null;
                            try
                            {
                                lp = m_patternParser.parse (pattern.getPrecedence (), pattern.getLineNumber (), pattern.getPattern (), pattern.isNocase ());
                                nfa = lp.constructNFA (m_nfaFactory, caseValue, pattern.getLineNumber (), pattern.isNocase ());
                                if (lp.isBol ())
                                    pattern.setBOL (true);
                                if (nfa.trailContext != 0)
                                    pattern.setTrailContext (nfa.trailContext);
                                pattern.setTrailWholeChars (lp.isTrailWholeChars ());
                                if (lp.isVariableTrail ())
                                {
                                    String[] tables = lp.getTrailTables (m_nfaFactory.getCCL (), pattern.isNocase (), pattern.getLineNumber (), pattern.getPattern ());
                                    pattern.setTrailTables (tables[0], tables[1]);
                                }
                                if (lp.isHeadEmpty (m_nfaFactory.getCCL (), pattern.isNocase ()))
                                {
                                    addEmptyHeadPattern (lexerState, pattern);
                                }
                                pattern.setGroups (lp.getGroups ());
                                pattern.setNewLine (nfa.canMatch ('\n'));
                                pattern.setProperty (PROP_NFA, nfa);
                            }
                            catch (RuntimeException ex)
                            {
                                // the offset is known only for errors found while reading the pattern
                                Main.setErrorSource ("pattern", pattern.getCallerId (), lp == null ? m_patternParser.getErrorOffset () : -1,
                                                     pattern.getLineNumber ());
                                throw ex;
                            }
                        }
                        else
                            nfa = (NFA)pattern.getProperty (PROP_NFA);
                        if (pattern.isBOL ())
                        {
                            m_bolStates = true;
                            bolSet.add (nfa);
                        }
                        else
                        {
                            // NFA that do not have BOL status can start in normal
                            // or BOL cases.
                            bolSet.add (nfa);
                            startSet.add (nfa);
                        }

                        if (m_out != null)
                        {
                            m_out.println ("case " + pattern.getCaseValue () + ": " + pattern.getPattern ());
                            m_out.println ("NFA:");
                            m_out.println (nfa);
                        }
                    }
                }
                lexerState.setProperty (PROP_START_SET, startSet);
                lexerState.setProperty (PROP_BOL_SET, bolSet);
            }

            // swap INITIAL state to the front if possible
            LexerStateDoc lexerState = lexer.getLexerState (LexerDoc.INITIAL_STATE);
            for (int i = 0; i < lexerStates.length; ++i)
            {
                if (lexerStates[i] == lexerState)
                {
                    LexerStateDoc tmp = lexerStates[0];
                    lexerStates[0] = lexerState;
                    lexerStates[i] = tmp;
                    break;
                }
            }

            m_lexerStates = lexerStates;
            m_beginLocations = new int[lexerStates.length];

            m_backupCases = new boolean[m_caseCount + 1];

            if (m_out != null)
            {
                m_out.println ("==== DFA States ====");
            }

            for (int i = 0; i < lexerStates.length; ++i)
            {
                lexerState = lexerStates[i];
                ESet startSet = (ESet)lexerState.getProperty (PROP_START_SET);
                ESet bolSet = (ESet)lexerState.getProperty (PROP_BOL_SET);

                m_beginLocations[i] = m_dfaStates.size ();

                buildDFA (startSet, bolSet, lineMode, lexerStates[i].getName ());

                // check shadowed patterns for each state
                // we do it here because some rules may be used in multiple states
                int[] accepts = m_dfa.getAccepts ();
                for (RuleDoc rule : lexerStates[i].getRules ())
                {
                    for (PatternDoc pattern : rule.getPatterns ())
                    {
                        int caseValue = pattern.getCaseValue ();

                        // check multi-line patterns in line mode
                        if (lineMode &&
                            m_multiLineSet != null)
                        {
                            if (m_multiLineSet.contains (caseValue))
                            {
                                if (m_multiLinePatterns == null)
                                    m_multiLinePatterns = new  HashMap<LexerStateDoc, Collection<PatternDoc>> ();
                                Collection<PatternDoc> patterns = m_multiLinePatterns.get (lexerStates[i]);
                                if (patterns == null)
                                {
                                    patterns = new ArrayList<PatternDoc> ();
                                    m_multiLinePatterns.put (lexerStates[i], patterns);
                                }
                                patterns.add (pattern);
                            }
                        }

                        // check if the pattern is shadowed
                        int a;
                        for (a = m_beginLocations[i]; a < accepts.length; ++a)
                            if (accepts[a] == caseValue)
                                break;
                        if (pattern.isInternal ())
                        {
                            // patterns do not have to cover surrogates that
                            // are not part of a pair
                            if (a < accepts.length && !RuleDoc.SURROGATE_PATTERN.equals (pattern.getPattern ()))
                            {
                                if (m_incompleteStates == null)
                                    m_incompleteStates = new HashSet<LexerStateDoc> ();
                                m_incompleteStates.add (lexerStates[i]);
                            }
                        }
                        else if (a >= accepts.length)
                        {
                            if (m_unusedPatterns == null)
                                m_unusedPatterns = new HashMap<LexerStateDoc, Collection<PatternDoc>> ();
                            Collection<PatternDoc> list = m_unusedPatterns.get (lexerStates[i]);
                            if (list == null)
                            {
                                list = new LinkedList<PatternDoc> ();
                                m_unusedPatterns.put (lexerStates[i], list);
                            }
                            list.add (pattern);
                        }
                    }
                }
            }

            if (m_eob)
            {
                moveNulTransitions ();
            }

            if (m_backup)
            {
                m_backupPatterns = new HashMap<LexerStateDoc, Collection<PatternDoc>> ();
                for (int i = 0; i < lexerStates.length; ++i)
                {
                    for (RuleDoc rule : lexerStates[i].getRules ())
                    {
                        for (PatternDoc pattern : rule.getPatterns ())
                        {
                            if (m_backupCases[pattern.getCaseValue ()])
                            {
                                Collection<PatternDoc> list = m_backupPatterns.get (lexerStates[i]);
                                if (list == null)
                                {
                                    list = new LinkedList<PatternDoc> ();
                                    m_backupPatterns.put (lexerStates[i], list);
                                }
                                list.add (pattern);
                            }
                        }
                    }
                }
            }
        }
        finally
        {
            if (m_out != null)
            {
                m_out.close ();
                m_out = null;
            }
        }
    }

    /**
     * Moves the <code>\0</code> transitions out of the DFA table into
     * {@link #getNulTransitions()}, and adds the end-of-buffer state: an
     * accepting state with no transitions that every <code>\0</code>
     * transition now leads to.  {@link NFAFactory} keeps <code>\0</code> in
     * an equivalence class of its own, so no other character changes.
     */
    private void moveNulTransitions ()
    {
        int nulGroup = getECS ().getGroup (0);
        int size = m_dfa.size ();
        int eobState = size;
        checkStateCount (size + 1);
        m_nul = new int[size + 1];
        for (int i = 0; i < size; ++i)
        {
            DFARow row = m_dfa.getRow (i);
            m_nul[i] = row.getStates ()[nulGroup] & 0xffff;
            row.setState (nulGroup, eobState);
        }

        DFARow eobRow = new DFARow (getECS ().getGroupCount ());
        eobRow.setCaseValue (getEobCase ());
        m_dfa.add (eobRow);
    }

    /**
     * Checks that the state numbers fit in the tables, which have 16 bits for each.
     *
     * @param   count
     *          the number of states.
     * @throws  IllegalArgumentException
     *          if there are too many.
     */
    private static void checkStateCount (int count)
    {
        if (count > Character.MAX_VALUE + 1)
        {
            throw new IllegalArgumentException ("The lexer has more than " + (Character.MAX_VALUE + 1) +
                                                " states.  Use simpler patterns, for example with smaller repeat counts.");
        }
    }

    // just unmark a list of nfa states
    private void unmarknfa (Collection<NFA> col)
    {
        for (NFA nfa : col)
            nfa.mark = false;
    }

    // e_closure computation according to Aho's Dragon book, p119.
    // comments are the algorithm in the book.
    private ESet eClosure (ESet T)
    {
        Vector<NFA> stack = new Vector<NFA> ();
        stack.clear ();

        int Mark;  // Mark is to label nfa states that popped
        int j;

        // 1. push all states in T onto stack
        // 2. initialize e_closure (T) to T;
        stack.addAll (T.getSet ());

        // 3. while stack is not empty
        NFA u, t;
        for (Mark = 0; Mark < stack.size (); Mark++)
        {
            // pop t, the top element, off of stack;
            t = stack.get (Mark);
            // for each state u with an edge from t to u labeled _e_ do
            if (t.thisChar == NFA.EPSILON)
            {
                if ((u = t.next) != null)
                {
                    // if u is not in e_closure (T)
                    if (!(u.mark))
                    {
                        u.mark = true;
                        stack.add (u);  // push u onto stack
                    }
                }
                if ((u = t.next2) != null)
                {
                    // if u is not in e_closure (T)
                    if (!(u.mark))
                    {
                        u.mark = true;
                        stack.add (u);  // push u onto stack
                    }
                }
            }
        }

        ESet st = new ESet ();

        // take only the important states, other states are really useless
        // it is also the important states that make dfa states different
        //
        // for accept states, only store the first one that is the accept
        // state unless that other accept state has outgoing edges.
        NFA lastAcceptNFA = null;
        for (j = 0; j < stack.size (); j++)
        {
            t = stack.get (j);
            //t->mark = false;

            if (t.thisChar == NFA.EPSILON)
            {
                //
                // case by case eliminate unimportant NFA
                //
                if (t.next != null)
                    continue;

                if (lastAcceptNFA == null)
                    lastAcceptNFA = t;
                else if (lastAcceptNFA == t)
                    continue;
                else if (lastAcceptNFA.precedence < t.precedence && t.next2 == null)
                    continue;
                else if (lastAcceptNFA.precedence > t.precedence)
                {
                    if (lastAcceptNFA.next2 == null)
                        st.getSet ().remove (lastAcceptNFA);
                    lastAcceptNFA = t;
                }
            }
            st.add (t);
        }
        unmarknfa (stack);

        return st;
    }

    // move pass e_stack to e_closure
    // a few changes to make it run faster
    private ESet move (ESet T, int a)
    {
        ESet s = new ESet ();

        for (NFA n : T.getSet ())
        {
            // nocase characters were turned into character sets by NFAFactory
            if (n.thisChar == a ||
                (n.thisChar == NFA.ISCCL && n.charSet[a]))
            {
                if (n.next != null)
                {
                    s.add (n.next);
                }
                if (n.next2 != null)
                {
                    s.add (n.next2);
                }
            }
        }
        return s;
    }

    private void printState (int stateId, String type, ESet set)
    {
        if (m_out != null)
        {
            if (type == null)
            {
                m_out.println ("State ID: " + stateId);
            }
            else
            {
                m_out.println ("State ID: " + stateId + "\t" + type);
            }
            m_out.println (set);
        }
    }

    private int buildDFA (ESet startSet, ESet bolSet, boolean lineMode, String stateName)
    {
        int j, a;

        TreeMap<ESet, Integer> statesSet = new TreeMap<ESet, Integer> ();

        ECS ecs = getECS ();
        int groupCount = ecs.getGroupCount ();
        int[] lookup = ecs.getLookup ();

        int Mark;

        ESet s0 = eClosure (startSet);
        ESet s1 = eClosure (bolSet);

        int dfaBase = m_dfa.size ();
        int esetBase = m_dfaStates.size ();

        // initially, e_closure (s0) is the only state in _Dstates and it is unmarked
        m_dfaStates.add (s0);
        printState ((m_dfaStates.size () - 1), stateName + " Start", s0);

        if (m_bolStates)
        {
            m_dfaStates.add (s1);
            printState ((m_dfaStates.size () - 1), "BOL", s1);
        }

        int nlGroup = ecs.getGroup ('\n');

        // while there is an unmarked state T in _Dstates
        for (Mark = esetBase; Mark < m_dfaStates.size (); Mark++)
        {
            // mark T;
            ESet T = m_dfaStates.get (Mark);

            NFA n = T.isAccept ();

            DFARow row = new DFARow (groupCount);
            if (n != null) // set row accept conditions and values
            {
                row.setCaseValue (n.caseValue);
            }
            else
            {
                // this state is not an accept state
                //row.accept = 0;
                row.setCaseValue (0);

                // mark that there is a state that is non-accepting
                if (Mark > esetBase)
                {
                    if (Mark > esetBase + 1 || !m_bolStates)
                    {
                        m_backup = true;

                        // also mark the NFA states that lead to this non-accepting DFA state

                        for (NFA nfa : T.getSet ())
                        {
                            NFA s = nfa.last ();
                            m_backupCases[s.caseValue] = true;
                        }
                    }
                }
            }

            // for each input symbol a do
            for (j = 0; j < groupCount; ++j)
            {
                a = lookup[j];

                // U := e_closure (move (T, a));
                ESet U = eClosure (move (T, a));

                if (U.getSet ().size () == 0)
                {
                    row.setState (j, 0);
                    continue;
                }

                if (lineMode)
                {
                    if (T.isEol ())
                    {
                        // We are doing additional matching after encountering '\n',
                        // so we must be dealing with multi-line patterns.
                        Set<NFA> nfas = T.getSet ();
                        for (NFA nfa : nfas)
                        {
                            if (m_multiLineSet == null)
                                m_multiLineSet = new HashSet<Integer> ();
                            m_multiLineSet.add (nfa.caseValue);
                        }
                    }

                    if (j == nlGroup)
                    {
                        U.setEol (true);
                    }
                }

                // if U is not in _Dstates
                // add U as an unmarked state to _Dstates
                int toState;
                Integer value = statesSet.get (U);
                if (value == null)
                {
                    m_dfaStates.add (U);
                    statesSet.put (U, new Integer (m_dfaStates.size () - 1));
                    checkStateCount (m_dfaStates.size ());
                    toState = m_dfaStates.size () - 1;
                    U.setStateId (toState);

                    printState (toState, null, U);
                }
                else
                {
                    toState = value.intValue ();
                }

                // Dtran[T, a] := U
                row.setState (j, toState);
            }

            m_dfa.add (row);        // add to the DFA table
        }
        return dfaBase;
    }

    public Map<LexerStateDoc, Collection<PatternDoc>> getMultiLinePatterns ()
    {
        return m_multiLinePatterns;
    }

    public Map<LexerStateDoc, Collection<PatternDoc>> getUnusedPatterns ()
    {
        return m_unusedPatterns;
    }

    /**
     * Gets the patterns with trailing context whose part before the trailing
     * context can match the empty string.
     *
     * @return  the patterns by the state where they are first used, or null if
     *          there are none.
     */
    public Map<LexerStateDoc, Collection<PatternDoc>> getEmptyHeadPatterns ()
    {
        return m_emptyHeadPatterns;
    }

    private void addEmptyHeadPattern (LexerStateDoc lexerState, PatternDoc pattern)
    {
        if (m_emptyHeadPatterns == null)
        {
            m_emptyHeadPatterns = new LinkedHashMap<LexerStateDoc, Collection<PatternDoc>> ();
        }
        Collection<PatternDoc> list = m_emptyHeadPatterns.get (lexerState);
        if (list == null)
        {
            list = new ArrayList<PatternDoc> ();
            m_emptyHeadPatterns.put (lexerState, list);
        }
        list.add (pattern);
    }

    public Map<LexerStateDoc, Collection<PatternDoc>> getBackupPatterns ()
    {
        return m_backupPatterns;
    }

    public Set<LexerStateDoc> getIncompleteStates ()
    {
        return m_incompleteStates;
    }

    public Collection<Token> getTokens ()
    {
        if (m_tokens == null)
        {
            TokensDoc[] tokensDocs = m_doc.getTokens ();
            if (tokensDocs != null)
            {
                Map<String, Token> terminals = new HashMap<String, Token> ();
                Map<Integer, Token> terminalMap = new HashMap<Integer, Token> ();
                Map<Integer, String> symbolMap = new TreeMap<Integer, String> ();
                ArrayList<Token> tokens = new ArrayList<Token> ();
                TerminalUtils.parseTerminals (terminals,
                                              terminalMap,
                                              symbolMap,
                                              tokens,
                                              tokensDocs);
                m_tokens = tokens;
            }
        }
        return m_tokens;
    }
}
