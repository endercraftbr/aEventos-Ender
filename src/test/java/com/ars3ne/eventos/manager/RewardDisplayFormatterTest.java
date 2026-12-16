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

package com.ars3ne.eventos.manager;

import org.bukkit.configuration.file.YamlConfiguration;

public final class RewardDisplayFormatterTest {

    public static void main(String[] args) {
        YamlConfiguration config = new YamlConfiguration();

        config.set("Rewards.Reward Display", "<#3cff19>Caixa lendaria no Correio</#3cff19>");
        assertEquals("<#3cff19>Caixa lendaria no Correio</#3cff19>",
                RewardDisplayFormatter.format(config, "10K", "$10K"),
                "static display");

        config.set("Rewards.Reward Display", "<#3cff19>$@money + <white>[Parkour]</white>");
        assertEquals("<#3cff19>$10K + <white>[Parkour]</white>",
                RewardDisplayFormatter.format(config, "10K", "$10K"),
                "money placeholder");

        config.set("Rewards.Reward Display", " ");
        assertEquals("$10K", RewardDisplayFormatter.format(config, "10K", "$10K"), "blank fallback");

        config.set("Rewards.Reward Display", null);
        assertEquals("$10K", RewardDisplayFormatter.format(config, "10K", "$10K"), "missing fallback");
    }

    private static void assertEquals(String expected, String actual, String label) {
        if(!expected.equals(actual)) {
            throw new AssertionError(label + " expected <" + expected + "> but was <" + actual + ">");
        }
    }
}
