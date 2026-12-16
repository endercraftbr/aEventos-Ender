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

package com.ars3ne.eventos.api;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

public final class EventoLocationAnglesSourceTest {

    public static void main(String[] args) throws Exception {
        String eventoSource = new String(Files.readAllBytes(Paths.get("src/main/java/com/ars3ne/eventos/api/Evento.java")), StandardCharsets.UTF_8);
        String commandSource = new String(Files.readAllBytes(Paths.get("src/main/java/com/ars3ne/eventos/commands/EventoCommand.java")), StandardCharsets.UTF_8);

        assertFalse(eventoSource.contains("getLong(\"Locations.Exit.yaw\")"), "exit yaw must not use lowercase getLong");
        assertFalse(eventoSource.contains("getLong(\"Locations.Exit.pitch\")"), "exit pitch must not use lowercase getLong");

        int helper = eventoSource.indexOf("private float getLocationAngle(String path, String key)");
        assertTrue(helper >= 0, "location angle helper should exist");
        String helperSource = eventoSource.substring(helper, eventoSource.indexOf("\n    protected void teleport", helper));
        assertTrue(helperSource.contains("config.isSet(preferredPath)"), "helper should prefer configured uppercase angle path");
        assertTrue(helperSource.contains("key.toLowerCase(Locale.ROOT)"), "helper should fall back to legacy lowercase angle path");
        assertTrue(helperSource.contains("(float) config.getDouble(preferredPath)"), "helper should preserve decimal angles");
        assertTrue(helperSource.contains("(float) config.getDouble(path + \".\" + key.toLowerCase(Locale.ROOT))"), "helper should preserve decimal fallback angles");

        assertTrue(eventoSource.contains("getLocationAngle(\"Locations.Lobby\", \"Yaw\")"), "lobby yaw should use helper");
        assertTrue(eventoSource.contains("getLocationAngle(\"Locations.Entrance\", \"Yaw\")"), "entrance yaw should use helper");
        assertTrue(eventoSource.contains("getLocationAngle(\"Locations.Exit\", \"Yaw\")"), "exit yaw should use helper");
        assertTrue(eventoSource.contains("getLocationAngle(\"Locations.Spectator\", \"Yaw\")"), "spectator yaw should use helper");
        assertTrue(eventoSource.contains("getLocationAngle(\"Locations.Exit\", \"Pitch\")"), "exit pitch should use helper");

        int setupLocation = commandSource.indexOf("private void handleSetupLocation");
        int setupPositionTool = commandSource.indexOf("private void handleSetupPositionTool", setupLocation);
        assertTrue(setupLocation >= 0 && setupPositionTool > setupLocation, "setup location method should be found");
        String setupLocationSource = commandSource.substring(setupLocation, setupPositionTool);
        assertTrue(setupLocationSource.contains("settings.set(path + \".Yaw\", p.getLocation().getYaw());"), "setup should save uppercase yaw");
        assertTrue(setupLocationSource.contains("settings.set(path + \".yaw\", p.getLocation().getYaw());"), "setup should save lowercase yaw alias");
        assertTrue(setupLocationSource.contains("settings.set(path + \".Pitch\", p.getLocation().getPitch());"), "setup should save uppercase pitch");
        assertTrue(setupLocationSource.contains("settings.set(path + \".pitch\", p.getLocation().getPitch());"), "setup should save lowercase pitch alias");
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
