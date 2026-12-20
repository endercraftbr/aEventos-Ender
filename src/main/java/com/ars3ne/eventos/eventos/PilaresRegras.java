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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Contas puras dos Pilares da Fortuna (sem Bukkit): anel de pilares, borda que fecha e filtro de itens. */
public final class PilaresRegras {

    private PilaresRegras() {
    }

    /** radius: raio do anel; pillars: {x, z} de cada pilar em relação ao centro. */
    public static final class Layout {
        public final int radius;
        public final List<int[]> pillars;

        private Layout(int radius, List<int[]> pillars) {
            this.radius = radius;
            this.pillars = pillars;
        }
    }

    /**
     * Anel com vizinhos a pelo menos spacing blocos. Se não couber em maxRadius, aproxima os pilares até 3 blocos;
     * null se nem assim couber.
     */
    public static Layout layout(int players, int spacing, int minRadius, int maxRadius) {
        for(int gap = Math.max(3, spacing); gap >= 3; gap--) {
            int radius = Math.min(Math.max(0, minRadius), Math.max(0, maxRadius));
            for(; radius <= maxRadius; radius++) {
                List<int[]> ring = ring(players, radius);
                if(minDistanceSquared(ring) >= gap * gap) return new Layout(radius, ring);
            }
        }
        return null;
    }

    private static List<int[]> ring(int count, int radius) {
        List<int[]> spots = new ArrayList<>(count);
        for(int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * i / count;
            spots.add(new int[]{(int) Math.round(radius * Math.cos(angle)), (int) Math.round(radius * Math.sin(angle))});
        }
        return spots;
    }

    private static double minDistanceSquared(List<int[]> spots) {
        double min = Double.MAX_VALUE;
        for(int i = 0; i < spots.size(); i++) {
            for(int j = i + 1; j < spots.size(); j++) {
                double dx = spots.get(i)[0] - spots.get(j)[0];
                double dz = spots.get(i)[1] - spots.get(j)[1];
                min = Math.min(min, dx * dx + dz * dz);
            }
        }
        return min;
    }

    /** Meia largura da borda no segundo elapsed: parada até shrinkStart, fecha até end em shrinkEnd. */
    public static double borderRadius(int elapsed, int shrinkStart, int shrinkEnd, double start, double end) {
        if(elapsed <= shrinkStart) return start;
        if(elapsed >= shrinkEnd) return end;
        return start + (end - start) * (elapsed - shrinkStart) / (double) (shrinkEnd - shrinkStart);
    }

    /** Nome de material contra a lista proibida; "*" no começo ou no fim vale qualquer trecho. */
    public static boolean blocked(String name, List<String> blacklist) {
        for(String raw : blacklist) {
            String pattern = raw.trim().toUpperCase(Locale.ROOT);
            boolean any_start = pattern.startsWith("*");
            boolean any_end = pattern.endsWith("*");
            String core = pattern.replace("*", "");
            if(any_start && any_end ? name.contains(core)
                    : any_start ? name.endsWith(core)
                    : any_end ? name.startsWith(core)
                    : name.equals(core)) return true;
        }
        return false;
    }

    /** Quantos blocos sumir agora para acabar exatamente quando secondsLeft zerar. */
    public static int collapseBatch(int blocks, int secondsLeft) {
        int left = Math.max(1, secondsLeft);
        return (blocks + left - 1) / left;
    }

    /** 125 -> "2:05". */
    public static String clock(int seconds) {
        int safe = Math.max(0, seconds);
        return safe / 60 + ":" + (safe % 60 < 10 ? "0" : "") + safe % 60;
    }
}
