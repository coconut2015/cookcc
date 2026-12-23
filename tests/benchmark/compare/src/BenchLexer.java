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
package bench;

import java.io.IOException;

/**
 * What all of the lexers have in common.  Each JVM that measures loads only one
 * subclass, so that the JIT compiler can inline its methods.
 */
public abstract class BenchLexer
{
    /** Returns the number of the next token, or 0 at the end of the input. */
    public abstract int next () throws IOException;

    public abstract int length ();

    public abstract String text ();
}
