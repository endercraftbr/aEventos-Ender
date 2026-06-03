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

package com.ars3ne.eventos.eventos;

import com.ars3ne.eventos.aEventos;
import com.ars3ne.eventos.api.Evento;
import com.ars3ne.eventos.api.events.PlayerLoseEvent;
import com.ars3ne.eventos.hooks.clans.ClanEventSession;
import com.ars3ne.eventos.hooks.clans.ClanHooks;
import com.ars3ne.eventos.listeners.eventos.PaintballListener;
import com.ars3ne.eventos.utils.TextColor;
import com.cryptomorin.xseries.XMaterial;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SuppressWarnings("deprecation")
public class Paintball extends Evento {

    private static final int SNOWBALL_SLOT = 0;
    private static final int SNOWBALL_AMOUNT = 16;

    private final YamlConfiguration config;
    private final PaintballListener listener = new PaintballListener();

    private final Location blue, red;

    private final List<Player> blue_team = new ArrayList<>();
    private final List<Player> red_team = new ArrayList<>();
    private final int time;
    private final String blue_name;
    private final String red_name;
    private boolean pvp_enabled, team_selected = false;
    private final Map<Block, BlockState> painted_blocks = new HashMap<>();

    private final ClanEventSession clan_session = ClanHooks.createSession();

    public Paintball(YamlConfiguration config) {
        super(config);
        this.config = config;
        this.blue_name = config.getString("Evento.Blue");
        this.red_name = config.getString("Evento.Red");
        this.time = config.getInt("Evento.Time");

        World world = aEventos.getInstance().getServer().getWorld(config.getString("Locations.Pos1.world"));
        this.blue = new Location(world, config.getDouble("Locations.Pos1.x"), config.getDouble("Locations.Pos1.y"), config.getDouble("Locations.Pos1.z"), config.getLong("Locations.Pos1.Yaw"), config.getLong("Locations.Pos1.Pitch"));
        this.red = new Location(world, config.getDouble("Locations.Pos2.x"), config.getDouble("Locations.Pos2.y"), config.getDouble("Locations.Pos2.z"), config.getLong("Locations.Pos2.Yaw"), config.getLong("Locations.Pos2.Pitch"));

    }

    @Override
    public void start() {

        // Registre o listener do evento
        aEventos.getInstance().getServer().getPluginManager().registerEvents(listener, aEventos.getInstance());
        listener.setEvento();

        // Adicione os jogadores á times aleatórios.
        Collections.shuffle(getPlayers());
        for(int i = 0; i < getPlayers().size(); i++) {
            Player p = getPlayers().get(i);
            if(i % 2 == 0) blue_team.add(p);
            else red_team.add(p);
        }

        team_selected = true;

        List<String> team_st = config.getStringList("Messages.Team");

        // De itens aos jogadores.
        for(Player p: getPlayers()) {

            if(blue_team.contains(p)) {
                for(String s: team_st) {
                    p.sendMessage(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title")).replace("@team", "§9" + blue_name).replace("@time", String.valueOf(time))));
                }
                ItemStack helmet = new ItemStack(Material.LEATHER_HELMET, 1);
                LeatherArmorMeta bl = (LeatherArmorMeta) helmet.getItemMeta();
                bl.setColor(Color.BLUE);
                helmet.setItemMeta(bl);
                ItemStack chestplate = new ItemStack(Material.LEATHER_CHESTPLATE, 1);
                LeatherArmorMeta ch = (LeatherArmorMeta) chestplate.getItemMeta();
                ch.setColor(Color.BLUE);
                chestplate.setItemMeta(ch);
                ItemStack leggings = new ItemStack(Material.LEATHER_LEGGINGS, 1);
                LeatherArmorMeta lg = (LeatherArmorMeta) leggings.getItemMeta();
                lg.setColor(Color.BLUE);
                leggings.setItemMeta(ch);
                ItemStack boots = new ItemStack(Material.LEATHER_BOOTS, 1);
                LeatherArmorMeta bo = (LeatherArmorMeta) boots.getItemMeta();
                bo.setColor(Color.BLUE);
                boots.setItemMeta(ch);
                p.getInventory().setHelmet(helmet);
                p.getInventory().setChestplate(chestplate);
                p.getInventory().setLeggings(leggings);
                p.getInventory().setBoots(boots);

                p.teleport(blue);
            }

            if(red_team.contains(p)) {
                for(String s: team_st) {
                    p.sendMessage(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title")).replace("@team", "§c" + red_name).replace("@time", String.valueOf(time))));
                }
                ItemStack helmet = new ItemStack(Material.LEATHER_HELMET, 1);
                LeatherArmorMeta bl = (LeatherArmorMeta) helmet.getItemMeta();
                bl.setColor(Color.RED);
                helmet.setItemMeta(bl);
                ItemStack chestplate = new ItemStack(Material.LEATHER_CHESTPLATE, 1);
                LeatherArmorMeta ch = (LeatherArmorMeta) chestplate.getItemMeta();
                ch.setColor(Color.RED);
                chestplate.setItemMeta(ch);
                ItemStack leggings = new ItemStack(Material.LEATHER_LEGGINGS, 1);
                LeatherArmorMeta lg = (LeatherArmorMeta) leggings.getItemMeta();
                lg.setColor(Color.RED);
                leggings.setItemMeta(ch);
                ItemStack boots = new ItemStack(Material.LEATHER_BOOTS, 1);
                LeatherArmorMeta bo = (LeatherArmorMeta) boots.getItemMeta();
                bo.setColor(Color.RED);
                boots.setItemMeta(ch);
                p.getInventory().setHelmet(helmet);
                p.getInventory().setChestplate(chestplate);
                p.getInventory().setLeggings(leggings);
                p.getInventory().setBoots(boots);

                p.teleport(red);
            }

            replenishSnowballs(p);

        }

        // Se o servidor tiver SimpleClans, então ative o friendly fire.
        clan_session.trackAll(getPlayers(), true);

        // Depois do tempo especificado na config, ative o PvP.
        aEventos.getInstance().getServer().getScheduler().scheduleSyncDelayedTask(aEventos.getInstance(), () -> {
            if(!isHappening()) return;
            this.pvp_enabled = true;
            // Mande a mensagem de que o PvP está ativado.
            List<String> enabled_st = config.getStringList("Messages.Enabled");
            for (Player player : getPlayers()) {
                for(String s : enabled_st) {
                    player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title"))));
                }
            }
            for (Player player : getSpectators()) {
                for(String s : enabled_st) {
                    player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title"))));
                }
            }
        }, time * 20L);

    }

    public void win() {

        if(!team_selected) return;

        List<String> winners = new ArrayList<>();

        // Adicionar vitória e dar a tag no LegendChat.
        this.setWinners();

        // Encerre o evento.
        this.stop();

        // Obtenha todos os jogadores restantes e os entregue as recompensas.
        for(Player p: getPlayers()) {
            // Execute os comandos de vitória
            List<String> commands = this.config.getStringList("Rewards.Commands");
            for(String s : commands) {
                executeConsoleCommand(p, s.replace("@winner", p.getName()));
            }

            // Adicione o nome á lista de vencedores.
            winners.add(p.getName());
        }

        // Mande a mensagem de vitória para o servidor.
        List<String> broadcast_messages = this.config.getStringList("Messages.Winner");
        for(String s : broadcast_messages) {
            org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@winner", String.join(", ", winners)).replace("@name", config.getString("Evento.Title"))));
        }

    }

    @Override
    public void leave(Player p) {

        if(getPlayers().contains(p)) {
            for (Player player : getPlayers()) {
                player.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Leave").replace("&", "§").replace("@player", p.getName())));
            }
            for (Player player : getSpectators()) {
                player.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Leave").replace("&", "§").replace("@player", p.getName())));
            }
        }

        // Desative o friendly-fire do jogador.
        clan_session.remove(p);

        eliminate(p);
        this.remove(p);
    }

    @Override
    public void stop() {

        restorePaintedBlocks();

        // Remova a armadura dos jogadores.
        for(Player p: getPlayers()) {
            p.getInventory().setHelmet(null);
            p.getInventory().setChestplate(null);
            p.getInventory().setLeggings(null);
            p.getInventory().setBoots(null);
        }

        // Desative o friendly-fire dos jogadores.
        clan_session.clear();

        // Remova o listener do evento e chame a função cancel.
        HandlerList.unregisterAll(listener);
        this.removePlayers();
    }

    public void eliminate(Player p) {

        List<String> eliminated_st = config.getStringList("Messages.Eliminated");

        if(blue_team.contains(p)) {

            blue_team.remove(p);

            for (Player player : getPlayers()) {
                for(String s: eliminated_st) {
                    player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title")).replace("@player", "§9" + p.getName()).replace("@remeaning", "§9" + blue_team.size()).replace("@team", "§9" + blue_name)));
                }
            }
            for (Player player : getSpectators()) {
                for(String s: eliminated_st) {
                    player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title")).replace("@player", "§9" + p.getName()).replace("@remeaning", "§9" + blue_team.size()).replace("@team", "§9" + blue_name)));
                }
            }
        }

        if(red_team.contains(p)) {

            red_team.remove(p);

            for (Player player : getPlayers()) {
                for(String s: eliminated_st) {
                    player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title")).replace("@player", "§c" + p.getName()).replace("@remeaning", "§c" + red_team.size()).replace("@team", "§c" + red_name)));
                }
            }
            for (Player player : getSpectators()) {
                for(String s: eliminated_st) {
                    player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@name", config.getString("Evento.Title")).replace("@player", "§c" + p.getName()).replace("@remeaning", "§c" + red_team.size()).replace("@team", "§c" + red_name)));
                }
            }
        }

        p.getInventory().setHelmet(null);
        p.getInventory().setChestplate(null);
        p.getInventory().setLeggings(null);
        p.getInventory().setBoots(null);

        PlayerLoseEvent lose = new PlayerLoseEvent(p, config.getString("filename").substring(0, config.getString("filename").length() - 4), getType());
        Bukkit.getPluginManager().callEvent(lose);
        clan_session.remove(p);
        this.eliminateToSpectator(p);

        if(team_selected && blue_team.size() == 0 || red_team.size() == 0) {
            win();
        }

    }
    public List<Player> getBlueTeam() {
        return this.blue_team;
    }

    public List<Player> getRedTeam() {
        return this.red_team;
    }

    public boolean isPvPEnabled() { return this.pvp_enabled; }

    public void replenishSnowballs(Player p) {
        p.getInventory().setItem(SNOWBALL_SLOT, new ItemStack(Material.SNOWBALL, SNOWBALL_AMOUNT));
    }

    public void paint(Player player, Block block, BlockFace face) {

        if(block == null) return;
        if(!getPlayers().contains(player)) return;

        XMaterial wool = null;
        if(blue_team.contains(player)) wool = XMaterial.BLUE_WOOL;
        if(red_team.contains(player)) wool = XMaterial.RED_WOOL;
        if(wool == null) return;

        if(face == BlockFace.EAST || face == BlockFace.WEST) {
            for(int y = -1; y <= 1; y++) {
                for(int z = -1; z <= 1; z++) {
                    paintBlock(block.getRelative(0, y, z), wool);
                }
            }
            return;
        }

        if(face == BlockFace.NORTH || face == BlockFace.SOUTH) {
            for(int x = -1; x <= 1; x++) {
                for(int y = -1; y <= 1; y++) {
                    paintBlock(block.getRelative(x, y, 0), wool);
                }
            }
            return;
        }

        for(int x = -1; x <= 1; x++) {
            for(int z = -1; z <= 1; z++) {
                paintBlock(block.getRelative(x, 0, z), wool);
            }
        }

    }

    private void paintBlock(Block block, XMaterial wool) {

        if(block.getType().isAir()) return;
        if(!block.getType().isSolid()) return;

        if(!painted_blocks.containsKey(block)) {
            painted_blocks.put(block, block.getState());
        }

        block.setType(wool.parseMaterial());

    }

    private void restorePaintedBlocks() {

        for(BlockState state: painted_blocks.values()) {
            state.update(true, false);
        }
        painted_blocks.clear();

    }

}
