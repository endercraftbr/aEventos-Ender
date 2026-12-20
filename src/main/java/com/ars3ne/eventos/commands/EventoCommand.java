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

package com.ars3ne.eventos.commands;

import com.ars3ne.eventos.aEventos;
import com.ars3ne.eventos.api.EventoChat;
import com.ars3ne.eventos.api.EventoType;
import com.ars3ne.eventos.eventos.chat.Bolao;
import com.ars3ne.eventos.eventos.chat.FastClick;
import com.ars3ne.eventos.eventos.chat.Loteria;
import com.ars3ne.eventos.eventos.chat.Sorteio;
import com.ars3ne.eventos.eventos.chat.Votacao;
import com.ars3ne.eventos.hooks.BungeecordHook;
import com.ars3ne.eventos.manager.EventPlaceholderState;
import com.ars3ne.eventos.manager.GlobalBroadcastPublisher;
import com.ars3ne.eventos.manager.InventoryManager;
import com.ars3ne.eventos.manager.InventorySerializer;
import com.ars3ne.eventos.utils.EventoConfigFile;
import com.ars3ne.eventos.utils.NumberFormatter;
import com.ars3ne.eventos.utils.TextColor;
import com.ars3ne.eventos.utils.Utils;
import com.cryptomorin.xseries.XItemStack;
import dev.jorel.commandapi.CommandAPICommand;
import dev.jorel.commandapi.arguments.Argument;
import dev.jorel.commandapi.arguments.ArgumentSuggestions;
import dev.jorel.commandapi.arguments.EntitySelectorArgument;
import dev.jorel.commandapi.arguments.IntegerArgument;
import dev.jorel.commandapi.arguments.StringArgument;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class EventoCommand {

    public static final Map<Player, YamlConfiguration> setup = new HashMap<>();
    private static final List<String> DEFAULT_EVENT_CONFIGS = Arrays.asList(
            "parkour", "campominado", "spleef", "sinuca", "tntrun", "corrida", "semaforo", "batataquente",
            "frog", "fight", "killer", "mvp", "sumo", "astronauta", "paintball", "votacao",
            "hunter", "quiz", "anvil", "loteria", "bolao", "gladiador", "matematica",
            "palavra", "fastclick", "nexus", "sorteio", "thor", "battleroyale"
    );

    public void register() {
        new CommandAPICommand("evento")
                .withAliases("aeventos")
                .executes((sender, args) -> {
                    handleJoin(sender);
                })
                .withSubcommand(new CommandAPICommand("sair")
                        .executes((sender, args) -> {
                            handleLeave(sender);
                        }))
                .withSubcommand(new CommandAPICommand("assistir")
                        .withPermission("aeventos.spectator")
                        .executes((sender, args) -> {
                            handleSpectate(sender);
                        }))
                .withSubcommand(new CommandAPICommand("camarote")
                        .withPermission("aeventos.spectator")
                        .executes((sender, args) -> {
                            handleSpectate(sender);
                        }))
                .withSubcommand(new CommandAPICommand("parar")
                        .withAliases("cancelar")
                        .withPermission("aeventos.admin")
                        .executes((sender, args) -> {
                            handleStop(sender);
                        }))
                .withSubcommand(new CommandAPICommand("reload")
                        .withPermission("aeventos.admin")
                        .executes((sender, args) -> {
                            handleReload(sender);
                        }))
                .withSubcommand(new CommandAPICommand("forcestart")
                        .withPermission("aeventos.admin")
                        .executes((sender, args) -> {
                            handleForceStart(sender);
                        }))
                .withSubcommand(new CommandAPICommand("ajuda")
                        .withAliases("help")
                        .executes((sender, args) -> {
                            handleHelp(sender);
                        }))
                .withSubcommand(iniciarSubcommand())
                .withSubcommand(kickSubcommand())
                .withSubcommand(criarConfigSubcommand())
                .withSubcommand(setupSubcommand())
                .withSubcommand(new CommandAPICommand("entrar")
                        .executes((sender, args) -> {
                            handleChatEnter(sender);
                        }))
                .withSubcommand(new CommandAPICommand("apostar")
                        .withArguments(new IntegerArgument("numero"))
                        .executes((sender, args) -> {
                            handleChatBet(sender, (Integer) args.get("numero"));
                        }))
                .withSubcommand(new CommandAPICommand("votar")
                        .withArguments(new IntegerArgument("alternativa"))
                        .executes((sender, args) -> {
                            handleChatVote(sender, (Integer) args.get("alternativa"));
                        }))
                .withSubcommand(new CommandAPICommand("clicar")
                        .withArguments(new IntegerArgument("linha"))
                        .withArguments(new IntegerArgument("indice"))
                        .executes((sender, args) -> {
                            handleChatClick(sender, (Integer) args.get("linha"), (Integer) args.get("indice"));
                        }))
                .register();

        new CommandAPICommand("sair")
                .executes((sender, args) -> {
                    handleLeave(sender);
                })
                .register();

        new CommandAPICommand("eventos")
                .executes((sender, args) -> {
                    handleOpenEvents(sender);
                })
                .register();
    }

    private CommandAPICommand iniciarSubcommand() {
        return new CommandAPICommand("iniciar")
                .withPermission("aeventos.admin")
                .withArguments(eventNameArgument("evento"))
                .withOptionalArguments(new StringArgument("recompensa"))
                .executes((sender, args) -> {
                    handleStart(sender, (String) args.get("evento"), (String) args.get("recompensa"));
                });
    }

    private CommandAPICommand kickSubcommand() {
        return new CommandAPICommand("kick")
                .withPermission("aeventos.admin")
                .withArguments(new EntitySelectorArgument.OnePlayer("jogador"))
                .executes((sender, args) -> {
                    handleKick(sender, (Player) args.get("jogador"));
                });
    }

    private CommandAPICommand criarConfigSubcommand() {
        return new CommandAPICommand("criarconfig")
                .withPermission("aeventos.admin")
                .withArguments(new StringArgument("evento").replaceSuggestions(ArgumentSuggestions.stringCollection(info -> defaultEventConfigSuggestions())))
                .executes((sender, args) -> {
                    handleCreateConfig(sender, (String) args.get("evento"));
                });
    }

    private CommandAPICommand setupSubcommand() {
        return new CommandAPICommand("setup")
                .withPermission("aeventos.admin")
                .executes((sender, args) -> {
                    handleSetupRoot(sender);
                })
                .withSubcommand(new CommandAPICommand("editar")
                        .withArguments(eventNameArgument("evento"))
                        .executes((sender, args) -> {
                            handleSetupEdit(sender, (String) args.get("evento"));
                        }))
                .withSubcommand(new CommandAPICommand("entrada")
                        .executes((sender, args) -> {
                            handleSetupLocation(sender, "Locations.Entrance", "");
                        }))
                .withSubcommand(new CommandAPICommand("saida")
                        .executes((sender, args) -> {
                            handleSetupLocation(sender, "Locations.Exit", "");
                        }))
                .withSubcommand(new CommandAPICommand("espera")
                        .withAliases("fila", "lobby")
                        .executes((sender, args) -> {
                            handleSetupLocation(sender, "Locations.Lobby", "");
                        }))
                .withSubcommand(new CommandAPICommand("camarote")
                        .withAliases("assistir")
                        .executes((sender, args) -> {
                            handleSetupLocation(sender, "Locations.Spectator", "");
                        }))
                .withSubcommand(new CommandAPICommand("pos")
                        .executes((sender, args) -> {
                            handleSetupPositionTool(sender);
                        }))
                .withSubcommand(setupPositionSubcommand("pos1", "Pos1"))
                .withSubcommand(setupPositionSubcommand("pos2", "Pos2"))
                .withSubcommand(setupPositionSubcommand("pos3", "Pos3"))
                .withSubcommand(setupPositionSubcommand("pos4", "Pos4"))
                .withSubcommand(setupKitSubcommand())
                .withSubcommand(new CommandAPICommand("sair")
                        .executes((sender, args) -> {
                            handleSetupExit(sender);
                        }));
    }

    private CommandAPICommand setupPositionSubcommand(String name, String position) {
        return new CommandAPICommand(name)
                .executes((sender, args) -> {
                    handleSetupPosition(sender, position);
                });
    }

    private CommandAPICommand setupKitSubcommand() {
        return new CommandAPICommand("kit")
                .withAliases("item", "itens")
                .executes((sender, args) -> {
                    handleSetupKit(sender, null);
                })
                .withSubcommand(new CommandAPICommand("normal")
                        .executes((sender, args) -> {
                            handleSetupKit(sender, "normal");
                        }))
                .withSubcommand(new CommandAPICommand("last")
                        .executes((sender, args) -> {
                            handleSetupKit(sender, "last");
                        }))
                .withSubcommand(new CommandAPICommand("lastfight")
                        .executes((sender, args) -> {
                            handleSetupKit(sender, "lastfight");
                        }));
    }

    private Argument<String> eventNameArgument(String nodeName) {
        return new StringArgument(nodeName).replaceSuggestions(ArgumentSuggestions.stringCollection(info -> configuredEventNames()));
    }

    private Collection<String> configuredEventNames() {
        List<File> files = EventoConfigFile.getAllFiles();
        if(files == null) return Collections.emptyList();

        return files.stream()
                .map(File::getName)
                .filter(name -> name.endsWith(".yml"))
                .map(name -> name.substring(0, name.length() - 4))
                .filter(name -> !name.contains("converted"))
                .sorted()
                .collect(Collectors.toList());
    }

    private Collection<String> defaultEventConfigSuggestions() {
        return DEFAULT_EVENT_CONFIGS.stream()
                .filter(this::hasDefaultEventResource)
                .filter(name -> !EventoConfigFile.exists(name))
                .collect(Collectors.toList());
    }

    private boolean hasDefaultEventResource(String name) {
        try(InputStream resource = aEventos.getInstance().getResource("eventos/" + name + ".yml")) {
            return resource != null;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean isInventoryBypassWorld(Player p) {
        String playerWorld = p.getWorld().getName();
        for(String world : aEventos.getInstance().getConfig().getStringList("Inventory bypass worlds")) {
            if(world.equalsIgnoreCase(playerWorld)) return true;
        }
        return false;
    }

    private void handleJoin(CommandSender sender) {
        if(aEventos.getEventoManager().getEvento() == null) {
            sendConfigMessage(sender, "Messages.No event");
            return;
        }

        Player p = requirePlayer(sender);
        if(p == null) return;

        tryJoin(p, true);
    }

    public static boolean tryJoin(Player p, boolean notify) {
        if(aEventos.getEventoManager().getEvento() == null) {
            if(notify) sendConfigMessage(p, "Messages.No event");
            return false;
        }

        if(!aEventos.getEventoManager().getEvento().isOpen()) {
            if(notify) sendConfigMessage(p, "Messages.Closed");
            return false;
        }

        if(!p.hasPermission(aEventos.getEventoManager().getEvento().getPermission())) {
            if(notify) sendConfigMessage(p, "Messages.Not allowed");
            return false;
        }

        if(aEventos.getEventoManager().getEvento().getPlayers().contains(p)) {
            if(notify) sendConfigMessage(p, "Messages.Already joined");
            return false;
        }

        if(aEventos.getEventoManager().getEvento().getSpectators().contains(p)) {
            if(notify) sendConfigMessage(p, "Messages.Already spectator");
            return false;
        }

        boolean inventoryBypassWorld = isInventoryBypassWorld(p);
        boolean inventoryFull = Utils.isInventoryFull(p);

        if(aEventos.getEventoManager().getEvento().requireEmptyInventory()) {
            if(aEventos.getInstance().getConfig().getBoolean("Save inventory")) {
                InventorySerializer.serialize(p, aEventos.getEventoManager().getEvento().getIdentifier(), false, false);
                inventoryFull = false;
            }else if(inventoryFull && inventoryBypassWorld) {
                aEventos.getEventoManager().getEvento().saveInventoryForRestore(p);
                inventoryFull = false;
            }else if(inventoryFull) {
                if(notify) sendConfigMessage(p, "Messages.Empty inventory");
                return false;
            }
        }

        if(inventoryFull) {
            if(inventoryBypassWorld) {
                aEventos.getEventoManager().getEvento().saveInventoryForRestore(p);
            }else {
                if(notify) sendConfigMessage(p, "Messages.Empty inventory");
                return false;
            }
        }

        aEventos.getEventoManager().getEvento().joinBungeecord(p);
        return true;
    }

    private void handleLeave(CommandSender sender) {
        Player p = requirePlayer(sender);
        if(p == null) return;

        if(aEventos.getEventoManager().getEvento() == null) {
            sendConfigMessage(sender, "Messages.No event");
            return;
        }

        if(!aEventos.getEventoManager().getEvento().getPlayers().contains(p) && !aEventos.getEventoManager().getEvento().getSpectators().contains(p)) {
            sendConfigMessage(sender, "Messages.Not joined");
            return;
        }

        aEventos.getEventoManager().getEvento().leaveBungeecord(p);
    }

    private void handleSpectate(CommandSender sender) {
        Player p = requirePlayer(sender);
        if(p == null) return;

        if(aEventos.getEventoManager().getEvento() == null) {
            sendConfigMessage(sender, "Messages.No event");
            return;
        }

        if(!p.hasPermission("aeventos.spectator")) {
            sendConfigMessage(sender, "Messages.No permission");
            return;
        }

        if(!p.hasPermission(aEventos.getEventoManager().getEvento().getPermission())) {
            sendConfigMessage(sender, "Messages.Not allowed");
            return;
        }

        if(!aEventos.getEventoManager().getEvento().isSpectatorAllowed()) {
            sendConfigMessage(sender, "Messages.No spectator");
            return;
        }

        if(aEventos.getEventoManager().getEvento().getPlayers().contains(p)) {
            sendConfigMessage(sender, "Messages.Already joined");
            return;
        }

        if(aEventos.getEventoManager().getEvento().getSpectators().contains(p)) {
            sendConfigMessage(sender, "Messages.Already spectator");
            return;
        }

        if(Utils.isInventoryFull(p)) {
            if(isInventoryBypassWorld(p)) {
                aEventos.getEventoManager().getEvento().saveSpectatorInventoryForRestore(p);
            }else {
                sendConfigMessage(sender, "Messages.Empty inventory");
                return;
            }
        }

        aEventos.getEventoManager().getEvento().spectateBungeecord(p);
    }

    private void handleStop(CommandSender sender) {
        if(aEventos.getEventoManager().getEvento() == null && aEventos.getEventoChatManager().getEvento() == null) {
            sendConfigMessage(sender, "Messages.No event");
            return;
        }

        YamlConfiguration config;

        if(aEventos.getEventoManager().getEvento() != null) {
            config = aEventos.getEventoManager().getEvento().getConfig();
            aEventos.getEventoManager().getEvento().stop();

            if(aEventos.getInstance().getConfig().getBoolean("Bungeecord.Enabled") && config.getString("Locations.Server") != null){
                BungeecordHook.stopEvento("cancelled");
            }
        }else {
            config = aEventos.getEventoChatManager().getEvento().getConfig();
            aEventos.getEventoChatManager().getEvento().stop();
        }

        EventPlaceholderState.clearCalls();
        GlobalBroadcastPublisher.broadcast(config, "Messages.Cancelled", GlobalBroadcastPublisher.placeholders(
                "@name", config.getString("Evento.Title")));
    }

    private void handleReload(CommandSender sender) {
        aEventos.getInstance().reloadConfig();
        aEventos.updateTags();
        aEventos.getCacheManager().updateCache();
        InventoryManager.reload();

        sendConfigMessage(sender, "Messages.Reloaded");
    }

    private void handleStart(CommandSender sender, String eventName, String rewardText) {
        String eventKey = eventName.toLowerCase(Locale.ROOT);

        if(aEventos.getEventoManager().getEvento() != null || aEventos.getEventoChatManager().getEvento() != null) {
            sendConfigMessage(sender, "Messages.Already happening");
            return;
        }

        if(!EventoConfigFile.exists(eventKey)) {
            sendConfigMessage(sender, "Messages.Invalid event");
            return;
        }

        YamlConfiguration config = EventoConfigFile.get(eventKey);
        double reward = rewardText == null ? -1 : NumberFormatter.parseLetter(rewardText);
        EventoType type = EventoType.getEventoType(config.getString("Evento.Type"));

        if(EventoType.isEventoChat(type)) {
            boolean started = aEventos.getEventoChatManager().startEvento(type, config, reward);
            if(!started) {
                sendConfigMessage(sender, "Messages.Missing dependency", "@dependency", "Vault");
            }
            return;
        }

        boolean started = aEventos.getEventoManager().startEvento(type, config, reward);
        if(!started) {
            sendConfigMessage(sender, "Messages.Not configurated", "@name", eventKey);
        }
    }

    private void handleForceStart(CommandSender sender) {
        if(aEventos.getEventoManager().getEvento() == null) {
            if(aEventos.getEventoChatManager().getEvento() == null) {
                sendConfigMessage(sender, "Messages.No event");
            }else {
                aEventos.getEventoChatManager().getEvento().forceStart();
            }
            return;
        }

        if(!aEventos.getEventoManager().getEvento().isOpen()) {
            sendConfigMessage(sender, "Messages.Closed");
            return;
        }

        aEventos.getEventoManager().getEvento().forceStart();
    }

    private void handleHelp(CommandSender sender) {
        String path = sender.hasPermission("aeventos.admin") ? "Messages.DefaultAdmin" : "Messages.Default";
        for(String s : aEventos.getInstance().getConfig().getStringList(path)) {
            sender.sendMessage(TextColor.parse(s.replace("&", "\u00A7")));
        }
    }

    private void handleOpenEvents(CommandSender sender) {
        Player p = requirePlayer(sender);
        if(p == null) return;

        InventoryManager.openEventoListInventory(p);
    }

    private void handleKick(CommandSender sender, Player target) {
        if(target == null) {
            sendConfigMessage(sender, "Messages.Offline");
            return;
        }

        if(aEventos.getEventoManager().getEvento() == null) {
            if(aEventos.getEventoChatManager().getEvento() == null) {
                sendConfigMessage(sender, "Messages.No event");
                return;
            }

            List<Player> players = aEventos.getEventoChatManager().getEvento().getPlayers();
            if(players == null || !players.contains(target)) {
                sendConfigMessage(sender, "Messages.Player not joined");
                return;
            }

            aEventos.getEventoChatManager().getEvento().leave(target);
            sendConfigMessage(sender, "Messages.Player kicked");
            sendConfigMessage(target, "Messages.Kicked");
            return;
        }

        if(!aEventos.getEventoManager().getEvento().getPlayers().contains(target)) {
            sendConfigMessage(sender, "Messages.Player not joined");
            return;
        }

        aEventos.getEventoManager().getEvento().leave(target);
        sendConfigMessage(sender, "Messages.Player kicked");
        sendConfigMessage(target, "Messages.Kicked");
    }

    private void handleCreateConfig(CommandSender sender, String eventName) {
        String eventKey = eventName.toLowerCase(Locale.ROOT);

        if(!hasDefaultEventResource(eventKey)) {
            sendConfigMessage(sender, "Messages.Invalid event");
            return;
        }

        if(EventoConfigFile.exists(eventKey)) {
            sendConfigMessage(sender, "Messages.Configuration already exists");
            return;
        }

        EventoConfigFile.create(eventKey);
        aEventos.updateTags();

        sendConfigMessage(sender, "Messages.Configuration created", "@file", eventKey + ".yml");
    }

    private void handleSetupRoot(CommandSender sender) {
        Player p = requirePlayer(sender);
        if(p == null) return;

        if(setup.containsKey(p)) {
            showSetupHelp(sender, setup.get(p));
        }else {
            sendConfigMessage(sender, "Messages.Missing arguments", "@args", "setup editar <evento>");
        }
    }

    private void handleSetupEdit(CommandSender sender, String eventName) {
        Player p = requirePlayer(sender);
        if(p == null) return;

        String eventKey = eventName.toLowerCase(Locale.ROOT);
        if(!EventoConfigFile.exists(eventKey)) {
            sendConfigMessage(sender, "Messages.Invalid event");
            return;
        }

        YamlConfiguration config = EventoConfigFile.get(eventKey);
        setup.put(p, config);
        showSetupHelp(sender, config);
    }

    private void handleSetupLocation(CommandSender sender, String path, String pos) {
        Player p = requirePlayer(sender);
        if(p == null) return;

        YamlConfiguration settings = requireSetup(sender, p);
        if(settings == null) return;

        settings.set(path + ".world", p.getLocation().getWorld().getName());
        settings.set(path + ".x", p.getLocation().getX());
        settings.set(path + ".y", p.getLocation().getY());
        settings.set(path + ".z", p.getLocation().getZ());
        settings.set(path + ".Yaw", p.getLocation().getYaw());
        settings.set(path + ".Pitch", p.getLocation().getPitch());
        settings.set(path + ".yaw", p.getLocation().getYaw());
        settings.set(path + ".pitch", p.getLocation().getPitch());

        saveSetup(sender, p, settings);
        sendConfigMessage(sender, "Messages.Saved", "@name", settings.getString("Evento.Title"), "@pos", pos);
    }

    private void handleSetupPositionTool(CommandSender sender) {
        Player p = requirePlayer(sender);
        if(p == null) return;

        YamlConfiguration settings = requireSetup(sender, p);
        if(settings == null) return;

        if(!settings.isSet("Locations.Pos1") && EventoType.getEventoType(settings.getString("Evento.Type")) != EventoType.BATTLE_ROYALE) {
            sendConfigMessage(sender, "Messages.Not needed", "@name", settings.getString("Evento.Title"));
            return;
        }

        ItemStack axe = new ItemStack(Material.STONE_AXE, 1);
        ItemMeta meta = axe.getItemMeta();
        meta.setDisplayName("\u00A76Machado de Posi\u00E7\u00F5es");
        ArrayList<String> lore = new ArrayList<>();
        lore.add("\u00A77* Clique esquerdo para definir a primeira posi\u00E7\u00E3o.");
        lore.add("\u00A77* Clique direito para definir a segunda posi\u00E7\u00E3o.");
        meta.setLore(lore);
        axe.setItemMeta(meta);
        p.getInventory().addItem(axe);

        if(settings.isSet("Locations.Pos3") && EventoType.getEventoType(settings.getString("Evento.Type")) != EventoType.BATTLE_ROYALE) {
            ItemStack hoe = new ItemStack(Material.STONE_HOE, 1);
            ItemMeta meta2 = hoe.getItemMeta();
            meta2.setDisplayName("\u00A76Enxada de Posi\u00E7\u00F5es");
            ArrayList<String> lore2 = new ArrayList<>();
            lore2.add("\u00A77* Clique esquerdo para definir a terceira posi\u00E7\u00E3o.");
            lore2.add("\u00A77* Clique direito para definir a quarta posi\u00E7\u00E3o.");
            meta2.setLore(lore2);
            hoe.setItemMeta(meta2);
            p.getInventory().addItem(hoe);
        }

        sendConfigMessage(sender, "Messages.Give axe", "@name", settings.getString("Evento.Title"));
    }

    private void handleSetupPosition(CommandSender sender, String position) {
        Player p = requirePlayer(sender);
        if(p == null) return;

        YamlConfiguration settings = requireSetup(sender, p);
        if(settings == null) return;

        // Configs antigas do Sumo não têm Pos1/Pos2 no arquivo, mas o duelo precisa delas.
        EventoType type = EventoType.getEventoType(settings.getString("Evento.Type"));
        boolean sumo_position = type == EventoType.SUMO && (position.equals("Pos1") || position.equals("Pos2"));
        if(!settings.isSet("Locations." + position) && type != EventoType.BATTLE_ROYALE && !sumo_position) {
            sendConfigMessage(sender, "Messages.Not needed", "@name", settings.getString("Evento.Title"));
            return;
        }

        settings.set("Locations." + position, "");
        settings.set("Locations." + position + ".world", p.getLocation().getWorld().getName());
        settings.set("Locations." + position + ".x", p.getLocation().getX());
        settings.set("Locations." + position + ".y", p.getLocation().getY());
        settings.set("Locations." + position + ".z", p.getLocation().getZ());
        settings.set("Locations." + position + ".Yaw", p.getLocation().getYaw());
        settings.set("Locations." + position + ".Pitch", p.getLocation().getPitch());

        saveSetup(sender, p, settings);
        sendConfigMessage(sender, "Messages.Saved", "@name", settings.getString("Evento.Title"), "@pos", position + " ");
    }

    private void handleSetupKit(CommandSender sender, String kitType) {
        Player p = requirePlayer(sender);
        if(p == null) return;

        YamlConfiguration settings = requireSetup(sender, p);
        if(settings == null) return;

        if(!settings.isSet("Itens")) {
            sendConfigMessage(sender, "Messages.Not needed kit", "@name", settings.getString("Evento.Title"));
            return;
        }

        if(kitType == null && settings.isSet("Itens.Normal")) {
            sendConfigMessage(sender, "Messages.Multiple kits", "@name", settings.getString("Evento.Title"));
            return;
        }

        if(kitType != null && settings.isSet("Itens.Normal")) {
            if(kitType.equalsIgnoreCase("normal")) {
                saveInventory(p, settings, "Itens.Normal.Armor", "Itens.Normal.Inventory", "Itens.Normal.Offhand");
            }else if(kitType.equalsIgnoreCase("last") || kitType.equalsIgnoreCase("lastfight")) {
                saveInventory(p, settings, "Itens.Last fight.Armor", "Itens.Last fight.Inventory", "Itens.Last fight.Offhand");
            }else {
                sendConfigMessage(sender, "Messages.Unknown argument");
                return;
            }
        }else {
            switch(EventoType.getEventoType(settings.getString("Evento.Type"))) {
                case PAINTBALL: case HUNTER: case NEXUS:
                    break;
                default:
                    saveArmor(p, settings, "Itens");
                    break;
            }

            settings.set("Itens.Inventory", "");
            for(int i = 0; i < 36; i++) {
                if(p.getInventory().getItem(i) == null) continue;
                settings.set("Itens.Inventory." + i + ".a", "shaark");
                XItemStack.serialize(p.getInventory().getItem(i), settings.getConfigurationSection("Itens.Inventory." + i));
                settings.set("Itens.Inventory." + i + ".a", null);
            }
            saveOffhand(p, settings, "Itens.Offhand");
        }

        saveSetup(sender, p, settings);
        sendConfigMessage(sender, "Messages.Saved kit", "@name", settings.getString("Evento.Title"), "@pos", "pos4 ");
    }

    private void handleSetupExit(CommandSender sender) {
        Player p = requirePlayer(sender);
        if(p == null) return;

        YamlConfiguration settings = requireSetup(sender, p);
        if(settings == null) return;

        setup.remove(p);
        sendConfigMessage(sender, "Messages.Exit setup", "@name", settings.getString("Evento.Title"));
    }

    private void handleChatEnter(CommandSender sender) {
        Player p = requireChatPlayer(sender);
        if(p == null) return;

        EventoChat evento = aEventos.getEventoChatManager().getEvento();
        if(evento instanceof Bolao) {
            ((Bolao) evento).enter(p);
        }else if(evento instanceof Sorteio) {
            ((Sorteio) evento).enter(p);
        }else {
            sendConfigMessage(sender, "Messages.Unknown command");
        }
    }

    private void handleChatBet(CommandSender sender, int number) {
        Player p = requireChatPlayer(sender);
        if(p == null) return;

        EventoChat evento = aEventos.getEventoChatManager().getEvento();
        if(evento instanceof Loteria) {
            ((Loteria) evento).bet(p, number);
        }else {
            sendConfigMessage(sender, "Messages.Unknown command");
        }
    }

    private void handleChatVote(CommandSender sender, int alternative) {
        Player p = requireChatPlayer(sender);
        if(p == null) return;

        EventoChat evento = aEventos.getEventoChatManager().getEvento();
        if(evento instanceof Votacao) {
            ((Votacao) evento).vote(p, alternative);
        }else {
            sendConfigMessage(sender, "Messages.Unknown command");
        }
    }

    private void handleChatClick(CommandSender sender, int line, int index) {
        Player p = requireChatPlayer(sender);
        if(p == null) return;

        EventoChat evento = aEventos.getEventoChatManager().getEvento();
        if(evento instanceof FastClick) {
            ((FastClick) evento).click(p, line, index);
        }else {
            sendConfigMessage(sender, "Messages.Unknown command");
        }
    }

    private Player requirePlayer(CommandSender sender) {
        if(!(sender instanceof Player)) {
            sendConfigMessage(sender, "Messages.Console");
            return null;
        }
        return (Player) sender;
    }

    private Player requireChatPlayer(CommandSender sender) {
        if(aEventos.getEventoChatManager().getEvento() == null) {
            sendConfigMessage(sender, "Messages.Unknown command");
            return null;
        }

        Player p = requirePlayer(sender);
        if(p == null) return null;

        if(!p.hasPermission(aEventos.getEventoChatManager().getEvento().getPermission())) {
            sendConfigMessage(sender, "Messages.Not allowed");
            return null;
        }

        return p;
    }

    private YamlConfiguration requireSetup(CommandSender sender, Player p) {
        YamlConfiguration settings = setup.get(p);
        if(settings == null) {
            sendConfigMessage(sender, "Messages.Missing arguments", "@args", "setup editar <evento>");
        }
        return settings;
    }

    private void showSetupHelp(CommandSender sender, YamlConfiguration config) {
        for(String s : aEventos.getInstance().getConfig().getStringList("Messages.Setup")) {
            sender.sendMessage(TextColor.parse(s.replace("&", "\u00A7").replace("@name", config.getString("Evento.Title"))));
        }
    }

    private void saveSetup(CommandSender sender, Player p, YamlConfiguration settings) {
        try {
            EventoConfigFile.save(settings);
            setup.replace(p, settings);
        } catch (IOException e) {
            sendConfigMessage(sender, "Messages.Error", "@name", settings.getString("Evento.Title"), "@pos", "");
            e.printStackTrace();
        }
    }

    private void saveInventory(Player p, YamlConfiguration settings, String armorPath, String inventoryPath, String offhandPath) {
        saveArmor(p, settings, armorPath);
        settings.set(inventoryPath, "");

        for(int i = 0; i < 36; i++) {
            if(p.getInventory().getItem(i) == null) continue;
            settings.set(inventoryPath + "." + i + ".a", "shaark");
            XItemStack.serialize(p.getInventory().getItem(i), settings.getConfigurationSection(inventoryPath + "." + i));
            settings.set(inventoryPath + "." + i + ".a", null);
        }
        saveOffhand(p, settings, offhandPath);
    }

    private void saveArmor(Player p, YamlConfiguration settings, String armorPath) {
        settings.set(armorPath + ".Helmet", "");
        settings.set(armorPath + ".Helmet.a", "shaark");
        settings.set(armorPath + ".Chestplate", "");
        settings.set(armorPath + ".Chestplate.a", "shaark");
        settings.set(armorPath + ".Leggings", "");
        settings.set(armorPath + ".Leggings.a", "shaark");
        settings.set(armorPath + ".Boots", "");
        settings.set(armorPath + ".Boots.a", "shaark");

        if(p.getInventory().getHelmet() != null) XItemStack.serialize(p.getInventory().getHelmet(), settings.getConfigurationSection(armorPath + ".Helmet"));
        if(p.getInventory().getChestplate() != null) XItemStack.serialize(p.getInventory().getChestplate(), settings.getConfigurationSection(armorPath + ".Chestplate"));
        if(p.getInventory().getLeggings() != null) XItemStack.serialize(p.getInventory().getLeggings(), settings.getConfigurationSection(armorPath + ".Leggings"));
        if(p.getInventory().getBoots() != null) XItemStack.serialize(p.getInventory().getBoots(), settings.getConfigurationSection(armorPath + ".Boots"));

        settings.set(armorPath + ".Helmet.a", null);
        settings.set(armorPath + ".Chestplate.a", null);
        settings.set(armorPath + ".Leggings.a", null);
        settings.set(armorPath + ".Boots.a", null);
    }

    private void saveOffhand(Player p, YamlConfiguration settings, String offhandPath) {
        settings.set(offhandPath, null);

        ItemStack offhand = p.getInventory().getItemInOffHand();
        if(offhand == null || offhand.getType() == Material.AIR) return;

        settings.set(offhandPath, "");
        settings.set(offhandPath + ".a", "shaark");
        XItemStack.serialize(offhand, settings.getConfigurationSection(offhandPath));
        settings.set(offhandPath + ".a", null);
    }

    private static void sendConfigMessage(CommandSender sender, String path, String... placeholders) {
        String message = aEventos.getInstance().getConfig().getString(path);
        if(message == null) return;

        for(int i = 0; i + 1 < placeholders.length; i += 2) {
            message = message.replace(placeholders[i], placeholders[i + 1] == null ? "" : placeholders[i + 1]);
        }

        sender.sendMessage(TextColor.parse(message.replace("&", "\u00A7")));
    }

    public static Map<Player, YamlConfiguration> getSetupList() {
        return setup;
    }
}
