/*
 * Copyright (c) 2008-2013, Heng Yuan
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
package freemarker.core;

import java.util.List;

import freemarker.template.*;

/**
 * The method returned by <code>?hex</code>.  It takes one argument, the
 * minimum number of digits, and returns the formatted string.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
@SuppressWarnings ("rawtypes")
class Hexanizer implements TemplateMethodModelEx
{
    /** The number to format. */
    int value;

    Hexanizer (int value)
    {
        super ();
        this.value = value;
    }

    public TemplateModel exec (List args) throws TemplateModelException
    {
        if (args.size () != 1)
            throw new TemplateModelException ("number?hex(...) requires exactly 1 argument");

        Object obj = args.get (0);
        if (!(obj instanceof TemplateNumberModel))
            throw new TemplateModelException ("Parameter to ?hex(...) must be a number.");

        String strValue = Integer.toHexString (value);
        int minLength = ((TemplateNumberModel)obj).getAsNumber ().intValue ();
        int numLeadingZeros = minLength - strValue.length ();
        String prependStr = "";
        while (numLeadingZeros > 0)
        {
            prependStr += "0";
            numLeadingZeros--;
        }
        return new SimpleScalar (prependStr + strValue);
    }
}
