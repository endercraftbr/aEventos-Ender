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

package com.ars3ne.eventos.utils;

import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextColor {

    private static final MiniMessage mm = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer legacy = LegacyComponentSerializer.legacySection();

    public static boolean usingPapi = false;

    private static final Map<Character, String> COLOR_MAP = new HashMap<>();
    private static final Map<Character, String> FORMAT_MAP = new HashMap<>();

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([0-9a-fA-F]{6})", Pattern.CASE_INSENSITIVE);
    private static final Pattern UNUSUAL_HEX_PATTERN = Pattern.compile("&x(&[a-fA-F0-9]){6}", Pattern.CASE_INSENSITIVE);
    private static final Pattern COLOR_CODE_PATTERN = Pattern.compile("&([0-9a-fk-or])", Pattern.CASE_INSENSITIVE);
    private static final Pattern NEWLINE_PATTERN = Pattern.compile("\\n");
    private static final Pattern MINI_MESSAGE_TAG_PATTERN = Pattern.compile("<(/?)([^<>\\s:]+)(?::[^<>]*)?>");
    private static final Pattern HEX_TAG_NAME_PATTERN = Pattern.compile("#[0-9a-fA-F]{6}");
    private static final Set<String> SAFE_PLAYER_TAGS = new HashSet<>(Arrays.asList(
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple",
            "gold", "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple",
            "yellow", "white", "bold", "b", "italic", "i", "underlined", "u",
            "strikethrough", "st", "obfuscated", "obf", "reset", "gradient", "rainbow",
            "transition", "newline", "br"
    ));

    static {
        COLOR_MAP.put('0', "black");
        COLOR_MAP.put('1', "dark_blue");
        COLOR_MAP.put('2', "dark_green");
        COLOR_MAP.put('3', "dark_aqua");
        COLOR_MAP.put('4', "dark_red");
        COLOR_MAP.put('5', "dark_purple");
        COLOR_MAP.put('6', "gold");
        COLOR_MAP.put('7', "gray");
        COLOR_MAP.put('8', "dark_gray");
        COLOR_MAP.put('9', "blue");
        COLOR_MAP.put('a', "green");
        COLOR_MAP.put('b', "aqua");
        COLOR_MAP.put('c', "red");
        COLOR_MAP.put('d', "light_purple");
        COLOR_MAP.put('e', "yellow");
        COLOR_MAP.put('f', "white");

        FORMAT_MAP.put('k', "obfuscated");
        FORMAT_MAP.put('l', "bold");
        FORMAT_MAP.put('m', "strikethrough");
        FORMAT_MAP.put('n', "underlined");
        FORMAT_MAP.put('o', "italic");
        FORMAT_MAP.put('r', "reset");
    }

    public static Component parse(String message) {
        return mm.deserialize(convertToMiniMessage(message)).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static String legacy(String message) {
        return legacy.serialize(parse(message));
    }

    public static Component parseSafePlayerMiniMessage(String input) {
        String sanitized = sanitizeSafePlayerMiniMessage(input);
        return mm.deserialize(sanitized).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static String serializeSafePlayerMiniMessage(String input) {
        return mm.serialize(parseSafePlayerMiniMessage(input));
    }

    public static Component parseTemplate(String template, TagResolver... resolvers) {
        return mm.deserialize(convertToMiniMessage(template), resolvers)
                .decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static Component parseWithPlaceholders(String message, Player p) {
        String processed = usingPapi ? PlaceholderAPI.setPlaceholders(p, message) : message;
        return mm.deserialize(convertToMiniMessage(processed)).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static Component parseWithPlaceholdersCenter(String message, Player p) {
        String processed = usingPapi ? PlaceholderAPI.setPlaceholders(p, center(message)) : center(message);
        return mm.deserialize(convertToMiniMessage(processed)).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private static String sanitizeSafePlayerMiniMessage(String input) {
        String miniMessage = convertToMiniMessage(input);
        Matcher matcher = MINI_MESSAGE_TAG_PATTERN.matcher(miniMessage);
        StringBuilder sanitized = new StringBuilder();

        while (matcher.find()) {
            String tagName = matcher.group(2).toLowerCase();
            String replacement = isSafePlayerTag(tagName) ? matcher.group(0) : "";
            matcher.appendReplacement(sanitized, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sanitized);

        return sanitized.toString();
    }

    private static boolean isSafePlayerTag(String tagName) {
        return SAFE_PLAYER_TAGS.contains(tagName) || HEX_TAG_NAME_PATTERN.matcher(tagName).matches();
    }

    private static String convertToMiniMessage(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        String result = input.replace("§", "&");

        result = UNUSUAL_HEX_PATTERN.matcher(result).replaceAll(match -> {
            String hex = match.group(0).replace("&x", "").replace("&", "");
            return "<#" + hex + ">";
        });

        result = HEX_PATTERN.matcher(result).replaceAll("<#$1>");

        Stack<String> openFormats = new Stack<>();
        StringBuilder output = new StringBuilder();
        Matcher matcher = COLOR_CODE_PATTERN.matcher(result);
        int lastEnd = 0;

        while (matcher.find()) {
            output.append(result, lastEnd, matcher.start());

            char code = matcher.group(1).toLowerCase().charAt(0);

            if (COLOR_MAP.containsKey(code)) {
                while (!openFormats.isEmpty()) {
                    output.append("</").append(openFormats.pop()).append(">");
                }
                output.append("<").append(COLOR_MAP.get(code)).append(">");
            } else if (FORMAT_MAP.containsKey(code)) {
                String format = FORMAT_MAP.get(code);
                if (format.equals("reset")) {
                    while (!openFormats.isEmpty()) {
                        output.append("</").append(openFormats.pop()).append(">");
                    }
                    output.append("<reset>");
                } else {
                    openFormats.push(format);
                    output.append("<").append(format).append(">");
                }
            } else {
                output.append(matcher.group(0));
            }

            lastEnd = matcher.end();
        }

        output.append(result.substring(lastEnd));
        result = output.toString();
        result = NEWLINE_PATTERN.matcher(result).replaceAll("<br>");

        return result;
    }

    private final static int CENTER_PX = 154;
    private final static Pattern pattern2 = Pattern.compile("<([^>]*)>");

    public static String center(String message) {
        int messagePxSize = 0;
        boolean previousCode = false;
        boolean isBold = false;

        for (char c : removeTags(message).toCharArray()) {
            if (c == ' ') continue;

            if (c == '§') {
                previousCode = true;
            }

            if (previousCode && c == 'l') {
                isBold = true;
                previousCode = false;
            }

            if (previousCode && c == 'r') {
                isBold = false;
                previousCode = false;
            }

            DefaultFontInfo dFI = DefaultFontInfo.getDefaultFontInfo(c);
            messagePxSize += isBold ? dFI.getBoldLength() : dFI.getLength();
            messagePxSize++;
        }

        int halvedMessageSize = messagePxSize / 2;
        int toCompensate = CENTER_PX - halvedMessageSize;
        int spaceLength = DefaultFontInfo.SPACE.getLength() + 1;

        StringBuilder finalSb = new StringBuilder();

        for (int compensated = 0; compensated < toCompensate; compensated += spaceLength) {
            finalSb.append(" ");
        }

        return finalSb + message.replace("[|", "<").replace("|]", ">");
    }

    public static String removeTags(String input) {
        Matcher matcher = pattern2.matcher(input);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            String tagContent = matcher.group(1);
            switch (tagContent.toLowerCase()) {
                case "bold":
                case "b":
                    matcher.appendReplacement(result, Matcher.quoteReplacement("§l"));
                    break;
                case "/bold":
                case "/b":
                    matcher.appendReplacement(result, Matcher.quoteReplacement("§r"));
                    break;
                default:
                    matcher.appendReplacement(result, "");
                    break;
            }
        }
        matcher.appendTail(result);

        return result.toString();
    }

}
