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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

public final class GlobalBroadcastEventCallSourceTest {

    public static void main(String[] args) throws Exception {
        String publisher = read("src/main/java/com/ars3ne/eventos/manager/GlobalBroadcastPublisher.java");
        String evento = read("src/main/java/com/ars3ne/eventos/api/Evento.java");
        String eventoChat = read("src/main/java/com/ars3ne/eventos/api/EventoChat.java");
        String defaultConfig = read("src/main/resources/config.yml");
        String liveConfig = read("my-server-config/config.yml");

        assertContains(publisher, "broadcastEventCall(", "publisher should expose event-call broadcast");
        assertContains(publisher, "publishEventCallAlert(", "publisher should expose event-call alert-only publish");
        assertContains(publisher, "GlobalBroadcast.builder()", "publisher should use the new builder API");
        assertContains(publisher, "GlobalBroadcast.EventCall.Actionbar", "publisher should read event-call actionbar config");
        assertContains(publisher, ".actionbar(actionbar)", "publisher should send event-call actionbar");
        assertContains(publisher, "GlobalBroadcast.EventCall.Sound.Name", "publisher should read event-call sound name");
        assertContains(publisher, ".sound(soundName, soundVolume, soundPitch)", "publisher should send event-call sound");

        assertContains(evento, "GlobalBroadcastPublisher.broadcastEventCall(config, \"Messages.Broadcast\"",
                "physical events should publish event-call alert with broadcast messages");
        assertContains(eventoChat, "GlobalBroadcastPublisher.publishEventCallAlert(config, GlobalBroadcastPublisher.placeholders(",
                "chat events should publish one event-call alert per call");

        assertContains(defaultConfig, "EventCall:", "default config should define event-call alert settings");
        assertContains(liveConfig, "EventCall:", "live config should define event-call alert settings");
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
