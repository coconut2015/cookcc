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
package org.yuanheng.cookcc.codegen;

/**
 * The template source with markers, and the template lines of the
 * markers.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class MarkedSource
{
    private final String m_source;
    private final int[] m_markers;

    MarkedSource (String source, int[] markers)
    {
        m_source = source;
        m_markers = markers;
    }

    public String getSource ()
    {
        return m_source;
    }

    /**
     * Gets the template lines of the markers.  0 is the marker at the
     * start of the template, any other value is the line of the
     * directive that the marker follows.
     *
     * @return  the marker lines in ascending order.
     */
    public int[] getMarkers ()
    {
        return m_markers;
    }
}
