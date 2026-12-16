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

package com.ars3ne.eventos.listeners.eventos;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

public final class NexusListenerSourceTest {

    public static void main(String[] args) throws Exception {
        String source = new String(Files.readAllBytes(Paths.get("src/main/java/com/ars3ne/eventos/listeners/eventos/NexusListener.java")), StandardCharsets.UTF_8);
        int lethalDamageBlock = source.indexOf("if(((damaged.getHealth() - e.getFinalDamage()) <= 0))");
        int eliminateCall = source.indexOf("evento.eliminate(damaged);", lethalDamageBlock);
        String lethalKillHandling = source.substring(lethalDamageBlock, eliminateCall);

        assertFalse(lethalKillHandling.contains("healTeamNexus"), "nexus should not regenerate when a team makes a kill");
        assertTrue(source.contains("PlayerMoveEvent"), "nexus listener should watch player movement");
        assertTrue(source.contains("NEXUS_KNOCKBACK_RADIUS_SQUARED"), "nexus listener should define a knockback radius");
        assertTrue(source.contains("pushPlayerAwayFromNexus(player, evento.getBlueNexus().getLocation(), e.getTo())"), "blue nexus should push players away");
        assertTrue(source.contains("pushPlayerAwayFromNexus(player, evento.getRedNexus().getLocation(), e.getTo())"), "red nexus should push players away");
        assertTrue(source.contains("player.setVelocity(knockback)"), "nexus entry should apply velocity knockback");
    }

    private static void assertFalse(boolean condition, String label) {
        if(condition) {
            throw new AssertionError(label);
        }
    }

    private static void assertTrue(boolean condition, String label) {
        if(!condition) {
            throw new AssertionError(label);
        }
    }
}
