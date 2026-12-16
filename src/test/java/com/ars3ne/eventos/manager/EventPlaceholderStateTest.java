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

import java.time.Duration;

public final class EventPlaceholderStateTest {

    public static void main(String[] args) {
        YamlConfiguration config = new YamlConfiguration();

        config.set("Evento.Title", "Fight");
        config.set("Evento.Display Name", "<dark_red><b>FIGHT");
        assertEquals("<dark_red><b>FIGHT",
                EventPlaceholderState.resolveDisplayName(config, "fight"),
                "configured display name");

        config.set("Evento.Display Name", " ");
        assertEquals("Fight",
                EventPlaceholderState.resolveDisplayName(config, "fight"),
                "blank display name fallback");

        config.set("Evento.Title", " ");
        assertEquals("fight",
                EventPlaceholderState.resolveDisplayName(config, "fight"),
                "title fallback");

        assertEquals("<dark_red><b>FIGHT <gray>\u25AA <white>em <yellow>30 minutos",
                EventPlaceholderState.formatUpcomingEventLabel("<dark_red><b>FIGHT", Duration.ofMinutes(30)),
                "upcoming event display name");
    }

    private static void assertEquals(String expected, String actual, String label) {
        if(!expected.equals(actual)) {
            throw new AssertionError(label + " expected <" + expected + "> but was <" + actual + ">");
        }
    }
}
