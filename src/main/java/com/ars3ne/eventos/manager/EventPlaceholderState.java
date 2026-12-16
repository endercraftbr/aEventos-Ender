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

import com.ars3ne.eventos.aEventos;
import com.ars3ne.eventos.api.Evento;
import com.ars3ne.eventos.api.EventoChat;
import com.ars3ne.eventos.utils.EventoConfigFile;
import org.bukkit.configuration.file.YamlConfiguration;

import java.text.Normalizer;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

public final class EventPlaceholderState {

    private static final AtomicInteger callsRemaining = new AtomicInteger(0);

    private EventPlaceholderState() {
    }

    public static void setCallsRemaining(int calls) {
        callsRemaining.set(Math.max(calls, 0));
    }

    public static void clearCalls() {
        callsRemaining.set(0);
    }

    public static boolean isEventHappening() {
        return aEventos.getEventoManager().getEvento() != null || aEventos.getEventoChatManager().getEvento() != null;
    }

    public static String getCurrentLabel() {
        YamlConfiguration config = getCurrentConfig();
        if(config == null) return "Nenhum";
        return config.getString("Evento.Title", "Nenhum");
    }

    public static String getCurrentCallsRemaining() {
        if(!isEventHappening()) return "0";
        return String.valueOf(callsRemaining.get());
    }

    public static String getCurrentPlayers() {
        return String.valueOf(getCurrentPlayersAmount());
    }

    public static String getHoloStatus() {
        Evento evento = aEventos.getEventoManager().getEvento();
        if(evento != null) return evento.isOpen() ? "ɪɴɪᴄɪᴀɴᴅᴏ" : "ᴇᴍ ᴀɴᴅᴀᴍᴇɴᴛᴏ";

        EventoChat eventoChat = aEventos.getEventoChatManager().getEvento();
        if(eventoChat != null) return eventoChat.isOpen() ? "ɪɴɪᴄɪᴀɴᴅᴏ" : "ᴇᴍ ᴀɴᴅᴀᴍᴇɴᴛᴏ";

        return "";
    }

    public static String getHoloName() {
        if(!isEventHappening()) return "<#d919ff><b>EVENTOS</b>";
        return resolveDisplayName(getCurrentConfig(), "Nenhum");
    }

    public static String getHoloPlayers() {
        if(!isEventHappening()) return "<white>Nenhum evento ocorrendo";
        return "<yellow>" + getCurrentPlayersAmount() + " jogadores";
    }

    private static int getCurrentPlayersAmount() {
        Evento evento = aEventos.getEventoManager().getEvento();
        if(evento != null) return evento.getPlayers().size();

        EventoChat eventoChat = aEventos.getEventoChatManager().getEvento();
        if(eventoChat != null && eventoChat.getPlayers() != null) return eventoChat.getPlayers().size();

        return 0;
    }

    public static String getUpcomingEvent(int position) {
        if(position <= 0) return "Nenhum";

        List<ScheduledEvent> events = getScheduledEvents();
        if(position > events.size()) return "Nenhum";

        ScheduledEvent event = events.get(position - 1);
        return formatUpcomingEventLabel(event.label, Duration.between(LocalDateTime.now(), event.nextOccurrence));
    }

    static String resolveDisplayName(YamlConfiguration config, String fallback) {
        String displayName = nonBlank(config == null ? null : config.getString("Evento.Display Name"));
        if(displayName != null) return displayName;

        String title = nonBlank(config == null ? null : config.getString("Evento.Title"));
        if(title != null) return title;

        return nonBlank(fallback) != null ? fallback : "Nenhum";
    }

    static String formatUpcomingEventLabel(String label, Duration duration) {
        return label + " <gray>\u25AA <white>em <yellow>" + formatDuration(duration);
    }

    private static String nonBlank(String value) {
        if(value == null || value.trim().isEmpty()) return null;
        return value;
    }

    private static YamlConfiguration getCurrentConfig() {
        Evento evento = aEventos.getEventoManager().getEvento();
        if(evento != null) return evento.getConfig();

        EventoChat eventoChat = aEventos.getEventoChatManager().getEvento();
        if(eventoChat != null) return eventoChat.getConfig();

        return null;
    }

    private static List<ScheduledEvent> getScheduledEvents() {
        List<ScheduledEvent> events = new ArrayList<>();

        for(String entry : aEventos.getInstance().getConfig().getStringList("AutoStart.Times")) {
            ScheduledEvent event = parseScheduledEvent(entry);
            if(event != null) events.add(event);
        }

        events.sort(Comparator.comparing(scheduledEvent -> scheduledEvent.nextOccurrence));
        return events;
    }

    private static ScheduledEvent parseScheduledEvent(String entry) {
        if(entry == null || entry.trim().isEmpty()) return null;

        String[] parts = entry.trim().split("-");
        if(parts.length != 2 && parts.length != 3) return null;

        DayOfWeek day = null;
        String eventName;
        String timeText;

        if(parts.length == 3) {
            day = parseDay(parts[0]);
            if(day == null) return null;
            eventName = parts[1];
            timeText = parts[2];
        }else {
            eventName = parts[0];
            timeText = parts[1];
        }

        if(!EventoConfigFile.exists(eventName)) return null;

        LocalTime time = parseTime(timeText);
        if(time == null) return null;

        YamlConfiguration config = EventoConfigFile.get(eventName);
        return new ScheduledEvent(resolveDisplayName(config, eventName), nextOccurrence(day, time));
    }

    private static DayOfWeek parseDay(String day) {
        String normalized = Normalizer.normalize(day, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);

        switch(normalized) {
            case "1":
                return DayOfWeek.SUNDAY;
            case "2":
                return DayOfWeek.MONDAY;
            case "3":
                return DayOfWeek.TUESDAY;
            case "4":
                return DayOfWeek.WEDNESDAY;
            case "5":
                return DayOfWeek.THURSDAY;
            case "6":
                return DayOfWeek.FRIDAY;
            case "7":
                return DayOfWeek.SATURDAY;
            case "monday": case "segunda":
                return DayOfWeek.MONDAY;
            case "tuesday": case "terca":
                return DayOfWeek.TUESDAY;
            case "wednesday": case "quarta":
                return DayOfWeek.WEDNESDAY;
            case "thursday": case "quinta":
                return DayOfWeek.THURSDAY;
            case "friday": case "sexta":
                return DayOfWeek.FRIDAY;
            case "saturday": case "sabado":
                return DayOfWeek.SATURDAY;
            case "sunday": case "domingo":
                return DayOfWeek.SUNDAY;
            default:
                return null;
        }
    }

    private static LocalTime parseTime(String time) {
        String[] parts = time.split(":");
        if(parts.length != 2) return null;

        try {
            return LocalTime.of(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static LocalDateTime nextOccurrence(DayOfWeek day, LocalTime time) {
        LocalDateTime now = LocalDateTime.now();

        if(day == null) {
            LocalDateTime next = LocalDateTime.of(LocalDate.now(), time);
            return next.isAfter(now) ? next : next.plusDays(1);
        }

        int daysUntil = day.getValue() - now.getDayOfWeek().getValue();
        if(daysUntil < 0) daysUntil += 7;

        LocalDateTime next = LocalDateTime.of(LocalDate.now().plusDays(daysUntil), time);
        return next.isAfter(now) ? next : next.plusWeeks(1);
    }

    private static String formatDuration(Duration duration) {
        long totalMinutes = Math.max(0, duration.toMinutes());

        if(totalMinutes == 0) return "menos de 1 minuto";

        long days = totalMinutes / 1440;
        long hours = (totalMinutes % 1440) / 60;
        long minutes = totalMinutes % 60;
        List<String> parts = new ArrayList<>();

        if(days > 0) parts.add(days + " dia" + (days > 1 ? "s" : ""));
        if(hours > 0) parts.add(hours + " hora" + (hours > 1 ? "s" : ""));
        if(minutes > 0 || parts.isEmpty()) parts.add(minutes + " minuto" + (minutes > 1 ? "s" : ""));

        return String.join(" e ", parts);
    }

    private static final class ScheduledEvent {

        private final String label;
        private final LocalDateTime nextOccurrence;

        private ScheduledEvent(String label, LocalDateTime nextOccurrence) {
            this.label = label;
            this.nextOccurrence = nextOccurrence;
        }
    }
}
