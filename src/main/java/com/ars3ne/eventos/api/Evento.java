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
import com.ars3ne.eventos.api.events.*;
import com.ars3ne.eventos.endermod.SyncVelocity;
import com.ars3ne.eventos.hooks.BungeecordHook;
import com.ars3ne.eventos.manager.InventoryManager;
import com.ars3ne.eventos.manager.InventorySerializer;
import com.ars3ne.eventos.utils.NumberFormatter;
import com.ars3ne.eventos.utils.TextColor;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;

public class Evento implements EventoInterface{

    private static final String SPECTATOR_ACTIONBAR = "&cPara sair, use /sair";
    private static final String ELIMINATED_SUBTITLE = "&cEliminado";

    private final List<Player> players = new ArrayList<>();
    private final List<Player> spectators = new ArrayList<>();
    private final List<Player> win = new ArrayList<>();
    private final Map<UUID, GameMode> previousGameModes = new HashMap<>();
    private final Set<UUID> eliminatedSpectators = new HashSet<>();
    private final Set<UUID> inventoryRestoreSpectators = new HashSet<>();
    private final Set<UUID> forcedInventoryRestorePlayers = new HashSet<>();
    private final Set<UUID> forcedInventoryRestoreSpectators = new HashSet<>();
    private int spectatorActionbarTask = -1;
    
    private final EventoType type;
    private boolean happening;
    private boolean open;
    private boolean startCommandsExecuted;
    private boolean endCommandsExecuted;
    private final boolean allow_spectator;
    private final boolean empty_inventory;
    private boolean elimination;
    private final boolean count_participation;
    private final boolean count_win;
    private final boolean bungeecord_enabled;
    private final double money;
    private final String permission;
    private final String identifier;

    private final YamlConfiguration config;

    public Evento(YamlConfiguration config) {

        this.config = config;
        type = EventoType.getEventoType(config.getString("Evento.Type"));
        this.allow_spectator = config.getBoolean("Evento.Spectator mode");
        this.empty_inventory = config.getBoolean("Evento.Empty inventory");
        this.permission = config.getString("Evento.Permission");
        this.count_participation = config.getBoolean("Evento.Count participation");
        this.count_win = config.getBoolean("Evento.Count victory");
        this.bungeecord_enabled = aEventos.getInstance().getConfig().getBoolean("Bungeecord.Enabled");
        this.elimination = false;

        Date date = Calendar.getInstance().getTime();
        DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH-mm-ss");
        String strDate = dateFormat.format(date);

        this.identifier = type.toString() + " " + strDate;

        switch(type) {
            case SPLEEF: case BATATA_QUENTE: case FIGHT: case KILLER: case SUMO: case QUIZ: case ANVIL: case THOR: case BATTLE_ROYALE: case CAMPO_MINADO:
                this.elimination = true;
                break;
        }

        if(config.isSet("custom_reward")) {
            money = config.getDouble("custom_reward");
        }else {
            money = config.getDouble("Rewards.Money");
        }

    }

    public void startCall() {

        this.happening = true;
        this.open = true;

        EventoStartingEvent starting = new EventoStartingEvent(config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
        Bukkit.getPluginManager().callEvent(starting);
        executeStartCommands();

        if(this.bungeecord_enabled && config.getString("Locations.Server") != null){
            BungeecordHook.startEvento(type.toString(), config.getString("filename").substring(0, config.getString("filename").length() - 4));
        }

        new BukkitRunnable() {

            int calls = config.getInt("Evento.Calls");

            @Override
            public void run() {

                if (!Evento.this.isHappening()){
                    cancel();
                    return;
                }

                if (!Evento.this.isOpen()){
                    cancel();
                    return;
                }

                if (calls >= 0){

                    if(!Evento.this.happening) {
                        cancel();
                    }

                    if (!Evento.this.isOpen()){
                        cancel();
                        return;
                    }

                    List<String> broadcast_messages = config.getStringList("Messages.Broadcast");
                    SyncVelocity.sendStartSignal();
                    List<String> formattedMessages = new ArrayList<>();
                    for(String s : broadcast_messages) {
                        formattedMessages.add(s.replace("@players", String.valueOf(Evento.this.players.size())).replace("@broadcasts", String.valueOf(calls)).replace("@name", config.getString("Evento.Title")).replace("@money", NumberFormatter.letterFormat(money)));
                        org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@players", String.valueOf(Evento.this.players.size())).replace("@broadcasts", String.valueOf(calls)).replace("@name", config.getString("Evento.Title")).replace("@money", NumberFormatter.letterFormat(money))));
                    }
                    SyncVelocity.sendMessageVelocity(formattedMessages);

                    calls--;
                }else if(Evento.this.happening){
                    cancel();
                    if (Evento.this.players.size() >= config.getInt("Evento.Mininum players")){
                        Evento.this.open = false;

                        List<String> broadcast_messages = config.getStringList("Messages.Start");
                        SyncVelocity.sendStopSignal();
                        List<String> formattedMessages = new ArrayList<>();
                        for (String s : broadcast_messages) {
                            formattedMessages.add(s.replace("@name", config.getString("Evento.Title")));
                            org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title"))));
                        }
                        SyncVelocity.sendMessageVelocity(formattedMessages);

                        for (Player player : players) {
                            Evento.this.teleport(player, "entrance");
                        }

                        if(Evento.this.bungeecord_enabled && config.getString("Locations.Server") != null && !config.getString("Locations.Server").equals("null")){
                            BungeecordHook.startingEvento(type.toString(), config.getString("filename").substring(0, config.getString("filename").length() - 4));
                        }

                        start();
                        EventoStartedEvent start = new EventoStartedEvent(config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
                        Bukkit.getPluginManager().callEvent(start);

                    } else {

                        if(Evento.this.bungeecord_enabled && config.getString("Locations.Server") != null && !config.getString("Locations.Server").equals("null")){
                            BungeecordHook.stopEvento("noplayers");
                        }

                        List<String> broadcast_messages = config.getStringList("Messages.No players");
                        SyncVelocity.sendStopSignal();
                        List<String> formattedMessages = new ArrayList<>();
                        for(String s : broadcast_messages) {
                            formattedMessages.add(s.replace("@name", config.getString("Evento.Title")));
                            org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title"))));
                        }
                        SyncVelocity.sendMessageVelocity(formattedMessages);

                        Evento.this.stop();

                    }
                }
            }
        }.runTaskTimer(aEventos.getInstance(), 0, config.getInt("Evento.Calls interval") * 20L);
    }

    public void startBungeecord() {
        if(this.open && this.bungeecord_enabled && config.getString("Locations.Server") != null && !config.getString("Locations.Server").equals("null")){

            if (Evento.this.players.size() >= config.getInt("Evento.Mininum players")){
                Evento.this.open = false;

                List<String> broadcast_messages = config.getStringList("Messages.Start");
                SyncVelocity.sendStopSignal();
                List<String> formattedMessages = new ArrayList<>();
                for(String s : broadcast_messages) {
                    formattedMessages.add(s.replace("@name", config.getString("Evento.Title")));
                    org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title"))));
                }
                SyncVelocity.sendMessageVelocity(formattedMessages);

                for (Player player : players) {
                    Evento.this.teleport(player, "entrance");
                }

                BungeecordHook.startingEvento(type.toString(), config.getString("filename").substring(0, config.getString("filename").length() - 4));
                start();
                EventoStartedEvent start = new EventoStartedEvent(config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
                Bukkit.getPluginManager().callEvent(start);

            } else {

                List<String> broadcast_messages = config.getStringList("Messages.No players");
                SyncVelocity.sendStopSignal();
                List<String> formattedMessages = new ArrayList<>();
                for(String s : broadcast_messages) {
                    formattedMessages.add(s.replace("@name", config.getString("Evento.Title")));
                    org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title"))));
                }
                SyncVelocity.sendMessageVelocity(formattedMessages);

                Evento.this.stop();

            }

        }
    }

    public void start() {

    }

    public void forceStart() {

        Evento.this.open = false;

        List<String> broadcast_messages = config.getStringList("Messages.Start");
        SyncVelocity.sendStopSignal();
        List<String> formattedMessages = new ArrayList<>();
        for(String s : broadcast_messages) {
            formattedMessages.add(s.replace("@name", config.getString("Evento.Title")));
            org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title"))));
        }
        SyncVelocity.sendMessageVelocity(formattedMessages);

        for (Player player : players) {
            Evento.this.teleport(player, "entrance");
        }

        if(Evento.this.bungeecord_enabled && config.getString("Locations.Server") != null && !config.getString("Locations.Server").equals("null")){
            BungeecordHook.startingEvento(type.toString(), config.getString("filename").substring(0, config.getString("filename").length() - 4));
        }

        start();
        EventoStartedEvent start = new EventoStartedEvent(config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
        Bukkit.getPluginManager().callEvent(start);

    }
    public void winner(Player p) {

    }

    public void setWinner(Player p) {

        if(aEventos.getInstance().getEconomy() != null) aEventos.getInstance().getEconomy().depositPlayer(p, this.money);

        if(!this.count_win) return;

        List<String> winners = new ArrayList<>();
        winners.add(p.getUniqueId().toString());
        this.win.add(p);
        
        aEventos.getConnectionManager().insertUser(p.getUniqueId());
        aEventos.getConnectionManager().addWin(config.getString("filename").substring(0, config.getString("filename").length() - 4), p.getUniqueId());

        aEventos.getConnectionManager().setEventoWinner(config.getString("filename").substring(0, config.getString("filename").length() - 4), winners);
        aEventos.getTagManager().updateTagHolder(config);
        aEventos.updateTags();
        aEventos.getCacheManager().updateCache();
        InventoryManager.reload();

        PlayerWinEvent win = new PlayerWinEvent(p, config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
        Bukkit.getPluginManager().callEvent(win);

    }

    public void setWinners() {

        if(EventoType.isEventoGuild(type)) return;
        if(!this.count_win) return;

        List<String> winners = new ArrayList<>();

        for (Player p: players) {
            this.win.add(p);
            winners.add(p.getUniqueId().toString());
            aEventos.getConnectionManager().insertUser(p.getUniqueId());
            aEventos.getConnectionManager().addWin(config.getString("filename").substring(0, config.getString("filename").length() - 4), p.getUniqueId());
            PlayerWinEvent win = new PlayerWinEvent(p, config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
            Bukkit.getPluginManager().callEvent(win);
            if(aEventos.getInstance().getEconomy() != null) aEventos.getInstance().getEconomy().depositPlayer(p, this.money);
        }

        aEventos.getConnectionManager().setEventoWinner(config.getString("filename").substring(0, config.getString("filename").length() - 4), winners);
        aEventos.getTagManager().updateTagHolder(config);
        aEventos.updateTags();
        aEventos.getCacheManager().updateCache();
        InventoryManager.reload();

    }

    public void setWinners(Set<Player> winners_list) {

        if(EventoType.isEventoGuild(type)) return;
        if(!this.count_win) return;
        if(this.elimination) return;

        List<String> winners = new ArrayList<>();

        for (Player p: winners_list) {
            this.win.add(p);
            winners.add(p.getUniqueId().toString());
            aEventos.getConnectionManager().insertUser(p.getUniqueId());
            aEventos.getConnectionManager().addWin(config.getString("filename").substring(0, config.getString("filename").length() - 4), p.getUniqueId());
            PlayerWinEvent win = new PlayerWinEvent(p, config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
            Bukkit.getPluginManager().callEvent(win);
            if(aEventos.getInstance().getEconomy() != null) aEventos.getInstance().getEconomy().depositPlayer(p, this.money);
        }

        aEventos.getConnectionManager().setEventoWinner(config.getString("filename").substring(0, config.getString("filename").length() - 4), winners);
        aEventos.getTagManager().updateTagHolder(config);
        aEventos.updateTags();
        aEventos.getCacheManager().updateCache();
        InventoryManager.reload();

    }

    public void setWinners(String guild_name, HashMap<OfflinePlayer, Integer> kills) {

        if(!EventoType.isEventoGuild(type)) return;
        if(!this.count_win) return;

        List<String> winners = new ArrayList<>();

        for (Player p: players) {
            this.win.add(p);
            winners.add(p.getUniqueId().toString());
            aEventos.getConnectionManager().insertUser(p.getUniqueId());
            aEventos.getConnectionManager().addWin(config.getString("filename").substring(0, config.getString("filename").length() - 4), p.getUniqueId());
            PlayerWinEvent win = new PlayerWinEvent(p, config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
            Bukkit.getPluginManager().callEvent(win);
            if(aEventos.getInstance().getEconomy() != null) aEventos.getInstance().getEconomy().depositPlayer(p, this.money);
        }

        aEventos.getConnectionManager().setEventoGuildWinner(config.getString("filename").substring(0, config.getString("filename").length() - 4), guild_name, kills, winners);        aEventos.getTagManager().updateTagHolder(config);
        aEventos.updateTags();
        aEventos.updateTags();
        aEventos.getCacheManager().updateCache();
        InventoryManager.reload();

    }

    public void stop() {

    }

    public void removePlayers() {

        this.happening = false;
        this.open = false;

        if(this.bungeecord_enabled && config.getString("Locations.Server") != null && !config.getString("Locations.Server").equals("null")){
            BungeecordHook.stopEvento("ended");
        }

        for (Player player : players) {

            restorePlayerInventory(player, false);

            if(!this.open && !this.win.contains(player)) {
                PlayerLoseEvent lose = new PlayerLoseEvent(player, config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
                Bukkit.getPluginManager().callEvent(lose);
            }
            this.teleport(player, "exit");
        }

        for (Player player : new ArrayList<>(spectators)) {
            // TODO: Corrigir erro.
            //player.getInventory().clear();
            removeSpectator(player, false);
        }

        stopSpectatorActionbar();

        EventoStopEvent stop = new EventoStopEvent(config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
        Bukkit.getPluginManager().callEvent(stop);

        aEventos.getEventoManager().startEvento(EventoType.NONE, null);
        executeEndCommands();
    }

    public void joinBungeecord(Player p) {
        if(this.bungeecord_enabled && config.getString("Locations.Server") != null && !config.getString("Locations.Server").equals("null")){
            BungeecordHook.joinEvento(p.getName());
        }else {
            join(p);
        }
    }

    public void saveInventoryForRestore(Player p) {
        InventorySerializer.serialize(p, this.identifier, true);
        forcedInventoryRestorePlayers.add(p.getUniqueId());
    }

    public void saveSpectatorInventoryForRestore(Player p) {
        InventorySerializer.serialize(p, this.identifier, true);
        forcedInventoryRestoreSpectators.add(p.getUniqueId());
    }

    public void join(Player p) {

        if(this.empty_inventory) p.getInventory().clear();

        p.setFoodLevel(20);
        players.add(p);
        this.teleport(p, "lobby");

        for(PotionEffect potion: p.getActivePotionEffects()) {
            p.removePotionEffect(potion.getType());
        }

        for (Player player : players) {
            player.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Joined").replace("&", "§").replace("@player", p.getName())));
        }

        for (Player player : spectators) {
            player.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Joined").replace("&", "§").replace("@player", p.getName())));
        }

        PlayerJoinEvent join = new PlayerJoinEvent(p, config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
        Bukkit.getPluginManager().callEvent(join);


    }

    public void leave(Player p) {

        if(players.contains(p)) {

            for (Player player : players) {
                player.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Leave").replace("&", "§").replace("@player", p.getName())));
            }

            for (Player player : spectators) {
                player.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Leave").replace("&", "§").replace("@player", p.getName())));
            }
        }

        if(spectators.contains(p)) {
            removeSpectator(p, true);
            return;
        }

        PlayerLoseEvent lose = new PlayerLoseEvent(p, config.getString("filename").substring(0, config.getString("filename").length() - 4), type);
        Bukkit.getPluginManager().callEvent(lose);

        this.remove(p, true);

    }

    public void leaveBungeecord(Player p) {
        if(!notifyLeave(p)) {
            leave(p);
        }
    }

    public boolean notifyLeave(Player p) {
        if(this.bungeecord_enabled && config.getString("Locations.Server") != null && !config.getString("Locations.Server").equals("null")) {
            BungeecordHook.leaveEvento(p.getName());
            return true;
        }
        return false;
    }

    public void remove(Player p) {

        if(spectators.contains(p)) {
            removeSpectator(p, false);
            return;
        }

        players.remove(p);
        this.teleport(p, "exit");

        restorePlayerInventory(p, false);

        for(PotionEffect potion: p.getActivePotionEffects()) {
            p.removePotionEffect(potion.getType());
        }

        if(shouldResolveEliminationEnd() && !this.open && this.elimination && players.size() == 1) {
            this.winner(players.get(0));
        }

        if(shouldResolveEliminationEnd() && !this.open && players.size() == 0) {
            List<String> broadcast_messages = config.getStringList("Messages.No winner");
            List<String> formattedMessages = new ArrayList<>();
            for(String s : broadcast_messages) {
                formattedMessages.add(s.replace("@name", config.getString("Evento.Title")));
                org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title"))));
            }
            SyncVelocity.sendMessageVelocity(formattedMessages);
            this.stop();
        }

    }

    public void remove(Player p, boolean leaved) {

        if(spectators.contains(p)) {
            removeSpectator(p, leaved);
            return;
        }

        players.remove(p);
        this.teleport(p, "exit");

        restorePlayerInventory(p, leaved);

        for(PotionEffect potion: p.getActivePotionEffects()) {
            p.removePotionEffect(potion.getType());
        }

        if(shouldResolveEliminationEnd() && !this.open && this.elimination && players.size() == 1) {
            this.winner(players.get(0));
        }

        if(shouldResolveEliminationEnd() && !this.open && players.size() == 0) {
            List<String> broadcast_messages = config.getStringList("Messages.No winner");
            List<String> formattedMessages = new ArrayList<>();
            for(String s : broadcast_messages) {
                formattedMessages.add(s.replace("@name", config.getString("Evento.Title")));
                org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title"))));
            }
            SyncVelocity.sendMessageVelocity(formattedMessages);
            this.stop();
        }

    }

    public void spectate(Player p) {
        p.getInventory().clear();
        p.setFoodLevel(20);
        setSpectatorGameMode(p);
        if(!spectators.contains(p)) spectators.add(p);
        startSpectatorActionbar();
        this.teleport(p, "spectator");
    }

    public void eliminateToSpectator(Player p) {
        if(!players.contains(p)) return;

        Location location = p.getLocation().clone();
        players.remove(p);

        UUID uuid = p.getUniqueId();
        boolean forceRestore = forcedInventoryRestorePlayers.remove(uuid);
        if(this.empty_inventory || forceRestore) {
            p.getInventory().clear();
            if(forceRestore) {
                forcedInventoryRestoreSpectators.add(uuid);
            }else {
                inventoryRestoreSpectators.add(uuid);
            }
        }

        for(PotionEffect potion: p.getActivePotionEffects()) {
            p.removePotionEffect(potion.getType());
        }

        if(p.isDead()) p.spigot().respawn();
        try {
            p.setHealth(p.getMaxHealth());
        } catch (IllegalArgumentException ignored) {
        }
        p.setFoodLevel(20);
        p.setFireTicks(0);

        setSpectatorGameMode(p);
        if(!spectators.contains(p)) spectators.add(p);
        eliminatedSpectators.add(uuid);
        startSpectatorActionbar();
        p.teleport(location);
        sendEliminatedSubtitle(p);

        checkEliminationEnd();
    }

    public void spectateBungeecord(Player p) {
        if(this.bungeecord_enabled && config.getString("Locations.Server") != null && !config.getString("Locations.Server").equals("null")){
            BungeecordHook.spectateEvento(p.getName());
        }else {
            spectate(p);
        }
    }

    public void executeConsoleCommand(Player p, String command) {

        if(this.bungeecord_enabled && config.getString("Locations.Server") != null && !config.getString("Locations.Server").equals("null")){
            BungeecordHook.executeCommand(p.getName(), command, config.getString("Locations.Server"));
        }else {
            aEventos.getInstance().getServer().dispatchCommand(aEventos.getInstance().getServer().getConsoleSender(), command);
        }

    }

    private void executeStartCommands() {
        if(startCommandsExecuted) return;
        startCommandsExecuted = true;
        executeLifecycleCommands("Start");
    }

    private void executeEndCommands() {
        if(endCommandsExecuted) return;
        endCommandsExecuted = true;
        executeLifecycleCommands("End");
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

    private void restorePlayerInventory(Player p, boolean leaved) {
        if(forcedInventoryRestorePlayers.remove(p.getUniqueId())) {
            p.getInventory().clear();
            if(p.isDead()) p.spigot().respawn();
            InventorySerializer.deserialize(p, this.identifier, leaved, true);
            return;
        }

        if(this.empty_inventory) {
            p.getInventory().clear();
            if(aEventos.getInstance().getConfig().getBoolean("Save inventory")) {
                if(p.isDead()) p.spigot().respawn();
                InventorySerializer.deserialize(p, this.identifier, leaved);
            }
        }
    }

    private void removeSpectator(Player p, boolean leaved) {
        spectators.remove(p);

        UUID uuid = p.getUniqueId();
        boolean eliminated = eliminatedSpectators.remove(uuid);
        boolean restoreInventory = inventoryRestoreSpectators.remove(uuid);
        boolean forceRestoreInventory = forcedInventoryRestoreSpectators.remove(uuid);

        if(forceRestoreInventory) {
            p.getInventory().clear();
            if(p.isDead()) p.spigot().respawn();
            InventorySerializer.deserialize(p, this.identifier, leaved, true);
        }else if(restoreInventory) {
            p.getInventory().clear();
            if(aEventos.getInstance().getConfig().getBoolean("Save inventory")) {
                if(p.isDead()) p.spigot().respawn();
                InventorySerializer.deserialize(p, this.identifier, leaved);
            }
        }else if(!eliminated) {
            p.getInventory().clear();
        }

        restoreGameMode(p);
        this.teleport(p, "exit");

        if(spectators.isEmpty()) stopSpectatorActionbar();
    }

    private void setSpectatorGameMode(Player p) {
        previousGameModes.putIfAbsent(p.getUniqueId(), p.getGameMode());
        p.setGameMode(GameMode.SPECTATOR);
    }

    private void restoreGameMode(Player p) {
        GameMode previous = previousGameModes.remove(p.getUniqueId());
        if(previous != null) {
            p.setGameMode(previous);
        }
    }

    private void startSpectatorActionbar() {
        if(spectatorActionbarTask != -1) return;

        spectatorActionbarTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(aEventos.getInstance(), () -> {
            if(spectators.isEmpty() || (!isHappening() && !isOpen())) {
                stopSpectatorActionbar();
                return;
            }

            for(Player player : spectators) {
                if(player == null || !player.isOnline()) continue;
                player.sendActionBar(TextColor.parse(SPECTATOR_ACTIONBAR.replace("&", "§")));
            }
        }, 0L, 20L);
    }

    private void stopSpectatorActionbar() {
        if(spectatorActionbarTask == -1) return;
        Bukkit.getScheduler().cancelTask(spectatorActionbarTask);
        spectatorActionbarTask = -1;
    }

    private void sendEliminatedSubtitle(Player p) {
        String subtitle = TextColor.legacy(ELIMINATED_SUBTITLE.replace("&", "§"));

        try {
            Player.class.getMethod("sendTitle", String.class, String.class, int.class, int.class, int.class).invoke(p, "", subtitle, 5, 40, 10);
        } catch (NoSuchMethodException ignored) {
            try {
                Player.class.getMethod("sendTitle", String.class, String.class).invoke(p, "", subtitle);
            } catch (ReflectiveOperationException ignoredToo) {
            }
        } catch (ReflectiveOperationException ignored) {
        }
    }

    protected void checkEliminationEnd() {
        if(shouldResolveEliminationEnd() && !this.open && this.elimination && players.size() == 1) {
            this.winner(players.get(0));
        }

        if(shouldResolveEliminationEnd() && !this.open && players.size() == 0) {
            List<String> broadcast_messages = config.getStringList("Messages.No winner");
            List<String> formattedMessages = new ArrayList<>();
            for(String s : broadcast_messages) {
                formattedMessages.add(s.replace("@name", config.getString("Evento.Title")));
                org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title"))));
            }
            SyncVelocity.sendMessageVelocity(formattedMessages);
            this.stop();
        }
    }

    protected boolean shouldResolveEliminationEnd() {
        return true;
    }

    public YamlConfiguration getConfig() {
        return this.config;
    }

    public List<Player> getPlayers() {
        return this.players;
    }

    public List<Player> getSpectators() {
        return this.spectators;
    }

    public String getPermission() { return this.permission; }

    public EventoType getType() { return this.type; }

    public String getIdentifier() { return this.identifier; }

    public boolean isElimination() { return this.elimination; }

    public boolean isHappening() {
        return this.happening;
    }

    public boolean isOpen() {
        return this.open;
    }

    public boolean isSpectatorAllowed() {
        return this.allow_spectator;
    }

    public boolean requireEmptyInventory() {
        return this.empty_inventory;
    }

    public boolean countParticipation() {
        return this.count_participation;
    }

    public boolean countWin() {
        return this.count_win;
    }

    protected void teleport(Player p, String location) {
        World w;
        double x,y,z;
        float yaw,pitch;

        switch(location) {
            case "lobby":
                w = aEventos.getInstance().getServer().getWorld(config.getString("Locations.Lobby.world"));
                x = config.getDouble("Locations.Lobby.x");
                y = config.getDouble("Locations.Lobby.y");
                z = config.getDouble("Locations.Lobby.z");
                yaw = config.getLong("Locations.Lobby.yaw");
                pitch = config.getLong("Locations.Lobby.pitch");
                p.teleport(new Location(w, x, y, z, yaw, pitch));
                break;
            case "entrance":
                w = aEventos.getInstance().getServer().getWorld(config.getString("Locations.Entrance.world"));
                x = config.getDouble("Locations.Entrance.x");
                y = config.getDouble("Locations.Entrance.y");
                z = config.getDouble("Locations.Entrance.z");
                yaw = config.getLong("Locations.Entrance.yaw");
                pitch = config.getLong("Locations.Entrance.pitch");
                p.teleport(new Location(w, x, y, z, yaw, pitch));
                break;
            case "exit":
                if(this.count_participation && !this.open) {
                    aEventos.getConnectionManager().insertUser(p.getUniqueId());
                    aEventos.getConnectionManager().addParticipation(config.getString("filename").substring(0, config.getString("filename").length() - 4), p.getUniqueId());
                }
                w = aEventos.getInstance().getServer().getWorld(config.getString("Locations.Exit.world"));
                x = config.getDouble("Locations.Exit.x");
                y = config.getDouble("Locations.Exit.y");
                z = config.getDouble("Locations.Exit.z");
                yaw = config.getLong("Locations.Exit.yaw");
                pitch = config.getLong("Locations.Exit.pitch");
                p.teleport(new Location(w, x, y, z, yaw, pitch));
                break;
            case "spectator":
                w = aEventos.getInstance().getServer().getWorld(config.getString("Locations.Spectator.world"));
                x = config.getDouble("Locations.Spectator.x");
                y = config.getDouble("Locations.Spectator.y");
                z = config.getDouble("Locations.Spectator.z");
                yaw = config.getLong("Locations.Spectator.yaw");
                pitch = config.getLong("Locations.Spectator.pitch");
                p.teleport(new Location(w, x, y, z, yaw, pitch));
                break;
        }
    }
}
