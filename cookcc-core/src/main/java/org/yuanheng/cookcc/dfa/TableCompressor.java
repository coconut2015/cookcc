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
package org.yuanheng.cookcc.dfa;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.TreeMap;

import org.yuanheng.cookcc.lexer.ECS;

/**
 * @author  Heng Yuan
 */
class TableCompressor
{
    private final static short SHORT_MIN = Short.MIN_VALUE;
    /** Only the previous SEARCH_WINDOW states are considered as templates for a state. */
    private final static int SEARCH_WINDOW = 256;
    /** A state whose default chain is already this deep is not used as a template. */
    final static int MAX_CHAIN_DEPTH = 3;

    private static class ErrorVector implements Comparable<ErrorVector>
    {
        private short[] m_error;

        public ErrorVector (DFARow row, short defaultValue)
        {
            m_error = row.getStates ().clone ();

            // Like flex's templates, the error vector holds the default value on every
            // column that is not an error. Columns where the row differs from the default
            // are stored in the row itself, which is probed first, so they never reach
            // the error vector.
            for (int i = 0; i < m_error.length; ++i)
            {
                if (m_error[i] != 0)
                {
                    m_error[i] = defaultValue;
                }
            }
        }

        public short[] getError ()
        {
            return m_error;
        }

        public void setError (short[] error)
        {
            m_error = error;
        }

        @Override
        public int compareTo (ErrorVector other)
        {
            int size = m_error.length;
            for (int i = 0; i < size; ++i)
            {
                if (m_error[i] != other.m_error[i])
                {
                    return m_error[i] - other.m_error[i];
                }
            }
            return 0;
        }
    }

    private final DFATable m_dfa;
    private final DFATable m_dfaCopy;

    // the minimum repeat percentage a default value has to have, other
    // wise, we won't use the error state
    private final int MINREPEAT = 50;
    private final int GOODREPEAT;
    private final int m_rowSize;

    private final ArrayList<ErrorVector> m_errors = new ArrayList<ErrorVector> ();
    private final TreeMap<ErrorVector, Short> m_errorMap = new TreeMap<ErrorVector, Short> ();
    private final TreeMap<Integer, ArrayList<Short>> m_fillMap = new TreeMap<Integer, ArrayList<Short>> ();

    private short[] m_next;
    private short[] m_check;
    private short[] m_base;
    private short[] m_default;
    private int[] m_depth;

    private final ECS m_ecsError;

    private boolean m_useDefault = true;
    private boolean m_useMeta = true;

    public TableCompressor (DFATable dfa)
    {
        m_dfa = dfa;
        m_dfaCopy = dfa.clone ();

        m_rowSize = dfa.getRow (0).getStates ().length;

        GOODREPEAT = m_rowSize * MINREPEAT / 100;

        m_ecsError = new ECS (m_rowSize - 1);

        m_default = resize (null, m_dfaCopy.size (), SHORT_MIN);
        m_base = new short[m_dfaCopy.size ()];
    }

    static short[] resize (short[] src, int newSize, short fill)
    {
        if (src != null)
        {
            if (src.length == newSize)        // no need to do anything in this case.
                return src;
        }

        short[] newArray = new short[newSize];
        int start;
        if (src != null)
        {
            System.arraycopy (src, 0, newArray, 0, src.length);
            start = src.length;
        }
        else
            start = 0;
        for (int i = start; i < newSize; ++i)
            newArray[i] = fill;
        return newArray;
    }

    //
    // Statistics gathering routines
    //

    // find out the # of zeros (i.e. errors) in the state
    private int getErrorCount (int state)
    {
        int count = 0;
        short[] cols = m_dfa.getRow (state).getStates ();
        for (short c : cols)
            if (c == 0)
                ++count;
        return count;
    }

    // find out the # of values that are neither the given
    // repeat value nor 0
    private int getNonDefaultDiff (int state, short repeatValue)
    {
        int diff = 0;
        short[] cols = m_dfa.getRow (state).getStates ();

        for (short c : cols)
            if (c != repeatValue && c != 0)
                ++diff;

        return diff;
    }

    // get the difference between two states
    private int getStateDiff (int state1, int state2)
    {
        int diff = 0;
        short[] cols1 = m_dfa.getRow (state1).getStates ();
        short[] cols2 = m_dfa.getRow (state2).getStates ();

        for (int i = 0; i < cols1.length; ++i)
            if (cols1[i] != cols2[i])
                ++diff;

        return diff;
    }

    //
    // process the DFA state such that it can be used for compression
    // note, it destroys the DFA in the process!
    //
    private void cleanStateRepeat (int state, int repeatValue)
    {
        short[] cols = m_dfaCopy.getRow (state).getStates ();
        for (int i = 0; i < cols.length; ++i)
            if (cols[i] == repeatValue || cols[i] == 0)
                cols[i] = SHORT_MIN;
    }

    //
    // process the DFA state such that it can be used for compression
    // note, it destroys the DFA in the process!
    //
    private void cleanStateDiff (int state1, int state2)
    {
        short[] cols1 = m_dfaCopy.getRow (state1).getStates ();
        short[] cols2 = m_dfa.getRow (state2).getStates ();

        for (int i = 0; i < cols1.length; ++i)
            if (cols1[i] == cols2[i])
                cols1[i] = SHORT_MIN;
    }

    //
    // Get the difference between two states, and also retrieves
    // the block min and max index.
    //
    private int getStateDiffBlock (int state1, int state2, int[] minMax)
    {
        short[] cols1 = m_dfa.getRow (state1).getStates ();
        short[] cols2 = m_dfa.getRow (state2).getStates ();

        int size = cols1.length;
        int i;

        // scan from the left side
        for (i = 0; i < size; i++)
        {
            if (cols1[i] != cols2[i])
                break;
        }

        if (i == size)
        {
            minMax[0] = 0;
            minMax[1] = 0;
            return 0;
        }

        minMax[0] = i;

        // scan from the right side
        for (i = size - 1; i >= 0; i--)
        {
            if (cols1[i] != cols2[i])
                break;
        }
        minMax[1] = i;

        return minMax[1] - minMax[0] + 1;
    }

    private static void checkLimit (int value, String what)
    {
        if (value > Short.MAX_VALUE)
        {
            throw new IllegalStateException (
                "The DFA is too large for the compressed table format (" +
                what + " " + value + " > " + Short.MAX_VALUE +
                "). Use the ecs table instead.");
        }
    }

    /** Returns the row to pack for a state: a DFA row, or an error vector for ids past the DFA. */
    private short[] getPackedRow (int state)
    {
        if (state < m_dfaCopy.size ())
        {
            return m_dfaCopy.getRow (state).getStates ();
        }
        else
        {
            return m_errors.get (state - m_dfaCopy.size ()).getError ();
        }
    }

    //
    // obtain the min max of the processed block
    // and return the block size
    //
    private int getBlockSize (int state, int[] minMax)
    {
        short[] cols = getPackedRow (state);

        int size = cols.length;
        int i;

        // scan from left
        for (i = 0; i < size; ++i)
        {
            if (cols[i] != SHORT_MIN)
            {
                break;
            }
        }

        if (i == size)
        {
            minMax[0] = 0;
            minMax[1] = 0;
            return 0;
        }

        minMax[0] = i;

        // scan from right
        for (i = size - 1; i > 0; --i)
        {
            if (cols[i] != SHORT_MIN)
            {
                break;
            }
        }

        minMax[1] = i;

        return minMax[1] - minMax[0] + 1;
    }

    private int getHoleSize (int state, int min, int max)
    {
        int holes = 0;
        short[] cols = getPackedRow (state);
        for (int i = min; i <= max; ++i)
        {
            if (cols[i] == SHORT_MIN)
            {
                ++holes;
            }
        }
        return holes;
    }

    //
    // findRepeat finds the most repeated value in a DFA row other
    // than zero.  If all values are zeros, then just count of zero
    // is reported
    //
    private static int findRepeat (DFARow row, short[] repeatValue)
    {
        short lastRepeat;
        int i;
        int repeatCount;
        int lastRepeatCount;

        // first duplicate the column
        short[] cols = row.getStates ().clone ();
        Arrays.sort (cols);
        int size = cols.length;

        // then find the highest repeated value
        lastRepeat = 0;
        lastRepeatCount = 0;
        repeatCount = 1;

        // count the error states first
        for (i = 0; i < size; i++)
        {
            if (cols[i] != 0)
                break;
        }

        if (i == size) // hmm, all transitions are error transitions
        {
            repeatValue[0] = 0;
            return i;
        }

        i++;
        for (; i < size; i++)
        {
            if (cols[i] == cols[i - 1])
                repeatCount++;
            else
            {
                if (repeatCount > lastRepeatCount)
                {
                    lastRepeatCount = repeatCount;
                    lastRepeat = cols[i - 1];
                }
                repeatCount = 1;
            }
        }

        if (repeatCount > lastRepeatCount)
        {
            lastRepeatCount = repeatCount;
            lastRepeat = cols[i - 1];
        }

        repeatValue[0] = lastRepeat;
        return lastRepeatCount;
    }


    //
    // figure out the error states
    //
    private short addErrorState (int thisState, short defaultValue)
    {
        ErrorVector ev = new ErrorVector (m_dfaCopy.getRow (thisState), defaultValue);

        //
        // Check if the state is all errors.  If so, we could simply
        // make the default state as SHRT_MIN
        //
        int i;
        short[] cols = ev.getError ();
        for (i = 0; i < cols.length; i++)
            if (cols[i] != 0 && cols[i] != SHORT_MIN)
                break;
        if (i == cols.length)
            return SHORT_MIN;

        //
        // then check if the error state is already in the error array
        //
        Short errorId = m_errorMap.get (ev);
        if (errorId != null)
            return errorId.shortValue ();

        //
        // so the error is new
        //
        checkLimit (m_dfaCopy.size () + m_errors.size () + 1, "states");
        m_errors.add (ev);

        //
        // check if it creates new equivalent classes
        //
        m_ecsError.add (ev.getError ());

        //
        // then add the array iterator to the search set
        //
        errorId = new Short ((short)(m_dfaCopy.size () + m_errors.size () - 1));
        m_errorMap.put (ev, errorId);
        return errorId.shortValue ();
    }

    private void addBlock (short thisState)
    {
        int[] minMax = new int[2];
        int blockSize = getBlockSize (thisState, minMax);
        int min = minMax[0];
        int max = minMax[1];

        // don't have to do fill for block size of 0
        if (blockSize > 0)
        {
            Integer holes = new Integer (getHoleSize (thisState, min, max));
            ArrayList<Short> v = m_fillMap.get (holes);
            if (v == null)
            {
                v = new ArrayList<Short> ();
                m_fillMap.put (holes, v);
            }
            v.add (new Short (thisState));
        }
    }

    //
    //   create block/hole information of state with a repeatValue
    //
    private void processStateRepeat (short state, short repeatValue, int repeatCount)
    {
        //
        // check if there are enough repeats for the repeatValue.
        // if not, we will disregard it as a repeatValue and saves
        // us from storing the error state.  This step also greatly
        // reduces # of error state equivalent classes
        //

        if (repeatCount == 1 || repeatCount < GOODREPEAT)
        {
            repeatValue = 0;
            m_default[state] = SHORT_MIN;
        }
        else
        {
            // we calculate an error state as well
            m_default[state] = addErrorState (state, repeatValue);
        }

        cleanStateRepeat (state, repeatValue);
        addBlock (state);
    }

    //
    //   create block/hole information of thisState using cmpState as
    //   the template.
    //
    private void processStateDiff (short thisState, short cmpState)
    {
        m_default[thisState] = cmpState;
        cleanStateDiff (thisState, cmpState);

        addBlock (thisState);
    }

    //
    //   shrink ErrorVector's in _errorArray and error vector's
    //   default
    //
    private void processErrorStates ()
    {
        int size = m_errors.size ();
        int[] minMax = new int[2];
        for (int i = 0; i < size; ++i)
        {
            ErrorVector ev = m_errors.get (i);
            int errorGroups = m_ecsError.getGroupCount ();
            short[] cols = ev.getError ();
            short[] newArray = new short[errorGroups];
            int[] groups = m_ecsError.getLookup ();
            for (int j = 0; j < errorGroups; ++j)
            {
                if (cols[groups[j]] == 0)
                {
                    newArray[j] = SHORT_MIN;
                }
                else
                {
                    newArray[j] = cols[groups[j]];
                }
            }
            ev.setError (newArray);

            int stateNum = i + m_dfaCopy.size ();

            int blockSize = getBlockSize (stateNum, minMax);
            // don't have to do fill for block size of 0
            if (blockSize > 0)
            {
                Integer holes = new Integer (getHoleSize (stateNum, minMax[0], minMax[1]));

                ArrayList<Short> v = m_fillMap.get (holes);
                if (v == null)
                {
                    v = new ArrayList<Short> ();
                    m_fillMap.put (holes, v);
                }
                v.add (new Short ((short)stateNum));
            }
        }
    }

    //
    //   1st parse each DFA states into _noCompressList, _fullCompressList
    //   and _blockListMap.  For states that contain holes, also put it into
    //   _holeSet.
    //
    //   2nd step basically fills all holes in the _holeSet
    //
    private void processDFAStates ()
    {
        short i;
        int repeatCount;
        short[] repeatValue = new short[1];

        //
        // process each state to see the repeats, holes, etc
        //
        int diff;
        short cmpState;

        for (i = 0; i < m_dfaCopy.size (); i++)
        {
            repeatCount = findRepeat (m_dfaCopy.getRow (i), repeatValue);

            int hardDiff = getErrorCount (i);
            diff = getNonDefaultDiff (i, repeatValue[0]);
            cmpState = i;

            if (repeatCount < GOODREPEAT)
                diff = hardDiff;

            // looking for a state that minimizes the
            // difference
            if (repeatCount != m_rowSize)
            {
                int stateDiff = m_rowSize;
                short stateCmp = 0;

                // find the minimal difference state
                for (short j = (short)Math.max (0, i - SEARCH_WINDOW); j < i; ++j)
                {
                    if (m_depth[j] >= MAX_CHAIN_DEPTH)
                    {
                        continue;
                    }
                    int d = getStateDiff (i, j);
                    if (d < stateDiff)
                    {
                        stateCmp = j;
                        stateDiff = d;
                    }
                    else if (d == stateDiff)
                    {
                        // for two same diff's, pick the smaller block size
                        int[] minMax = new int[2];
                        int b1, b2;
                        b1 = getStateDiffBlock (i, stateCmp, minMax);
                        b2 = getStateDiffBlock (i, j, minMax);
                        if (b2 < b1)
                        {
                            stateCmp = j;
                            stateDiff = d;
                        }
                    }
                }

                if (stateDiff < diff)
                {
                    cmpState = stateCmp;
                    diff = stateDiff;
                }
            }

            // process the DFA state and add it to error state where
            // applicable

            if (i == cmpState)
            {
                m_depth[i] = 0;
                processStateRepeat (i, repeatValue[0], repeatCount);
            }
            else
            {
                m_depth[i] = m_depth[cmpState] + 1;
                processStateDiff (i, cmpState);
            }
        }
    }

    private boolean canFill (int state, int min, int max, int pos)
    {
        int bound = m_next.length;
        short[] column = getPackedRow (state);
        for (pos = pos + min; pos < bound && min <= max; ++pos, ++min)
        {
            if (column[min] != SHORT_MIN &&
                m_next[pos] != SHORT_MIN)
            {
                return false;
            }
        }
        return true;
    }

    //
    // do the actual filling
    //
    private void doFill (short state, int min, int max, int pos)
    {
        int bound = pos + max + 1;

        // allocate space if necessary
        if (bound > m_next.length)
        {
            checkLimit (bound, "table entries");
            m_next = resize (m_next, bound, SHORT_MIN);
            m_check = resize (m_check, bound, SHORT_MIN);
        }

        m_base[state] = (short)pos;

        // now do the fill
        short[] column = getPackedRow (state);
        for (pos = pos + min; min <= max; ++pos, ++min)
        {
            if (column[min] != SHORT_MIN)
            {
                m_next[pos] = column[min];
                m_check[pos] = state;
            }
        }
    }

    private void doFillState (short state)
    {
        // pretty dumb algorithm here
        //
        // just going through all the holes and see
        // if there is an available position

        int[] minMax = new int[2];

        getBlockSize (state, minMax);

        int size = m_next.length;

        int min = minMax[0];
        int max = minMax[1];

        for (int i = 0; i < size; ++i)
        {
            if (canFill (state, min, max, i))
            {
                doFill (state, min, max, i);
                return;
            }
        }
        doFill (state, min, max, size);
    }

    private void doFillStates ()
    {
        Integer[] holeSizes = m_fillMap.keySet ().toArray (new Integer[m_fillMap.size ()]);

        // fill the states from the biggest to the smallest
        for (int i = holeSizes.length - 1; i >= 0; --i)
        {
            Integer holeSize = holeSizes[i];
            for (Short state : m_fillMap.get (holeSize))
                doFillState (state.shortValue ());
        }
    }

    void compute ()
    {
        checkLimit (m_dfaCopy.size (), "states");

        m_next = new short[0];
        m_check = new short[0];
        m_default = resize (m_default, m_dfaCopy.size (), SHORT_MIN);
        m_base = resize (m_base, m_dfaCopy.size (), (short)0);
        m_depth = new int[m_dfaCopy.size ()];

        processDFAStates ();

        //
        // expand the base/default array to count error vectors
        //
        m_base = resize (m_base, m_dfaCopy.size () + m_errors.size (), (short)0);
        m_default = resize (m_default, m_dfaCopy.size () + m_errors.size (), SHORT_MIN);

        //
        // determine if _yy_meta is necessary
        //
        if (m_ecsError.getGroupCount () <= 1)
            m_useMeta = false;
        else
            m_useMeta = true;

        //
        // process the error states
        //
        processErrorStates ();

        //
        // fill the table
        //
        doFillStates ();

        //
        // check if we really need m_default
        //
        m_useDefault = false;
        for (int i = 0; i < m_default.length; ++i)
            if (m_default[i] != SHORT_MIN)
            {
                m_useDefault = true;
                break;
            }
        if (!m_useDefault)
            m_default = new short[0];

        //
        // Make sure every lookup stays inside m_next and m_check. A DFA state
        // reads base + [0, m_rowSize), an error vector reads base + [0, number
        // of error groups), and the default error state, placed at
        // m_next.length below, reads [0, number of error groups).
        //
        int errorGroups = m_ecsError.getGroupCount ();
        int needed = 0;
        for (int i = 0; i < m_base.length; ++i)
        {
            int width;
            if (i < m_dfaCopy.size ())
            {
                width = m_rowSize;
            }
            else
            {
                width = errorGroups;
            }
            needed = Math.max (needed, m_base[i] + width);
        }
        if (m_useDefault)
        {
            needed = Math.max (needed, m_next.length + errorGroups);
        }
        int expand = Math.max (0, needed - m_next.length);

        short defaultError = (short)m_base.length;

        if (m_useDefault)
        {
            m_default = resize (m_default, m_default.length + 1, defaultError);
            m_base = resize (m_base, m_base.length + 1, (short)m_next.length);
        }
        m_next = resize (m_next, m_next.length + expand, (short)0);
        m_check = resize (m_check, m_next.length, defaultError);

        //
        // now process m_default
        //
        if (m_useDefault)
        {
            for (int i = 0; i < m_default.length; ++i)
            {
                if (m_default[i] == SHORT_MIN)
                {
                    m_default[i] = defaultError;
                }
            }
        }
        else
        {
            m_default = null;
        }

        //
        // process all SHRT_MIN in m_check and m_next to 0
        //
        for (int i = 0; i < m_check.length; ++i)
        {
            if (m_check[i] == SHORT_MIN)
                m_check[i] = defaultError;
            if (m_next[i] == SHORT_MIN)
                m_next[i] = 0;
        }

        checkLimit (m_base.length, "states");
        checkLimit (m_next.length, "table entries");
    }

    short[] getNext ()
    {
        return m_next;
    }

    short[] getCheck ()
    {
        return m_check;
    }

    short[] getBase ()
    {
        return m_base;
    }

    short[] getDefault ()
    {
        return m_default;
    }

    short[] getMeta ()
    {
        if (m_useDefault && m_useMeta)
        {
            int[] groups = m_ecsError.getGroups ();
            short[] meta = new short[groups.length];
            for (int i = 0; i < groups.length; ++i)
                meta[i] = (short)groups[i];
            return meta;
        }
        return null;
    }

    boolean getError ()
    {
        return m_default != null;
    }
}
