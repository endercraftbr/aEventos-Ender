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

import java.text.Normalizer;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

public final class EventScheduleFormatter {

    private EventScheduleFormatter() {
    }

    public static Map<String, List<String>> formatSchedules(List<String> entries, Predicate<String> eventExists) {
        Map<String, ScheduleData> schedules = new LinkedHashMap<>();

        for(String entry : entries) {
            ParsedSchedule parsed = parse(entry);
            if(parsed == null || !eventExists.test(parsed.eventName)) continue;

            ScheduleData scheduleData = schedules.computeIfAbsent(parsed.eventName, ignored -> new ScheduleData());
            if(parsed.dayLabel == null) {
                scheduleData.dailyTimes.add(parsed.time);
            }else {
                scheduleData.dayTimes.computeIfAbsent(parsed.dayLabel, ignored -> new ArrayList<>()).add(parsed.time);
            }
        }

        Map<String, List<String>> formatted = new LinkedHashMap<>();
        for(Map.Entry<String, ScheduleData> entry : schedules.entrySet()) {
            List<String> lines = entry.getValue().format();
            if(!lines.isEmpty()) formatted.put(entry.getKey(), lines);
        }

        return formatted;
    }

    private static ParsedSchedule parse(String entry) {
        if(entry == null || entry.trim().isEmpty()) return null;

        String[] parts = entry.trim().split("-");
        if(parts.length != 2 && parts.length != 3) return null;

        String eventName;
        String dayLabel = null;
        String timeText;

        if(parts.length == 3) {
            dayLabel = getDayLabel(parts[0]);
            if(dayLabel == null) return null;
            eventName = normalizeEventName(parts[1]);
            timeText = parts[2];
        }else {
            eventName = normalizeEventName(parts[0]);
            timeText = parts[1];
        }

        String time = normalizeTime(timeText);
        if(eventName.isEmpty() || time == null) return null;

        return new ParsedSchedule(eventName, dayLabel, time);
    }

    private static String normalizeEventName(String eventName) {
        return eventName == null ? "" : eventName.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeTime(String timeText) {
        if(timeText == null) return null;

        String[] parts = timeText.trim().split(":");
        if(parts.length != 2) return null;

        try {
            LocalTime time = LocalTime.of(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
            return String.format(Locale.ROOT, "%02d:%02d", time.getHour(), time.getMinute());
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static String getDayLabel(String day) {
        if(day == null) return null;

        String normalized = Normalizer.normalize(day.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);

        switch(normalized) {
            case "1": case "sunday": case "domingo":
                return "Domingo";
            case "2": case "monday": case "segunda":
                return "Segunda";
            case "3": case "tuesday": case "terca":
                return "Terca";
            case "4": case "wednesday": case "quarta":
                return "Quarta";
            case "5": case "thursday": case "quinta":
                return "Quinta";
            case "6": case "friday": case "sexta":
                return "Sexta";
            case "7": case "saturday": case "sabado":
                return "Sabado";
            default:
                return null;
        }
    }

    private static final class ScheduleData {

        private final List<String> dailyTimes = new ArrayList<>();
        private final Map<String, List<String>> dayTimes = new LinkedHashMap<>();

        private List<String> format() {
            List<String> lines = new ArrayList<>();

            if(!dailyTimes.isEmpty()) {
                lines.add("Todos os dias: " + String.join(", ", dailyTimes));
            }

            for(Map.Entry<String, List<String>> entry : dayTimes.entrySet()) {
                lines.add(entry.getKey() + ": " + String.join(", ", entry.getValue()));
            }

            return lines;
        }
    }

    private static final class ParsedSchedule {

        private final String eventName;
        private final String dayLabel;
        private final String time;

        private ParsedSchedule(String eventName, String dayLabel, String time) {
            this.eventName = eventName;
            this.dayLabel = dayLabel;
            this.time = time;
        }
    }
}
