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
package freemarker.core;

import java.util.IdentityHashMap;

/**
 * The string fields declared so far for the class being generated.  Each
 * thread has its own, so that classes generated at the same time on
 * different threads do not share field numbers.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class JavaStringResourceState
{
    /** Maps each array, by identity, to the expression that joins its string fields. */
    final IdentityHashMap<Object, String> stringResources = new IdentityHashMap<Object, String> ();
    /** The number of the last string field declared in the current class. */
    int stringCounter = 0;
}
