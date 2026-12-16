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

import com.ars3ne.eventos.aEventos;
import com.ars3ne.eventos.api.events.EventoStartedEvent;
import com.ars3ne.eventos.api.events.EventoStartingEvent;
import com.ars3ne.eventos.api.events.EventoStopEvent;
import com.ars3ne.eventos.api.events.PlayerWinEvent;
import com.ars3ne.eventos.manager.EventPlaceholderState;
import com.ars3ne.eventos.manager.GlobalBroadcastPublisher;
import com.ars3ne.eventos.manager.RewardDisplayFormatter;
import com.ars3ne.eventos.utils.NumberFormatter;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;

public class EventoChat implements EventoInterface{

    private final EventoType type;
    private boolean happening;
    private boolean open;
    private boolean startCommandsExecuted;
    private boolean endLobbyCommandsExecuted;
    private boolean startEventCommandsExecuted;
    private boolean endCommandsExecuted;
    private final boolean count_participation;
    private final boolean count_win;
    private final String permission;
    private final YamlConfiguration config;
    private final double reward;

    public EventoChat(YamlConfiguration config) {

        this.config = config;
        type = EventoType.getEventoType(config.getString("Evento.Type"));
        this.permission = config.getString("Evento.Permission");

        if(config.isSet("custom_reward")) {
            reward = config.getDouble("custom_reward");
        }else {
            reward = -1;
        }

        switch(type) {
            case VOTACAO:
                this.count_participation = false;
                this.count_win = false;
                break;
            default:
                this.count_participation = config.getBoolean("Evento.Count participation");
                this.count_win = config.getBoolean("Evento.Count victory");
                break;
        }

    }

    public void startCall() {

        this.happening = true;
        this.open = true;

        EventoStartingEvent starting = new EventoStartingEvent(config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
        Bukkit.getPluginManager().callEvent(starting);
        executeStartLobbyCommands();

        new BukkitRunnable() {

            int calls = config.getInt("Evento.Calls");

            @Override
            public void run() {

                if (!EventoChat.this.isHappening()){
                    cancel();
                    return;
                }

                if (!EventoChat.this.isOpen()){
                    cancel();
                    return;
                }

                if (calls >= 0){

                    if(!EventoChat.this.happening) {
                        cancel();
                    }

                    if (!EventoChat.this.isOpen()){
                        cancel();
                        return;
                    }

                    EventPlaceholderState.setCallsRemaining(calls);
                    List<String> broadcast_messages = config.getStringList("Messages.Broadcast");
                    for(String s : broadcast_messages) {
                        parseMessage(s, calls);
                    }
                    GlobalBroadcastPublisher.publishEventCallAlert(config, GlobalBroadcastPublisher.placeholders(
                            "@broadcasts", String.valueOf(calls),
                            "@name", config.getString("Evento.Title")));

                    calls--;
                }else if(EventoChat.this.happening){

                    cancel();
                    EventoChat.this.open = false;
                    EventPlaceholderState.clearCalls();
                    executeEndLobbyCommands();
                    start();
                    executeStartEventCommands();

                    EventoStartedEvent start = new EventoStartedEvent(config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
                    Bukkit.getPluginManager().callEvent(start);

                }
            }
        }.runTaskTimer(aEventos.getInstance(), 0, config.getInt("Evento.Calls interval") * 20L);
    }

    public void start() {

    }

    public void forceStart() {

        this.open = false;
        EventPlaceholderState.clearCalls();
        executeEndLobbyCommands();
        start();
        executeStartEventCommands();

        EventoStartedEvent start = new EventoStartedEvent(config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
        Bukkit.getPluginManager().callEvent(start);

    }

    public void winner(Player p) {

    }

    public void setWinner(Player p) {

        if(!this.count_win) return;

        List<String> winners = new ArrayList<>();
        winners.add(p.getUniqueId().toString());

        aEventos.getConnectionManager().insertUser(p.getUniqueId());
        aEventos.getConnectionManager().addWin(config.getString("filename").substring(0, config.getString("filename").length() - 4), p.getUniqueId());

        aEventos.getConnectionManager().setEventoWinner(config.getString("filename").substring(0, config.getString("filename").length() - 4), winners);
        aEventos.getTagManager().updateTagHolder(config, winners);

        PlayerWinEvent win = new PlayerWinEvent(p, config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
        Bukkit.getPluginManager().callEvent(win);

    }

    public void setWinners() {

    }

    public void stop() {

    }

    public void removePlayers() {

        this.happening = false;
        this.open = false;
        EventPlaceholderState.clearCalls();

        EventoStopEvent stop = new EventoStopEvent(config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
        Bukkit.getPluginManager().callEvent(stop);

        aEventos.getCacheManager().updateCache();
        aEventos.getEventoChatManager().startEvento(EventoType.NONE, null);
        executeEndCommands();
    }

    private void executeStartLobbyCommands() {
        if(startCommandsExecuted) return;
        startCommandsExecuted = true;
        executeLifecycleCommands("Start_Lobby");
    }

    private void executeEndLobbyCommands() {
        if(endLobbyCommandsExecuted) return;
        endLobbyCommandsExecuted = true;
        executeLifecycleCommands("End_Lobby");
    }

    private void executeStartEventCommands() {
        if(startEventCommandsExecuted) return;
        startEventCommandsExecuted = true;
        executeLifecycleCommands("Start_Event");
    }

    private void executeEndCommands() {
        if(endCommandsExecuted) return;
        endCommandsExecuted = true;
        executeLifecycleCommands("End_Event");
    }

    private void executeLifecycleCommands(String moment) {
        List<String> commands = aEventos.getInstance().getConfig().getStringList("Event commands." + moment);

        for(String command : commands) {
            String formatted = formatLifecycleCommand(command);
            if(formatted.isEmpty()) continue;
            aEventos.getInstance().getServer().dispatchCommand(aEventos.getInstance().getServer().getConsoleSender(), formatted);
        }
    }

    private String formatLifecycleCommand(String command) {
        if(command == null) return "";

        String formatted = command.trim();
        if(formatted.startsWith("/")) formatted = formatted.substring(1).trim();
        if(formatted.isEmpty()) return "";

        return formatted
                .replace("@name", config.getString("Evento.Title", ""))
                .replace("@file", getEventFileName())
                .replace("@type", EventoType.getString(type));
    }

    private String getEventFileName() {
        String filename = config.getString("filename", "");
        if(filename.endsWith(".yml")) return filename.substring(0, filename.length() - 4);
        return filename;
    }

    protected void broadcast(String path, String... placeholders) {
        GlobalBroadcastPublisher.broadcast(config, path, GlobalBroadcastPublisher.placeholders(placeholders));
    }

    protected void broadcastFormatted(String message) {
        GlobalBroadcastPublisher.broadcastFormatted(message);
    }

    protected void publishGlobalFormatted(String message) {
        GlobalBroadcastPublisher.publishFormatted(message);
    }

    public void join(Player p) {
    }

    public void leave(Player p) {

    }

    public void remove(Player p) {

    }

    public void remove(Player p, boolean leaved) {

    }

    public void spectate(Player p) {

    }

    public void parseMessage(String s, int calls) {
        GlobalBroadcastPublisher.broadcast(java.util.Collections.singletonList(s), GlobalBroadcastPublisher.placeholders(
                "@broadcasts", String.valueOf(calls),
                "@name", config.getString("Evento.Title")));
    }

    protected String formatRewardDisplay(double reward) {
        String rewardDisplay = reward == -1 ? "" : NumberFormatter.parse(reward);
        return RewardDisplayFormatter.format(config, rewardDisplay, rewardDisplay);
    }

    public void parseCommand(Player p, String[] args) {

    }

    public void parsePlayerMessage(Player p, String message) {

    }

    public YamlConfiguration getConfig() {
        return this.config;
    }

    public List<Player> getPlayers() {
        return null;
    }

    public List<Player> getSpectators() {
        return null;
    }

    public String getPermission() { return this.permission; }

    public EventoType getType() { return this.type; }

    public boolean isElimination() { return false; }

    public boolean isHappening() {
        return this.happening;
    }

    public boolean isOpen() {
        return this.open;
    }

    public boolean isSpectatorAllowed() {
        return false;
    }

    public boolean requireEmptyInventory() {
        return false;
    }

    public boolean countParticipation() {
        return this.count_participation;
    }

    public boolean countWin() {
        return this.count_win;
    }

    public double getReward() { return this.reward; }
}
