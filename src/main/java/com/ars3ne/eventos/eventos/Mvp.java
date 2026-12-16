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
import com.ars3ne.eventos.listeners.eventos.MvpListener;
import com.ars3ne.eventos.manager.GlobalBroadcastPublisher;
import com.ars3ne.eventos.utils.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Creature;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class Mvp extends Evento {

    private final YamlConfiguration config;
    private final MvpListener listener = new MvpListener();
    private final List<LivingEntity> active_mobs = new ArrayList<>();
    private final Random random = new Random();

    private final World world;
    private final int min_x, max_x, min_y, max_y, min_z, max_z;
    private final int max_waves, wave_interval;
    private final boolean clear_mob_drops;
    private final boolean defined_items;

    private BukkitTask next_wave_task;
    private int current_wave = 0;
    private boolean ended = false;

    public Mvp(YamlConfiguration config) {
        super(config);
        this.config = config;

        this.world = aEventos.getInstance().getServer().getWorld(config.getString("Locations.Pos1.world"));
        this.min_x = Math.min(config.getInt("Locations.Pos1.x"), config.getInt("Locations.Pos2.x"));
        this.max_x = Math.max(config.getInt("Locations.Pos1.x"), config.getInt("Locations.Pos2.x"));
        this.min_y = Math.min(config.getInt("Locations.Pos1.y"), config.getInt("Locations.Pos2.y"));
        this.max_y = Math.max(config.getInt("Locations.Pos1.y"), config.getInt("Locations.Pos2.y"));
        this.min_z = Math.min(config.getInt("Locations.Pos1.z"), config.getInt("Locations.Pos2.z"));
        this.max_z = Math.max(config.getInt("Locations.Pos1.z"), config.getInt("Locations.Pos2.z"));

        this.max_waves = Math.max(1, config.getInt("Evento.Max waves", 15));
        this.wave_interval = Math.max(1, config.getInt("Evento.Wave interval", 8));
        this.clear_mob_drops = config.getBoolean("Evento.Clear mob drops", true);
        this.defined_items = config.getBoolean("Itens.Enabled");
    }

    @Override
    public void start() {

        if(world == null) {
            broadcast("Messages.No spawn location", "@name", config.getString("Evento.Title"));
            stop();
            return;
        }

        aEventos.getInstance().getServer().getPluginManager().registerEvents(listener, aEventos.getInstance());
        listener.setEvento();

        if(defined_items) {
            for(Player p: getPlayers()) {
                applyConfiguredKit(p, "Itens");
            }
        }

        spawnWave();

    }

    @Override
    public void leave(Player p) {
        super.leave(p);
        checkSurvivorEnd();
    }

    @Override
    public void remove(Player p) {
        super.remove(p);
        checkSurvivorEnd();
    }

    @Override
    public void remove(Player p, boolean leaved) {
        super.remove(p, leaved);
        checkSurvivorEnd();
    }

    @Override
    public void winner(Player p) {

        if(ended) return;
        ended = true;

        cancelNextWaveTask();
        removeActiveMobs();

        broadcast("Messages.Winner", "@winner", p.getName(), "@name", config.getString("Evento.Title"));
        this.setWinner(p);
        this.stop();

        for(String s : config.getStringList("Rewards.Commands")) {
            executeConsoleCommand(p, s.replace("@winner", p.getName()));
        }

    }

    @Override
    public void stop() {

        cancelNextWaveTask();
        HandlerList.unregisterAll(listener);
        removeActiveMobs();
        this.removePlayers();

    }

    @Override
    protected boolean shouldResolveEliminationEnd() {
        return false;
    }

    @Override
    public boolean isElimination() {
        return true;
    }

    public void eliminate(Player p) {

        if(ended) return;

        p.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Eliminated").replace("&", "\u00A7")));
        eliminateToSpectator(p);
        notifyLeave(p);

        PlayerLoseEvent lose = new PlayerLoseEvent(p, getConfig().getString("filename").substring(0, getConfig().getString("filename").length() - 4), getType());
        Bukkit.getPluginManager().callEvent(lose);

        checkSurvivorEnd();

    }

    public boolean isMvpMob(LivingEntity entity) {
        return active_mobs.contains(entity);
    }

    public boolean shouldClearMobDrops() {
        return clear_mob_drops;
    }

    public void handleMobDeath(LivingEntity entity) {

        if(!active_mobs.remove(entity)) return;
        removeInvalidMobs();

        if(active_mobs.isEmpty()) {
            completeWave();
        }

    }

    private void spawnWave() {

        if(ended || !isHappening()) return;

        checkSurvivorEnd();
        if(ended || !isHappening()) return;

        if(current_wave >= max_waves) {
            resolveSurvivorWinners();
            return;
        }

        current_wave++;
        removeInvalidMobs();

        Map<EntityType, Integer> mobs = getWaveMobs(current_wave);
        int spawned = 0;

        for(Map.Entry<EntityType, Integer> entry: mobs.entrySet()) {
            for(int i = 0; i < entry.getValue(); i++) {
                LivingEntity entity = spawnMob(entry.getKey());
                if(entity == null) continue;
                active_mobs.add(entity);
                spawned++;
            }
        }

        if(spawned <= 0) {
            broadcast("Messages.No spawn location", "@name", config.getString("Evento.Title"));
            stop();
            return;
        }

        broadcast("Messages.Wave",
                "@name", config.getString("Evento.Title"),
                "@wave", String.valueOf(current_wave),
                "@maxwaves", String.valueOf(max_waves),
                "@mobs", String.valueOf(spawned));

    }

    private void completeWave() {

        if(ended || !isHappening()) return;

        broadcast("Messages.Wave cleared",
                "@name", config.getString("Evento.Title"),
                "@wave", String.valueOf(current_wave),
                "@maxwaves", String.valueOf(max_waves),
                "@remaining", String.valueOf(Math.max(0, max_waves - current_wave)));

        if(current_wave >= max_waves) {
            resolveSurvivorWinners();
            return;
        }

        scheduleNextWave();

    }

    private void scheduleNextWave() {

        cancelNextWaveTask();
        next_wave_task = Bukkit.getScheduler().runTaskLater(aEventos.getInstance(), this::spawnWave, wave_interval * 20L);

    }

    private void resolveSurvivorWinners() {

        if(ended) return;

        if(getPlayers().isEmpty()) {
            ended = true;
            GlobalBroadcastPublisher.broadcast(config, "Messages.No winner", GlobalBroadcastPublisher.placeholders(
                    "@name", config.getString("Evento.Title")));
            stop();
            return;
        }

        if(getPlayers().size() == 1) {
            winner(getPlayers().get(0));
            return;
        }

        ended = true;
        LinkedHashSet<Player> winners = new LinkedHashSet<>(getPlayers());
        String winner_names = getWinnerNames(winners);

        broadcast("Messages.Winner", "@winner", winner_names, "@name", config.getString("Evento.Title"));
        setWinners(winners);
        stop();

        for(Player p: winners) {
            for(String s: config.getStringList("Rewards.Commands")) {
                executeConsoleCommand(p, s.replace("@winner", p.getName()));
            }
        }

    }

    private void checkSurvivorEnd() {

        if(ended || isOpen() || !isHappening()) return;

        if(getPlayers().size() == 1) {
            winner(getPlayers().get(0));
            return;
        }

        if(getPlayers().isEmpty()) {
            ended = true;
            GlobalBroadcastPublisher.broadcast(config, "Messages.No winner", GlobalBroadcastPublisher.placeholders(
                    "@name", config.getString("Evento.Title")));
            stop();
        }

    }

    private LivingEntity spawnMob(EntityType type) {

        try {
            Entity entity = world.spawnEntity(randomSpawnLocation(), type);
            if(!(entity instanceof LivingEntity)) {
                entity.remove();
                return null;
            }

            LivingEntity living = (LivingEntity) entity;
            living.setRemoveWhenFarAway(false);
            targetRandomPlayer(living);
            return living;
        } catch (IllegalArgumentException ignored) {
            return null;
        }

    }

    private Location randomSpawnLocation() {

        int x = randomBetween(min_x, max_x);
        int y = randomBetween(min_y, max_y);
        int z = randomBetween(min_z, max_z);

        return new Location(world, x + 0.5D, y, z + 0.5D);

    }

    private int randomBetween(int min, int max) {
        if(max <= min) return min;
        return min + random.nextInt((max - min) + 1);
    }

    private void targetRandomPlayer(LivingEntity entity) {

        if(!(entity instanceof Creature)) return;
        if(getPlayers().isEmpty()) return;

        Player target = getPlayers().get(random.nextInt(getPlayers().size()));
        ((Creature) entity).setTarget(target);

    }

    private Map<EntityType, Integer> getWaveMobs(int wave) {

        Map<EntityType, Integer> mobs = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("Waves." + wave);
        if(section == null) return mobs;

        for(String key: section.getKeys(false)) {
            EntityType type = parseEntityType(key);
            if(type == null) continue;

            int amount = section.getInt(key);
            if(amount <= 0) continue;

            mobs.put(type, amount);
        }

        return mobs;

    }

    private EntityType parseEntityType(String raw) {

        if(raw == null) return null;

        try {
            return EntityType.valueOf(raw.toUpperCase(Locale.ROOT).replace("-", "_"));
        } catch (IllegalArgumentException ignored) {
            return null;
        }

    }

    private String getWinnerNames(Iterable<Player> winners) {

        List<String> names = new ArrayList<>();
        for(Player player: winners) {
            names.add(player.getName());
        }

        return String.join(", ", names);

    }

    private void removeInvalidMobs() {

        Iterator<LivingEntity> iterator = active_mobs.iterator();
        while(iterator.hasNext()) {
            LivingEntity entity = iterator.next();
            if(entity == null || entity.isDead() || !entity.isValid()) iterator.remove();
        }

    }

    private void removeActiveMobs() {

        for(LivingEntity entity: new ArrayList<>(active_mobs)) {
            if(entity == null) continue;
            if(!entity.isDead()) entity.remove();
        }

        active_mobs.clear();

    }

    private void cancelNextWaveTask() {
        if(next_wave_task == null) return;
        next_wave_task.cancel();
        next_wave_task = null;
    }

}
