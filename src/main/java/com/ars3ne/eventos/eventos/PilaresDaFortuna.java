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
import com.ars3ne.eventos.listeners.eventos.PilaresDaFortunaListener;
import com.ars3ne.eventos.utils.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PilaresDaFortuna extends Evento {

    private final YamlConfiguration config;
    private final PilaresDaFortunaListener listener = new PilaresDaFortunaListener();

    private final World world;
    private final int min_x, max_x, base_y, min_z, max_z;
    private final int pillar_height, pillar_spacing, round_interval;
    private final Material pillar_material;
    private final List<Material> item_pool = new ArrayList<>();
    private final Map<Block, BlockState> changed_blocks = new HashMap<>();

    private BukkitTask runnable;
    private boolean ended = false;

    public PilaresDaFortuna(YamlConfiguration config) {
        super(config);
        this.config = config;

        this.world = aEventos.getInstance().getServer().getWorld(config.getString("Locations.Pos1.world"));
        this.min_x = Math.min(config.getInt("Locations.Pos1.x"), config.getInt("Locations.Pos2.x"));
        this.max_x = Math.max(config.getInt("Locations.Pos1.x"), config.getInt("Locations.Pos2.x"));
        this.base_y = Math.min(config.getInt("Locations.Pos1.y"), config.getInt("Locations.Pos2.y"));
        this.min_z = Math.min(config.getInt("Locations.Pos1.z"), config.getInt("Locations.Pos2.z"));
        this.max_z = Math.max(config.getInt("Locations.Pos1.z"), config.getInt("Locations.Pos2.z"));

        this.pillar_height = Math.max(1, config.getInt("Evento.Pillar height", 8));
        this.pillar_spacing = Math.max(1, config.getInt("Evento.Pillar spacing", 6));
        this.round_interval = Math.max(1, config.getInt("Evento.Round interval", 10));
        this.pillar_material = readPillarMaterial();

        loadItemPool();
    }

    @Override
    public void start() {

        List<Location> pillar_locations = calculatePillarLocations(getPlayers().size());
        if(pillar_locations == null) {
            broadcast("Messages.No space", "@name", config.getString("Evento.Title"));
            stop();
            return;
        }

        aEventos.getInstance().getServer().getPluginManager().registerEvents(listener, aEventos.getInstance());
        listener.setEvento();

        generatePillars(pillar_locations);
        teleportPlayers(pillar_locations);
        startRounds();

    }

    @Override
    public void winner(Player p) {

        if(ended) return;
        ended = true;

        broadcast("Messages.Winner", "@winner", p.getName(), "@name", config.getString("Evento.Title"));
        this.setWinner(p);
        this.stop();

        List<String> commands = config.getStringList("Rewards.Commands");
        for(String s : commands) {
            executeConsoleCommand(p, s.replace("@winner", p.getName()));
        }

    }

    @Override
    public void stop() {

        if(runnable != null) {
            runnable.cancel();
            runnable = null;
        }

        HandlerList.unregisterAll(listener);
        this.removePlayers();
        restoreChangedBlocks();

    }

    public void eliminate(Player p) {

        p.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Eliminated").replace("&", "\u00A7")));
        eliminateToSpectator(p);
        notifyLeave(p);
        PlayerLoseEvent lose = new PlayerLoseEvent(p, getConfig().getString("filename").substring(0, getConfig().getString("filename").length() - 4), getType());
        Bukkit.getPluginManager().callEvent(lose);

    }

    public void trackPlacedBlock(Block block, BlockState replaced_state) {
        if(!changed_blocks.containsKey(block)) changed_blocks.put(block, replaced_state);
    }

    public int getEliminationY() {
        return base_y;
    }

    private Material readPillarMaterial() {

        Material material = Material.matchMaterial(config.getString("Evento.Pillar material", "STONE"));
        if(material == null || material == Material.AIR || !material.isBlock()) return Material.STONE;
        return material;

    }

    private void loadItemPool() {

        for(Material material : Material.values()) {
            if(material == Material.AIR) continue;
            if(material.isLegacy()) continue;
            if(!material.isItem()) continue;

            try {
                new ItemStack(material, 1);
                item_pool.add(material);
            } catch (IllegalArgumentException ignored) {
            }
        }

    }

    private List<Location> calculatePillarLocations(int players) {

        if(players <= 0) return Collections.emptyList();

        int columns = (int) Math.ceil(Math.sqrt(players));
        int rows = (int) Math.ceil(players / (double) columns);
        int required_x = (columns - 1) * pillar_spacing;
        int required_z = (rows - 1) * pillar_spacing;

        if(required_x > (max_x - min_x)) return null;
        if(required_z > (max_z - min_z)) return null;

        double start_x = ((min_x + max_x) / 2.0D) - (required_x / 2.0D);
        double start_z = ((min_z + max_z) / 2.0D) - (required_z / 2.0D);
        List<Location> locations = new ArrayList<>();

        for(int i = 0; i < players; i++) {
            int row = i / columns;
            int column = i % columns;
            int x = (int) Math.round(start_x + (column * pillar_spacing));
            int z = (int) Math.round(start_z + (row * pillar_spacing));
            locations.add(new Location(world, x, base_y, z));
        }

        return locations;

    }

    private void generatePillars(List<Location> pillar_locations) {

        for(Location location : pillar_locations) {
            int x = location.getBlockX();
            int z = location.getBlockZ();

            for(int y = base_y + 1; y <= base_y + pillar_height; y++) {
                Block block = world.getBlockAt(x, y, z);
                saveBlockState(block);
                block.setType(pillar_material);
            }
        }

    }

    private void teleportPlayers(List<Location> pillar_locations) {

        float yaw = (float) config.getDouble("Locations.Entrance.yaw", 0.0D);
        float pitch = (float) config.getDouble("Locations.Entrance.pitch", 0.0D);

        for(int i = 0; i < getPlayers().size(); i++) {
            Player player = getPlayers().get(i);
            Location pillar_location = pillar_locations.get(i);
            Location teleport = new Location(world, pillar_location.getBlockX() + 0.5D, base_y + pillar_height + 1.0D, pillar_location.getBlockZ() + 0.5D, yaw, pitch);
            player.teleport(teleport);
        }

    }

    private void startRounds() {

        runnable = aEventos.getInstance().getServer().getScheduler().runTaskTimer(aEventos.getInstance(), () -> {
            if(!isHappening()) {
                if(runnable != null) runnable.cancel();
                return;
            }

            if(getPlayers().size() <= 1) {
                checkEliminationEnd();
                return;
            }

            giveRoundItems();
        }, 0L, round_interval * 20L);

    }

    private void giveRoundItems() {

        if(item_pool.isEmpty()) return;

        List<Player> players = new ArrayList<>(getPlayers());
        List<Material> round_materials = getRoundMaterials(players.size());

        for(int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            Material material = round_materials.get(i);
            player.getInventory().addItem(new ItemStack(material, 1));
            sendRoundMessage(player, material);
        }

    }

    private List<Material> getRoundMaterials(int amount) {

        List<Material> materials = new ArrayList<>();

        while(materials.size() < amount) {
            List<Material> shuffled = new ArrayList<>(item_pool);
            Collections.shuffle(shuffled);

            for(Material material : shuffled) {
                materials.add(material);
                if(materials.size() == amount) break;
            }
        }

        return materials;

    }

    private void sendRoundMessage(Player player, Material material) {

        for(String message : config.getStringList("Messages.Round")) {
            player.sendMessage(TextColor.parse(message
                    .replace("&", "\u00A7")
                    .replace("@name", config.getString("Evento.Title"))
                    .replace("@item", material.name())));
        }

    }

    private void saveBlockState(Block block) {
        if(!changed_blocks.containsKey(block)) changed_blocks.put(block, block.getState());
    }

    private void restoreChangedBlocks() {

        for(BlockState state : changed_blocks.values()) {
            state.update(true, false);
        }
        changed_blocks.clear();

    }

}
