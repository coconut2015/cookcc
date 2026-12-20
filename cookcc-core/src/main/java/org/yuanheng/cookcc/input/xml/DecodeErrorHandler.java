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
package org.yuanheng.cookcc.input.xml;

import java.io.File;

import org.w3c.dom.Element;

import cookxml.core.exception.CookXmlException;
import cookxml.core.exception.CreatorException;
import cookxml.core.exception.NoCreatorException;
import cookxml.core.exception.SetterException;
import cookxml.core.interfaces.ExceptionHandler;

import org.yuanheng.cookcc.exception.FatalErrorException;

/**
 * Turns an error in decoding the XML document, such as an unknown tag or
 * attribute, into a {@link FatalErrorException} whose message starts with
 * the file name and line.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class DecodeErrorHandler implements ExceptionHandler
{
    private final File m_file;

    DecodeErrorHandler (File file)
    {
        m_file = file;
    }

    @Override
    public void handleException (String msg, Exception ex)
    {
        // An error in a child tag reaches here again, wrapped in the
        // exception of each tag around it.  Report it only once.
        for (Throwable t = ex; t != null; t = t.getCause ())
        {
            if (t instanceof FatalErrorException)
            {
                throw (FatalErrorException)t;
            }
        }
        Element element = null;
        if (ex instanceof CreatorException)
        {
            element = ((CreatorException)ex).element;
        }
        if (element == null && ex instanceof CookXmlException && ((CookXmlException)ex).decodeEngine != null)
        {
            element = ((CookXmlException)ex).decodeEngine.getCurrentElement ();
        }

        String error;
        if (ex instanceof NoCreatorException)
        {
            error = "unknown tag <" + ((NoCreatorException)ex).tag + ">";
        }
        else if (ex instanceof SetterException)
        {
            SetterException setterEx = (SetterException)ex;
            error = "invalid attribute " + setterEx.attribute + "=\"" + setterEx.value + "\" in <" + setterEx.tag + ">";
        }
        else if (getRootMessage (ex) != null)
        {
            // such as an error that a creator threw
            error = getRootMessage (ex);
        }
        else if (msg != null)
        {
            error = msg;
        }
        else
        {
            error = ex.toString ();
        }

        StringBuilder builder = new StringBuilder (m_file.getPath ());
        Object line = element == null ? null : element.getUserData ("line");
        if (line != null)
        {
            builder.append (':').append (line);
        }
        builder.append (": ").append (error);
        throw new FatalErrorException (builder.toString ());
    }

    /**
     * Gets the message of the exception at the bottom of the causes.  Those
     * above it only describe the objects inside CookXml.
     *
     * @return  the message, or null if there is no cause, or it has no message.
     */
    private static String getRootMessage (Exception ex)
    {
        Throwable root = ex;
        while (root.getCause () != null)
        {
            root = root.getCause ();
        }
        return root == ex ? null : root.getMessage ();
    }
}
