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
import com.ars3ne.eventos.listeners.eventos.BatataQuenteListener;
import com.cryptomorin.xseries.XMaterial;
import com.ars3ne.eventos.utils.TextColor;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;
import java.util.Random;

public class BatataQuente extends Evento {

    private final YamlConfiguration config;
    private final BatataQuenteListener listener = new BatataQuenteListener();
    private final int max_time;
    private int potato_holder_changes = 0;
    private int task = -1;
    private int elapsed_ticks = 0;
    private int next_firework_tick = 0;
    private int last_actionbar_second = -1;
    private int last_warning_second = -1;

    private Player potato_holder;

    public BatataQuente(YamlConfiguration config) {
        super(config);
        this.config = config;
        this.max_time = config.getInt("Evento.Time");
    }

    @Override
    public void start() {
        // Registre o listener do evento
        aEventos.getInstance().getServer().getPluginManager().registerEvents(listener, aEventos.getInstance());
        listener.setEvento();
        startRound();

    }

    @Override
    public void winner(Player p) {

        // Mande a mensagem de vitória.
        List<String> broadcast_messages = this.config.getStringList("Messages.Winner");
        for(String s : broadcast_messages) {
            org.bukkit.Bukkit.broadcast(TextColor.parse(s.replace("&", "§").replace("@winner", p.getName()).replace("@name", config.getString("Evento.Title"))));
        }

        // Adicionar vitória e dar a tag no LegendChat.
        this.setWinner(p);

        // Encerre o evento.
        this.stop();

        // Execute todos os comandos de vitória.
        List<String> commands = this.config.getStringList("Rewards.Commands");
        for(String s : commands) {
            executeConsoleCommand(p, s.replace("@winner", p.getName()));
        }

    }

    @Override
    public void stop() {

        cancelRoundTask();

        // Limpe o inventário de todos os jogadores do evento.
        for(Player p: getPlayers()) {
            p.getInventory().setHelmet(null);
            p.getInventory().clear();
            p.removePotionEffect(PotionEffectType.SPEED);
        }
        potato_holder = null;

        // Remova o listener do evento e chame a função cancel.
        HandlerList.unregisterAll(listener);
        this.removePlayers();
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

        // Se o jogador que saiu for o holder da batata, então pegue outro.
        boolean potato_holder_left = potato_holder == p;
        if(potato_holder_left) {
            clearHolder(p);
            potato_holder = null;
        }

        PlayerLoseEvent lose = new PlayerLoseEvent(p, config.getString("filename").substring(0, config.getString("filename").length() - 4), getType());
        Bukkit.getPluginManager().callEvent(lose);
        this.remove(p);

        if(potato_holder_left && isHappening() && getPlayers().size() > 1) randomHolder();

    }

    private void startRound() {
        if(!isHappening()) return;
        if(getPlayers().isEmpty()) return;

        cancelRoundTask();
        elapsed_ticks = 0;
        next_firework_tick = 0;
        last_actionbar_second = -1;
        last_warning_second = -1;
        randomHolder();
        startRoundTask();
    }

    private void randomHolder() {
        if(getPlayers().isEmpty()) return;

        // Obtenha um usuário aleatório para ser o holder.
        Random random = new Random();
        setHolder(getPlayers().get(random.nextInt(getPlayers().size())), potato_holder_changes);
    }

    public void setHolder(Player p, int current_potato_holder_changes) {

        if(!isHappening()) return;
        if(p == null) return;
        if(!getPlayers().contains(p)) return;

        Player old_holder = potato_holder;
        if(old_holder != null && old_holder != p) old_holder.removePotionEffect(PotionEffectType.SPEED);
        potato_holder = p;

        // Dê a batata para o holder e o equipe com TNT.
        potato_holder.getInventory().setHelmet(new ItemStack(Material.TNT, 1));
        for(int i = 0; i < 9; i++) {
            potato_holder.getInventory().setItem(i, XMaterial.POTATO.parseItem());
        }
        potato_holder.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0));

        // O adicione para o time do batata holder.
        potato_holder_changes++;

        // Mande a mensagem para todos os jogadores.
        List<String> potato_st = config.getStringList("Messages.Potato");
        for (Player player : getPlayers()) {
            for(String s : potato_st) {
                player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@player", potato_holder.getName()).replace("@name", this.config.getString("Evento.Title"))));
            }
        }

        for (Player player : getSpectators()) {
            for(String s : potato_st) {
                player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@player", potato_holder.getName()).replace("@name", this.config.getString("Evento.Title"))));
            }
        }

        potato_holder.sendMessage(TextColor.parse(config.getString("Messages.Potato holder").replace("@time", String.valueOf(getRemainingSeconds())).replace("@name", this.config.getString("Evento.Title")).replace("&", "§")));

    }

    private void startRoundTask() {
        task = Bukkit.getScheduler().scheduleSyncRepeatingTask(aEventos.getInstance(), () -> {
            if(!isHappening()) {
                cancelRoundTask();
                return;
            }

            if(potato_holder == null) return;

            if(elapsed_ticks >= max_time * 20) {
                explodePotatoHolder();
                return;
            }

            int remaining_seconds = getRemainingSeconds();
            if(remaining_seconds != last_actionbar_second) {
                sendActionBar(remaining_seconds);
                sendHolderWarning(remaining_seconds);
                last_actionbar_second = remaining_seconds;
            }

            if(elapsed_ticks >= next_firework_tick) {
                spawnFirework();
                next_firework_tick = elapsed_ticks + getFireworkIntervalTicks();
            }

            elapsed_ticks++;
        }, 0L, 1L);
    }

    private void explodePotatoHolder() {
        Player eliminated = potato_holder;
        if(eliminated == null) return;
        if(!getPlayers().contains(eliminated)) return;

        clearHolder(eliminated);

        eliminated.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Eliminated").replace("&", "§")));
        eliminateToSpectator(eliminated);

        PlayerLoseEvent lose = new PlayerLoseEvent(eliminated, config.getString("filename").substring(0, config.getString("filename").length() - 4), getType());
        Bukkit.getPluginManager().callEvent(lose);

        potato_holder = null;

        if(isHappening() && getPlayers().size() > 1) startRound();
    }

    private void cancelRoundTask() {
        if(task == -1) return;

        Bukkit.getScheduler().cancelTask(task);
        task = -1;
    }

    private void clearHolder(Player player) {
        if(player == null) return;

        player.getInventory().clear();
        player.getInventory().setHelmet(null);
        player.removePotionEffect(PotionEffectType.SPEED);
    }

    private void spawnFirework() {
        if(potato_holder == null) return;

        Location loc = potato_holder.getLocation();
        Firework firework = potato_holder.getWorld().spawn(loc, Firework.class);
        FireworkMeta data = firework.getFireworkMeta();
        data.addEffects(FireworkEffect.builder().withColor(Color.RED).with(FireworkEffect.Type.BALL).build());
        data.setPower(2);
        firework.setFireworkMeta(data);
    }

    private void sendActionBar(int remaining_seconds) {
        for(Player player : getPlayers()) {
            player.sendActionBar(TextColor.parse(config.getString("Messages.Potato explode").replace("&", "§").replace("@time", String.valueOf(remaining_seconds)).replace("@name", config.getString("Evento.Title"))));
        }
    }

    private void sendHolderWarning(int remaining_seconds) {
        if(potato_holder == null) return;
        if(remaining_seconds > 5) return;
        if(remaining_seconds <= 0) return;
        if(remaining_seconds == last_warning_second) return;

        potato_holder.sendMessage(TextColor.parse(config.getString("Messages.Potato explode").replace("&", "§").replace("@time", String.valueOf(remaining_seconds)).replace("@name", config.getString("Evento.Title"))));
        last_warning_second = remaining_seconds;
    }

    private int getFireworkIntervalTicks() {
        int total_ticks = Math.max(1, max_time * 20);
        double progress = Math.min(1.0D, (double) elapsed_ticks / total_ticks);
        return Math.max(6, (int) Math.round(20 - (14 * progress)));
    }

    private int getRemainingSeconds() {
        int remaining_ticks = Math.max(0, (max_time * 20) - elapsed_ticks);
        return (remaining_ticks + 19) / 20;
    }

    public Player getPotatoHolder() {
        return potato_holder;
    }
    public int getPotatoHolderChanges() { return potato_holder_changes; }

}
