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
import com.ars3ne.eventos.listeners.eventos.TntRunListener;
import com.ars3ne.eventos.utils.Cuboid;
import com.ars3ne.eventos.utils.TextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

import java.util.ArrayList;
import java.util.List;

public class TntRun extends Evento {

    private final YamlConfiguration config;
    private final TntRunListener listener = new TntRunListener();
    private final Cuboid cuboid;
    private final int delay;
    private final long block_fall_delay;

    private final List<Block> scheduled_blocks = new ArrayList<>();
    private final List<FallingBlock> falling_blocks = new ArrayList<>();
    private boolean can_fall;

    public TntRun(YamlConfiguration config) {
        super(config);

        this.config = config;
        this.delay = config.getInt("Evento.Delay");
        this.block_fall_delay = Math.max(1L, Math.round(config.getDouble("Evento.Block fall delay", 0.4D) * 20L));
        this.can_fall = false;

        World world = aEventos.getInstance().getServer().getWorld(config.getString("Locations.Pos1.world"));
        Location pos1 = new Location(world, config.getDouble("Locations.Pos1.x"), config.getDouble("Locations.Pos1.y"), config.getDouble("Locations.Pos1.z"));
        Location pos2 = new Location(world, config.getDouble("Locations.Pos2.x"), config.getDouble("Locations.Pos2.y"), config.getDouble("Locations.Pos2.z"));
        this.cuboid = new Cuboid(pos1, pos2);

        resetArena();
    }

    @Override
    public void start() {
        aEventos.getInstance().getServer().getPluginManager().registerEvents(listener, aEventos.getInstance());
        listener.setEvento();

        List<String> starting_level = config.getStringList("Messages.Enabling TNT");
        for(Player player : getPlayers()) {
            sendMessageList(player, starting_level, "@time", String.valueOf(delay));
        }

        for(Player player : getSpectators()) {
            sendMessageList(player, starting_level, "@time", String.valueOf(delay));
        }

        aEventos.getInstance().getServer().getScheduler().scheduleSyncDelayedTask(aEventos.getInstance(), () -> {
            if(!isHappening()) return;

            can_fall = true;
            List<String> enabled = config.getStringList("Messages.TNT enabled");
            for(Player player : getPlayers()) {
                sendMessageList(player, enabled);
            }

            for(Player player : getSpectators()) {
                sendMessageList(player, enabled);
            }
        }, delay * 20L);
    }

    @Override
    public void winner(Player p) {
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
        for(FallingBlock falling_block : new ArrayList<>(falling_blocks)) {
            falling_block.setDropItem(false);
            falling_block.remove();
        }

        falling_blocks.clear();
        scheduled_blocks.clear();
        resetArena();

        HandlerList.unregisterAll(listener);
        this.removePlayers();
    }

    @SuppressWarnings("deprecation")
    public void dropBlock(Block block) {
        if(!can_fall) return;
        if(block == null) return;
        if(block.getType() != Material.TNT) return;
        if(!cuboid.isIn(block.getLocation())) return;
        if(scheduled_blocks.contains(block)) return;

        scheduled_blocks.add(block);
        aEventos.getInstance().getServer().getScheduler().runTaskLater(aEventos.getInstance(), () -> {
            if(!isHappening()) return;
            if(block.getType() != Material.TNT) return;

            Location spawn_location = block.getLocation().add(0.5D, 0D, 0.5D);
            FallingBlock falling_block = block.getWorld().spawnFallingBlock(spawn_location, Material.TNT, (byte) 0);
            falling_block.setDropItem(false);
            falling_blocks.add(falling_block);
            block.setType(Material.AIR);
        }, block_fall_delay);
    }

    public boolean isFallingBlock(FallingBlock falling_block) {
        return falling_blocks.contains(falling_block);
    }

    public void removeFallingBlock(FallingBlock falling_block) {
        falling_blocks.remove(falling_block);
    }

    private void resetArena() {
        for(Block block : cuboid.getBlocks()) {
            block.setType(Material.TNT);
        }
    }

    private void sendMessageList(Player player, List<String> messages, String... placeholders) {
        for(String s : messages) {
            String message = s.replace("&", "\u00A7").replace("@name", config.getString("Evento.Title"));
            for(int i = 0; i + 1 < placeholders.length; i += 2) {
                message = message.replace(placeholders[i], placeholders[i + 1]);
            }
            player.sendMessage(TextColor.parse(message));
        }
    }
}
