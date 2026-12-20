package com.ars3ne.eventos.eventos;

import java.util.Arrays;

public final class PilaresRegrasTest {

    public static void main(String[] args) {
        everyPlayerGetsADistinctPillarInsideTheArea();
        borderOnlyClosesInsideTheWindow();
        blacklistWildcardsAndClock();
        int blocks = 1000;
        for(int left = 90; left >= 0; left--) blocks -= PilaresRegras.collapseBatch(blocks, left);
        check(blocks == 0);
        System.out.println("PilaresRegrasTest OK");
    }

    private static void check(boolean ok) {
        if(!ok) throw new AssertionError();
    }

    private static void everyPlayerGetsADistinctPillarInsideTheArea() {
        for(int players = 1; players <= 60; players++) {
            PilaresRegras.Layout layout = PilaresRegras.layout(players, 6, 6, 40);
            check(layout != null);
            check(layout.pillars.size() == players);
            check(layout.radius <= 40);
            check(layout.pillars.stream().map(p -> p[0] + "," + p[1]).distinct().count() == players);
        }
        check(PilaresRegras.layout(100, 6, 6, 10) == null);
    }

    private static void borderOnlyClosesInsideTheWindow() {
        check(PilaresRegras.borderRadius(10, 180, 420, 30, 4) == 30);
        check(PilaresRegras.borderRadius(300, 180, 420, 30, 4) == 17);
        check(PilaresRegras.borderRadius(500, 180, 420, 30, 4) == 4);
    }

    private static void blacklistWildcardsAndClock() {
        check(PilaresRegras.blocked("PIG_SPAWN_EGG", Arrays.asList("*_SPAWN_EGG")));
        check(PilaresRegras.blocked("CHAIN_COMMAND_BLOCK", Arrays.asList("*COMMAND_BLOCK*")));
        check(!PilaresRegras.blocked("STONE", Arrays.asList("BEDROCK", "STRUCTURE_*")));
        check("2:05".equals(PilaresRegras.clock(125)));
    }
}
