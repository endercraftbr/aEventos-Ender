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

public final class MvpSourceTest {

    public static void main(String[] args) throws Exception {
        String evento = read("src/main/java/com/ars3ne/eventos/eventos/Mvp.java");
        String listener = read("src/main/java/com/ars3ne/eventos/listeners/eventos/MvpListener.java");
        String eventoType = read("src/main/java/com/ars3ne/eventos/api/EventoType.java");
        String manager = read("src/main/java/com/ars3ne/eventos/manager/EventosManager.java");

        assertContains(eventoType, "MVP", "EventoType should expose MVP");
        assertContains(eventoType, "case \"mvp\":", "EventoType should parse mvp");
        assertContains(manager, "new Mvp(config)", "EventosManager should instantiate Mvp");
        assertContains(manager, "case MVP", "EventosManager verify should require MVP positions");

        assertContains(evento, "class Mvp extends Evento", "Mvp should extend Evento");
        assertContains(evento, "spawnWave()", "Mvp should spawn waves");
        assertContains(evento, "completeWave()", "Mvp should advance waves");
        assertContains(evento, "resolveSurvivorWinners()", "Mvp should resolve survivor winners after max waves");
        assertContains(evento, "LinkedHashSet<Player> winners = new LinkedHashSet<>(getPlayers())", "Mvp should capture surviving winners before stop");
        assertContains(evento, "setWinners(winners)", "Mvp should save all surviving winners");
        assertContains(evento, "active_mobs", "Mvp should track spawned mobs");
        assertContains(evento, "entity.remove()", "Mvp should remove tracked mobs on stop");
        assertContains(evento, "applyConfiguredKit(p, \"Itens\")", "Mvp should apply configured kit");

        assertContains(listener, "EntityDeathEvent", "Mvp listener should handle mob deaths");
        assertContains(listener, "e.getDrops().clear()", "Mvp listener should clear mob drops");
        assertContains(listener, "EntityDamageByEntityEvent", "Mvp listener should block PvP and external interference");
        assertContains(listener, "evento.eliminate(player)", "Mvp listener should eliminate on lethal damage");
        assertContains(listener, "evento.isMvpMob", "Mvp listener should only handle tracked mobs");
    }

    private static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    private static void assertContains(String source, String expected, String label) {
        if(!source.contains(expected)) {
            throw new AssertionError(label);
        }
    }
}
