/*
 *
 * This file is part of aEventos, licensed under the MIT License.
 *
 * Copyright (c) Ars3ne
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 *
 */

package com.ars3ne.eventos.eventos;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

public final class NexusArmorSourceTest {

    public static void main(String[] args) throws Exception {
        String source = new String(Files.readAllBytes(Paths.get("src/main/java/com/ars3ne/eventos/eventos/Nexus.java")), StandardCharsets.UTF_8);
        int helper = source.indexOf("private void addNexusArmorEnchantments");

        assertTrue(helper >= 0, "nexus armor enchantment helper should exist");

        String helperSource = source.substring(helper, source.indexOf("\n    public", helper));
        assertTrue(helperSource.contains("Enchantment.PROTECTION, 2"), "nexus armor should have protection 2");
        assertTrue(helperSource.contains("Enchantment.UNBREAKING, 2"), "nexus armor should have unbreaking 2");
        assertEquals(6, countOccurrences(source, "addNexusArmorEnchantments("), "nexus armor helper call count");
    }

    private static int countOccurrences(String source, String needle) {
        int count = 0;
        int index = 0;
        while((index = source.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
    }

    private static void assertTrue(boolean condition, String label) {
        if(!condition) {
            throw new AssertionError(label);
        }
    }

    private static void assertEquals(int expected, int actual, String label) {
        if(expected != actual) {
            throw new AssertionError(label + ": expected " + expected + " but got " + actual);
        }
    }
}
