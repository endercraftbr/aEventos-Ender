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

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class EventScheduleFormatterTest {

    public static void main(String[] args) {
        Set<String> existingEvents = new HashSet<>(Arrays.asList("parkour", "fight"));

        Map<String, List<String>> schedules = EventScheduleFormatter.formatSchedules(
                Arrays.asList(
                        "parkour-04:00",
                        "parkour-09:00",
                        "segunda-fight-19:00",
                        "tuesday-fight-20:00",
                        "unknown-12:00",
                        "broken",
                        "parkour-invalid"
                ),
                existingEvents::contains
        );

        assertEquals(Arrays.asList("Todos os dias: 04:00, 09:00"), schedules.get("parkour"), "daily schedule");
        assertEquals(Arrays.asList("Segunda: 19:00", "Terca: 20:00"), schedules.get("fight"), "day schedule");
        assertEquals(false, schedules.containsKey("unknown"), "unknown event skipped");
    }

    private static void assertEquals(Object expected, Object actual, String label) {
        if(expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(label + " expected <" + expected + "> but was <" + actual + ">");
        }
    }
}
