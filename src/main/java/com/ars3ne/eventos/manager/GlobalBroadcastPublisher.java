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

import br.com.endercraft.enderplugin.api.broadcast.GlobalBroadcast;
import com.ars3ne.eventos.aEventos;
import com.ars3ne.eventos.utils.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class GlobalBroadcastPublisher {

    private static final String EVENT_CALL_ACTIONBAR = "GlobalBroadcast.EventCall.Actionbar";
    private static final String EVENT_CALL_SOUND_ENABLED = "GlobalBroadcast.EventCall.Sound.Enabled";
    private static final String EVENT_CALL_SOUND_NAME = "GlobalBroadcast.EventCall.Sound.Name";
    private static final String EVENT_CALL_SOUND_VOLUME = "GlobalBroadcast.EventCall.Sound.Volume";
    private static final String EVENT_CALL_SOUND_PITCH = "GlobalBroadcast.EventCall.Sound.Pitch";

    private GlobalBroadcastPublisher() {
    }

    public static List<String> broadcast(YamlConfiguration config, String path, Map<String, String> placeholders) {
        return broadcast(config.getStringList(path), placeholders);
    }

    public static List<String> broadcast(List<String> messages, Map<String, String> placeholders) {
        List<String> formatted = format(messages, placeholders);
        broadcastFormatted(formatted);
        return formatted;
    }

    public static List<String> broadcastEventCall(YamlConfiguration config, String path, Map<String, String> placeholders) {
        List<String> formatted = format(config.getStringList(path), placeholders);
        broadcastLocal(formatted);
        publishEventCall(formatted, placeholders);
        return formatted;
    }

    public static void publishEventCallAlert(YamlConfiguration config, Map<String, String> placeholders) {
        publishEventCall(Collections.emptyList(), placeholders);
    }

    public static void broadcastFormatted(String message) {
        broadcastFormatted(Collections.singletonList(message));
    }

    public static void broadcastFormatted(List<String> messages) {
        broadcastLocal(messages);
        publishFormatted(messages);
    }

    private static void broadcastLocal(List<String> messages) {
        if(messages == null || messages.isEmpty()) return;

        for(String message : messages) {
            Bukkit.broadcast(TextColor.parse(message.replace('&', '\u00A7')));
        }
    }

    public static void publishFormatted(String message) {
        publishFormatted(Collections.singletonList(message));
    }

    public static void publishFormatted(List<String> messages) {
        publish(messages);
    }

    public static List<String> format(List<String> messages, Map<String, String> placeholders) {
        List<String> formatted = new ArrayList<>();

        for(String message : messages) {
            formatted.add(format(message, placeholders));
        }

        return formatted;
    }

    public static String format(String message, Map<String, String> placeholders) {
        if(message == null) return "";

        String formatted = message;

        for(Map.Entry<String, String> entry : placeholders.entrySet()) {
            formatted = formatted.replace(entry.getKey(), entry.getValue() == null ? "" : entry.getValue());
        }

        return formatted;
    }

    public static Map<String, String> placeholders(String... values) {
        Map<String, String> placeholders = new LinkedHashMap<>();

        for(int i = 0; i + 1 < values.length; i += 2) {
            placeholders.put(values[i], values[i + 1]);
        }

        return placeholders;
    }

    private static void publish(List<String> messages) {
        if(messages == null || messages.isEmpty()) return;

        GlobalBroadcast.Builder builder = createBuilder();
        String[] messageArray = messages.toArray(new String[0]);
        builder.messages(messageArray);

        publish(builder);
    }

    private static void publishEventCall(List<String> messages, Map<String, String> placeholders) {
        FileConfiguration config = aEventos.getInstance().getConfig();
        boolean hasMessages = messages != null && !messages.isEmpty();
        String actionbar = format(config.getString(EVENT_CALL_ACTIONBAR, ""), placeholders);
        boolean hasActionbar = actionbar != null && !actionbar.trim().isEmpty();
        boolean soundEnabled = config.getBoolean(EVENT_CALL_SOUND_ENABLED, false);
        String soundName = config.getString(EVENT_CALL_SOUND_NAME, "");
        boolean hasSound = soundEnabled && soundName != null && !soundName.trim().isEmpty();

        if(!hasMessages && !hasActionbar && !hasSound) return;

        GlobalBroadcast.Builder builder = createBuilder();

        if(hasMessages) {
            builder.messages(messages);
        }

        if(hasActionbar) {
            builder.actionbar(actionbar);
        }

        if(hasSound) {
            float soundVolume = (float) config.getDouble(EVENT_CALL_SOUND_VOLUME, 1.0D);
            float soundPitch = (float) config.getDouble(EVENT_CALL_SOUND_PITCH, 1.0D);
            builder.sound(soundName, soundVolume, soundPitch);
        }

        publish(builder);
    }

    private static GlobalBroadcast.Builder createBuilder() {
        GlobalBroadcast.Builder builder = GlobalBroadcast.builder();
        List<String> servers = aEventos.getInstance().getConfig().getStringList("GlobalBroadcast.Servers");

        if(!servers.isEmpty()) {
            builder.servers(servers);
        }

        return builder;
    }

    private static void publish(GlobalBroadcast.Builder builder) {
        CompletableFuture<Boolean> future = builder.send();

        future.whenComplete((success, error) -> {
            if(error != null) {
                aEventos.getInstance().getLogger().warning("[GlobalBroadcast] Falha ao publicar broadcast global: " + error.getMessage());
                return;
            }

            if(!Boolean.TRUE.equals(success)) {
                aEventos.getInstance().getLogger().warning("[GlobalBroadcast] Broadcast global retornou false.");
            }
        });
    }
}
