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

import java.io.FileInputStream;
import java.io.IOException;

import org.yuanheng.cookcc.*;

/**
 * A lexer with a pattern for each word of five letters.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class LargeLexer extends Parser
{
    @CookCCToken
    static enum Token
    {
        WORD, NAME
    }

    private int m_skipped;

    @Lexs (patterns = {
        @Lex (pattern = "aaaaa", token = "WORD"),
        @Lex (pattern = "aaaab", token = "WORD"),
        @Lex (pattern = "aaaac", token = "WORD"),
        @Lex (pattern = "aaaad", token = "WORD"),
        @Lex (pattern = "aaaba", token = "WORD"),
        @Lex (pattern = "aaabb", token = "WORD"),
        @Lex (pattern = "aaabc", token = "WORD"),
        @Lex (pattern = "aaabd", token = "WORD"),
        @Lex (pattern = "aaaca", token = "WORD"),
        @Lex (pattern = "aaacb", token = "WORD"),
        @Lex (pattern = "aaacc", token = "WORD"),
        @Lex (pattern = "aaacd", token = "WORD"),
        @Lex (pattern = "aaada", token = "WORD"),
        @Lex (pattern = "aaadb", token = "WORD"),
        @Lex (pattern = "aaadc", token = "WORD"),
        @Lex (pattern = "aaadd", token = "WORD"),
        @Lex (pattern = "aabaa", token = "WORD"),
        @Lex (pattern = "aabab", token = "WORD"),
        @Lex (pattern = "aabac", token = "WORD"),
        @Lex (pattern = "aabad", token = "WORD"),
        @Lex (pattern = "aabba", token = "WORD"),
        @Lex (pattern = "aabbb", token = "WORD"),
        @Lex (pattern = "aabbc", token = "WORD"),
        @Lex (pattern = "aabbd", token = "WORD"),
        @Lex (pattern = "aabca", token = "WORD"),
        @Lex (pattern = "aabcb", token = "WORD"),
        @Lex (pattern = "aabcc", token = "WORD"),
        @Lex (pattern = "aabcd", token = "WORD"),
        @Lex (pattern = "aabda", token = "WORD"),
        @Lex (pattern = "aabdb", token = "WORD"),
        @Lex (pattern = "aabdc", token = "WORD"),
        @Lex (pattern = "aabdd", token = "WORD"),
        @Lex (pattern = "aacaa", token = "WORD"),
        @Lex (pattern = "aacab", token = "WORD"),
        @Lex (pattern = "aacac", token = "WORD"),
        @Lex (pattern = "aacad", token = "WORD"),
        @Lex (pattern = "aacba", token = "WORD"),
        @Lex (pattern = "aacbb", token = "WORD"),
        @Lex (pattern = "aacbc", token = "WORD"),
        @Lex (pattern = "aacbd", token = "WORD"),
        @Lex (pattern = "aacca", token = "WORD"),
        @Lex (pattern = "aaccb", token = "WORD"),
        @Lex (pattern = "aaccc", token = "WORD"),
        @Lex (pattern = "aaccd", token = "WORD"),
        @Lex (pattern = "aacda", token = "WORD"),
        @Lex (pattern = "aacdb", token = "WORD"),
        @Lex (pattern = "aacdc", token = "WORD"),
        @Lex (pattern = "aacdd", token = "WORD"),
        @Lex (pattern = "aadaa", token = "WORD"),
        @Lex (pattern = "aadab", token = "WORD"),
        @Lex (pattern = "aadac", token = "WORD"),
        @Lex (pattern = "aadad", token = "WORD"),
        @Lex (pattern = "aadba", token = "WORD"),
        @Lex (pattern = "aadbb", token = "WORD"),
        @Lex (pattern = "aadbc", token = "WORD"),
        @Lex (pattern = "aadbd", token = "WORD"),
        @Lex (pattern = "aadca", token = "WORD"),
        @Lex (pattern = "aadcb", token = "WORD"),
        @Lex (pattern = "aadcc", token = "WORD"),
        @Lex (pattern = "aadcd", token = "WORD"),
        @Lex (pattern = "aadda", token = "WORD"),
        @Lex (pattern = "aaddb", token = "WORD"),
        @Lex (pattern = "aaddc", token = "WORD"),
        @Lex (pattern = "aaddd", token = "WORD"),
        @Lex (pattern = "abaaa", token = "WORD"),
        @Lex (pattern = "abaab", token = "WORD"),
        @Lex (pattern = "abaac", token = "WORD"),
        @Lex (pattern = "abaad", token = "WORD"),
        @Lex (pattern = "ababa", token = "WORD"),
        @Lex (pattern = "ababb", token = "WORD"),
        @Lex (pattern = "ababc", token = "WORD"),
        @Lex (pattern = "ababd", token = "WORD"),
        @Lex (pattern = "abaca", token = "WORD"),
        @Lex (pattern = "abacb", token = "WORD"),
        @Lex (pattern = "abacc", token = "WORD"),
        @Lex (pattern = "abacd", token = "WORD"),
        @Lex (pattern = "abada", token = "WORD"),
        @Lex (pattern = "abadb", token = "WORD"),
        @Lex (pattern = "abadc", token = "WORD"),
        @Lex (pattern = "abadd", token = "WORD"),
        @Lex (pattern = "abbaa", token = "WORD"),
        @Lex (pattern = "abbab", token = "WORD"),
        @Lex (pattern = "abbac", token = "WORD"),
        @Lex (pattern = "abbad", token = "WORD"),
        @Lex (pattern = "abbba", token = "WORD"),
        @Lex (pattern = "abbbb", token = "WORD"),
        @Lex (pattern = "abbbc", token = "WORD"),
        @Lex (pattern = "abbbd", token = "WORD"),
        @Lex (pattern = "abbca", token = "WORD"),
        @Lex (pattern = "abbcb", token = "WORD"),
        @Lex (pattern = "abbcc", token = "WORD"),
        @Lex (pattern = "abbcd", token = "WORD"),
        @Lex (pattern = "abbda", token = "WORD"),
        @Lex (pattern = "abbdb", token = "WORD"),
        @Lex (pattern = "abbdc", token = "WORD"),
        @Lex (pattern = "abbdd", token = "WORD"),
        @Lex (pattern = "abcaa", token = "WORD"),
        @Lex (pattern = "abcab", token = "WORD"),
        @Lex (pattern = "abcac", token = "WORD"),
        @Lex (pattern = "abcad", token = "WORD"),
        @Lex (pattern = "abcba", token = "WORD"),
        @Lex (pattern = "abcbb", token = "WORD"),
        @Lex (pattern = "abcbc", token = "WORD"),
        @Lex (pattern = "abcbd", token = "WORD"),
        @Lex (pattern = "abcca", token = "WORD"),
        @Lex (pattern = "abccb", token = "WORD"),
        @Lex (pattern = "abccc", token = "WORD"),
        @Lex (pattern = "abccd", token = "WORD"),
        @Lex (pattern = "abcda", token = "WORD"),
        @Lex (pattern = "abcdb", token = "WORD"),
        @Lex (pattern = "abcdc", token = "WORD"),
        @Lex (pattern = "abcdd", token = "WORD"),
        @Lex (pattern = "abdaa", token = "WORD"),
        @Lex (pattern = "abdab", token = "WORD"),
        @Lex (pattern = "abdac", token = "WORD"),
        @Lex (pattern = "abdad", token = "WORD"),
        @Lex (pattern = "abdba", token = "WORD"),
        @Lex (pattern = "abdbb", token = "WORD"),
        @Lex (pattern = "abdbc", token = "WORD"),
        @Lex (pattern = "abdbd", token = "WORD"),
        @Lex (pattern = "abdca", token = "WORD"),
        @Lex (pattern = "abdcb", token = "WORD"),
        @Lex (pattern = "abdcc", token = "WORD"),
        @Lex (pattern = "abdcd", token = "WORD"),
        @Lex (pattern = "abdda", token = "WORD"),
        @Lex (pattern = "abddb", token = "WORD"),
        @Lex (pattern = "abddc", token = "WORD"),
        @Lex (pattern = "abddd", token = "WORD"),
        @Lex (pattern = "acaaa", token = "WORD"),
        @Lex (pattern = "acaab", token = "WORD")
    })
    protected String parseWord ()
    {
        return yyText ();
    }

    // the result of the method is the token
    @Lexs (patterns = {
        @Lex (pattern = "acaac"),
        @Lex (pattern = "acaad"),
        @Lex (pattern = "acaba"),
        @Lex (pattern = "acabb"),
        @Lex (pattern = "acabc"),
        @Lex (pattern = "acabd"),
        @Lex (pattern = "acaca"),
        @Lex (pattern = "acacb"),
        @Lex (pattern = "acacc"),
        @Lex (pattern = "acacd"),
        @Lex (pattern = "acada"),
        @Lex (pattern = "acadb"),
        @Lex (pattern = "acadc"),
        @Lex (pattern = "acadd"),
        @Lex (pattern = "acbaa"),
        @Lex (pattern = "acbab"),
        @Lex (pattern = "acbac"),
        @Lex (pattern = "acbad"),
        @Lex (pattern = "acbba"),
        @Lex (pattern = "acbbb"),
        @Lex (pattern = "acbbc"),
        @Lex (pattern = "acbbd"),
        @Lex (pattern = "acbca"),
        @Lex (pattern = "acbcb"),
        @Lex (pattern = "acbcc"),
        @Lex (pattern = "acbcd"),
        @Lex (pattern = "acbda"),
        @Lex (pattern = "acbdb"),
        @Lex (pattern = "acbdc"),
        @Lex (pattern = "acbdd"),
        @Lex (pattern = "accaa"),
        @Lex (pattern = "accab"),
        @Lex (pattern = "accac"),
        @Lex (pattern = "accad"),
        @Lex (pattern = "accba"),
        @Lex (pattern = "accbb"),
        @Lex (pattern = "accbc"),
        @Lex (pattern = "accbd"),
        @Lex (pattern = "accca"),
        @Lex (pattern = "acccb"),
        @Lex (pattern = "acccc"),
        @Lex (pattern = "acccd"),
        @Lex (pattern = "accda"),
        @Lex (pattern = "accdb"),
        @Lex (pattern = "accdc"),
        @Lex (pattern = "accdd"),
        @Lex (pattern = "acdaa"),
        @Lex (pattern = "acdab"),
        @Lex (pattern = "acdac"),
        @Lex (pattern = "acdad"),
        @Lex (pattern = "acdba"),
        @Lex (pattern = "acdbb"),
        @Lex (pattern = "acdbc"),
        @Lex (pattern = "acdbd"),
        @Lex (pattern = "acdca"),
        @Lex (pattern = "acdcb"),
        @Lex (pattern = "acdcc"),
        @Lex (pattern = "acdcd"),
        @Lex (pattern = "acdda"),
        @Lex (pattern = "acddb"),
        @Lex (pattern = "acddc"),
        @Lex (pattern = "acddd"),
        @Lex (pattern = "adaaa"),
        @Lex (pattern = "adaab"),
        @Lex (pattern = "adaac"),
        @Lex (pattern = "adaad"),
        @Lex (pattern = "adaba"),
        @Lex (pattern = "adabb"),
        @Lex (pattern = "adabc"),
        @Lex (pattern = "adabd"),
        @Lex (pattern = "adaca"),
        @Lex (pattern = "adacb"),
        @Lex (pattern = "adacc"),
        @Lex (pattern = "adacd"),
        @Lex (pattern = "adada"),
        @Lex (pattern = "adadb"),
        @Lex (pattern = "adadc"),
        @Lex (pattern = "adadd"),
        @Lex (pattern = "adbaa"),
        @Lex (pattern = "adbab"),
        @Lex (pattern = "adbac"),
        @Lex (pattern = "adbad"),
        @Lex (pattern = "adbba"),
        @Lex (pattern = "adbbb"),
        @Lex (pattern = "adbbc"),
        @Lex (pattern = "adbbd"),
        @Lex (pattern = "adbca"),
        @Lex (pattern = "adbcb"),
        @Lex (pattern = "adbcc"),
        @Lex (pattern = "adbcd"),
        @Lex (pattern = "adbda"),
        @Lex (pattern = "adbdb"),
        @Lex (pattern = "adbdc"),
        @Lex (pattern = "adbdd"),
        @Lex (pattern = "adcaa"),
        @Lex (pattern = "adcab"),
        @Lex (pattern = "adcac"),
        @Lex (pattern = "adcad"),
        @Lex (pattern = "adcba"),
        @Lex (pattern = "adcbb"),
        @Lex (pattern = "adcbc"),
        @Lex (pattern = "adcbd"),
        @Lex (pattern = "adcca"),
        @Lex (pattern = "adccb"),
        @Lex (pattern = "adccc"),
        @Lex (pattern = "adccd"),
        @Lex (pattern = "adcda"),
        @Lex (pattern = "adcdb"),
        @Lex (pattern = "adcdc"),
        @Lex (pattern = "adcdd"),
        @Lex (pattern = "addaa"),
        @Lex (pattern = "addab"),
        @Lex (pattern = "addac"),
        @Lex (pattern = "addad"),
        @Lex (pattern = "addba"),
        @Lex (pattern = "addbb"),
        @Lex (pattern = "addbc"),
        @Lex (pattern = "addbd"),
        @Lex (pattern = "addca"),
        @Lex (pattern = "addcb"),
        @Lex (pattern = "addcc"),
        @Lex (pattern = "addcd"),
        @Lex (pattern = "addda"),
        @Lex (pattern = "adddb"),
        @Lex (pattern = "adddc"),
        @Lex (pattern = "adddd"),
        @Lex (pattern = "baaaa"),
        @Lex (pattern = "baaab"),
        @Lex (pattern = "baaac"),
        @Lex (pattern = "baaad")
    })
    protected int parseLetter ()
    {
        return yyText ().charAt (4);
    }

    // no token
    @Lexs (patterns = {
        @Lex (pattern = "baaba"),
        @Lex (pattern = "baabb"),
        @Lex (pattern = "baabc"),
        @Lex (pattern = "baabd"),
        @Lex (pattern = "baaca"),
        @Lex (pattern = "baacb"),
        @Lex (pattern = "baacc"),
        @Lex (pattern = "baacd"),
        @Lex (pattern = "baada"),
        @Lex (pattern = "baadb"),
        @Lex (pattern = "baadc"),
        @Lex (pattern = "baadd"),
        @Lex (pattern = "babaa"),
        @Lex (pattern = "babab"),
        @Lex (pattern = "babac"),
        @Lex (pattern = "babad"),
        @Lex (pattern = "babba"),
        @Lex (pattern = "babbb"),
        @Lex (pattern = "babbc"),
        @Lex (pattern = "babbd"),
        @Lex (pattern = "babca"),
        @Lex (pattern = "babcb"),
        @Lex (pattern = "babcc"),
        @Lex (pattern = "babcd"),
        @Lex (pattern = "babda"),
        @Lex (pattern = "babdb"),
        @Lex (pattern = "babdc"),
        @Lex (pattern = "babdd"),
        @Lex (pattern = "bacaa"),
        @Lex (pattern = "bacab"),
        @Lex (pattern = "bacac"),
        @Lex (pattern = "bacad"),
        @Lex (pattern = "bacba"),
        @Lex (pattern = "bacbb"),
        @Lex (pattern = "bacbc"),
        @Lex (pattern = "bacbd"),
        @Lex (pattern = "bacca"),
        @Lex (pattern = "baccb"),
        @Lex (pattern = "baccc"),
        @Lex (pattern = "baccd"),
        @Lex (pattern = "bacda"),
        @Lex (pattern = "bacdb"),
        @Lex (pattern = "bacdc"),
        @Lex (pattern = "bacdd"),
        @Lex (pattern = "badaa"),
        @Lex (pattern = "badab"),
        @Lex (pattern = "badac"),
        @Lex (pattern = "badad"),
        @Lex (pattern = "badba"),
        @Lex (pattern = "badbb"),
        @Lex (pattern = "badbc"),
        @Lex (pattern = "badbd"),
        @Lex (pattern = "badca"),
        @Lex (pattern = "badcb"),
        @Lex (pattern = "badcc"),
        @Lex (pattern = "badcd"),
        @Lex (pattern = "badda"),
        @Lex (pattern = "baddb"),
        @Lex (pattern = "baddc"),
        @Lex (pattern = "baddd"),
        @Lex (pattern = "bbaaa"),
        @Lex (pattern = "bbaab"),
        @Lex (pattern = "bbaac"),
        @Lex (pattern = "bbaad"),
        @Lex (pattern = "bbaba"),
        @Lex (pattern = "bbabb"),
        @Lex (pattern = "bbabc"),
        @Lex (pattern = "bbabd"),
        @Lex (pattern = "bbaca"),
        @Lex (pattern = "bbacb"),
        @Lex (pattern = "bbacc"),
        @Lex (pattern = "bbacd"),
        @Lex (pattern = "bbada"),
        @Lex (pattern = "bbadb"),
        @Lex (pattern = "bbadc"),
        @Lex (pattern = "bbadd"),
        @Lex (pattern = "bbbaa"),
        @Lex (pattern = "bbbab"),
        @Lex (pattern = "bbbac"),
        @Lex (pattern = "bbbad"),
        @Lex (pattern = "bbbba"),
        @Lex (pattern = "bbbbb"),
        @Lex (pattern = "bbbbc"),
        @Lex (pattern = "bbbbd"),
        @Lex (pattern = "bbbca"),
        @Lex (pattern = "bbbcb"),
        @Lex (pattern = "bbbcc"),
        @Lex (pattern = "bbbcd"),
        @Lex (pattern = "bbbda"),
        @Lex (pattern = "bbbdb"),
        @Lex (pattern = "bbbdc"),
        @Lex (pattern = "bbbdd"),
        @Lex (pattern = "bbcaa"),
        @Lex (pattern = "bbcab"),
        @Lex (pattern = "bbcac"),
        @Lex (pattern = "bbcad"),
        @Lex (pattern = "bbcba"),
        @Lex (pattern = "bbcbb"),
        @Lex (pattern = "bbcbc"),
        @Lex (pattern = "bbcbd"),
        @Lex (pattern = "bbcca"),
        @Lex (pattern = "bbccb"),
        @Lex (pattern = "bbccc"),
        @Lex (pattern = "bbccd"),
        @Lex (pattern = "bbcda"),
        @Lex (pattern = "bbcdb"),
        @Lex (pattern = "bbcdc"),
        @Lex (pattern = "bbcdd"),
        @Lex (pattern = "bbdaa"),
        @Lex (pattern = "bbdab"),
        @Lex (pattern = "bbdac"),
        @Lex (pattern = "bbdad"),
        @Lex (pattern = "bbdba"),
        @Lex (pattern = "bbdbb"),
        @Lex (pattern = "bbdbc"),
        @Lex (pattern = "bbdbd"),
        @Lex (pattern = "bbdca"),
        @Lex (pattern = "bbdcb"),
        @Lex (pattern = "bbdcc"),
        @Lex (pattern = "bbdcd"),
        @Lex (pattern = "bbdda"),
        @Lex (pattern = "bbddb"),
        @Lex (pattern = "bbddc"),
        @Lex (pattern = "bbddd"),
        @Lex (pattern = "bcaaa"),
        @Lex (pattern = "bcaab"),
        @Lex (pattern = "bcaac"),
        @Lex (pattern = "bcaad"),
        @Lex (pattern = "bcaba"),
        @Lex (pattern = "bcabb")
    })
    protected void skipWord ()
    {
        ++m_skipped;
    }

    @Lex (pattern = "[e-z]+", token = "NAME")
    protected void parseName ()
    {
    }

    @Lex (pattern = "[ \\r\\n]+")
    protected void ignoreWhiteSpace ()
    {
    }

    @Lex (pattern = ".")
    protected void invalidCharacter () throws IOException
    {
        throw new IOException ("Illegal character: " + yyText ());
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    protected void parseEOF ()
    {
    }

    @Rule (lhs = "words", rhs = "words word")
    protected void parseWords ()
    {
    }

    @Rule (lhs = "words", rhs = "")
    protected void parseNoWords ()
    {
    }

    @Rules (rules = {
        @Rule (lhs = "word", rhs = "WORD", args = "1"),
        @Rule (lhs = "word", rhs = "NAME", args = "1")
    })
    protected void parseText (String text)
    {
        System.out.println (text + " " + m_skipped);
    }

    @Rules (rules = {
        @Rule (lhs = "word", rhs = "'a'"),
        @Rule (lhs = "word", rhs = "'b'"),
        @Rule (lhs = "word", rhs = "'c'"),
        @Rule (lhs = "word", rhs = "'d'")
    })
    protected void parseCharacter ()
    {
        System.out.println ("letter");
    }

    public static void main (String[] args) throws IOException
    {
        LargeLexer parser = new LargeLexer ();
        parser.setInput (new FileInputStream (args[0]));
        System.exit (parser.yyParse ());
    }
}
