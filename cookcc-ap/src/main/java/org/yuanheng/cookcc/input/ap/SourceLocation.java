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
package org.yuanheng.cookcc.input.ap;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;

import com.sun.source.util.TreePath;

/**
 * Where in the Java source a grammar item came from, so that an error in it can be reported on the
 * annotation through the compiler's Messager, or through the compiler's syntax tree API when the
 * annotation is only known by its place in the source.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
class SourceLocation
{
    final Element m_element;
    final AnnotationMirror m_mirror;
    /** the annotation in the source, or null to use the element and the mirror */
    final TreePath m_path;

    SourceLocation (Element element)
    {
        this (element, (AnnotationMirror)null);
    }

    SourceLocation (Element element, AnnotationMirror mirror)
    {
        m_element = element;
        m_mirror = mirror;
        m_path = null;
    }

    SourceLocation (Element element, TreePath path)
    {
        m_element = element;
        m_mirror = null;
        m_path = path;
    }
}
