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
/**
 * Prints ok, and exits with the code given as the argument.  With a second
 * argument, there is no new line after ok.
 *
 * @author  Heng Yuan
 */
public class Driver
{
    public static void main (String[] args)
    {
        System.out.print (args.length > 1 ? "ok" : "ok\n");
        System.exit (Integer.parseInt (args[0]));
    }
}
