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
import com.ars3ne.eventos.listeners.eventos.SumoListener;
import com.ars3ne.eventos.utils.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class Sumo extends Evento {

    private final YamlConfiguration config;
    private final SumoListener listener = new SumoListener();

    private final ClanEventSession clan_session = ClanHooks.createSession();

    // Os dois jogadores do duelo atual (null entre os duelos).
    private Player fighter1, fighter2;
    private boolean fight_happening = false;
    private int round = 0;
    private int task;

    public Sumo(YamlConfiguration config) {

        super(config);
        this.config = config;

    }

    @Override
    public void start() {

        // Registre o listener do evento
        aEventos.getInstance().getServer().getPluginManager().registerEvents(listener, aEventos.getInstance());
        listener.setEvento();

        // Se o servidor tiver SimpleClans, então ative o friendly fire.
        clan_session.trackAll(getPlayers(), true);

        // Chame um novo duelo sempre que não houver um acontecendo.
        task = Bukkit.getScheduler().scheduleSyncRepeatingTask(aEventos.getInstance(), () -> {
            if(!isHappening()) {
                Bukkit.getScheduler().cancelTask(task);
                return;
            }
            if(!fight_happening && getPlayers().size() >= 2) nextFight();
        }, 20L, 20L);

    }

    private void nextFight() {

        fight_happening = true;
        int interval = config.getInt("Evento.Time", 5);
        announce("Messages.Next fight", Collections.singletonList(" &8» &7Iniciando próxima luta em &f@time &7segundos."), "@time", String.valueOf(interval));

        Bukkit.getScheduler().scheduleSyncDelayedTask(aEventos.getInstance(), () -> {

            if(!isHappening()) return;
            if(getPlayers().size() < 2) {
                fight_happening = false;
                return;
            }

            // Sorteie dois jogadores diferentes.
            List<Player> drawn = new ArrayList<>(getPlayers());
            Collections.shuffle(drawn);
            fighter1 = drawn.get(0);
            fighter2 = drawn.get(1);
            int current_round = ++round;

            announce("Messages.Fight", Arrays.asList("", " &8» &f@player1 &dVS &f@player2&d!", ""),
                    "@player1", fighter1.getName(), "@player2", fighter2.getName());

            prepare(fighter1, location("Locations.Pos1"));
            prepare(fighter2, location("Locations.Pos2"));

            // Se o duelo passar do tempo limite, é um empate.
            Bukkit.getScheduler().scheduleSyncDelayedTask(aEventos.getInstance(), () -> {
                if(!isHappening() || current_round != round || fighter1 == null) return;
                draw();
            }, config.getInt("Evento.Fight time", 90) * 20L);

        }, interval * 20L);

    }

    private void prepare(Player p, Location location) {
        giveKit(p);
        p.setHealth(p.getMaxHealth());
        p.setFoodLevel(20);
        p.teleport(location, PlayerTeleportEvent.TeleportCause.PLUGIN);
    }

    private void giveKit(Player p) {

        // Sem a seção "Itens" na config, entregue o graveto com repulsão padrão.
        if(config.getConfigurationSection("Itens") == null) {
            ItemStack stick = new ItemStack(Material.STICK);
            stick.addUnsafeEnchantment(Enchantment.KNOCKBACK, 2);
            p.getInventory().setItem(0, stick);
            p.getInventory().setHeldItemSlot(0);
            return;
        }

        if(config.getBoolean("Itens.Enabled")) {
            applyConfiguredKit(p, "Itens");
            p.getInventory().setHeldItemSlot(0);
        }

    }

    // Devolva o jogador para a área de espera.
    private void sendBack(Player p) {
        clearInventoryAndEquipment(p);
        p.setHealth(p.getMaxHealth());
        p.setFoodLevel(20);
        p.teleport(location("Locations.Entrance"), PlayerTeleportEvent.TeleportCause.PLUGIN);
    }

    private void draw() {
        Player a = fighter1, b = fighter2;
        fighter1 = null;
        fighter2 = null;
        announce("Messages.Fight no winner", Collections.singletonList(" &8» &cEmpate!"));
        sendBack(a);
        sendBack(b);
        fight_happening = false;
    }

    public void setFightLoser(Player loser, boolean spectator) {

        if(!isFighter(loser)) return;

        Player winner = loser == fighter1 ? fighter2 : fighter1;
        fighter1 = null;
        fighter2 = null;

        announce("Messages.Fight winner", Collections.singletonList(" &8» &f@winner &avenceu a luta!"), "@winner", winner.getName());
        clearInventoryAndEquipment(loser);
        sendBack(winner);

        loser.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Eliminated").replace("&", "§")));
        clan_session.remove(loser);

        PlayerLoseEvent lose = new PlayerLoseEvent(loser, config.getString("filename").substring(0, config.getString("filename").length() - 4), getType());
        Bukkit.getPluginManager().callEvent(lose);

        fight_happening = false;

        // Por último, pois pode encerrar o evento.
        if(spectator) {
            eliminateToSpectator(loser);
            notifyLeave(loser);
        }else {
            remove(loser);
        }

    }

    private Location location(String path) {
        World world = Bukkit.getWorld(config.getString(path + ".world"));
        return new Location(world, config.getDouble(path + ".x"), config.getDouble(path + ".y"), config.getDouble(path + ".z"),
                (float) config.getDouble(path + ".Yaw", config.getDouble(path + ".yaw")),
                (float) config.getDouble(path + ".Pitch", config.getDouble(path + ".pitch")));
    }

    private void announce(String path, List<String> fallback, String... placeholders) {
        List<String> lines = config.isSet(path) ? config.getStringList(path) : fallback;
        List<Player> receivers = new ArrayList<>(getPlayers());
        receivers.addAll(getSpectators());
        for(String line : lines) {
            for(int i = 0; i < placeholders.length; i += 2) line = line.replace(placeholders[i], placeholders[i + 1]);
            line = line.replace("@name", config.getString("Evento.Title"));
            for(Player player : receivers) player.sendMessage(TextColor.parse(line.replace("&", "§")));
        }
    }

    public boolean isFighter(Player p) {
        return fighter1 != null && (p == fighter1 || p == fighter2);
    }

    @Override
    public void leave(Player p) {
        if(!getPlayers().contains(p)) {
            this.remove(p);
            return;
        }

        List<Player> receivers = new ArrayList<>(getPlayers());
        receivers.addAll(getSpectators());
        for (Player player : receivers) {
            player.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Leave").replace("&", "§").replace("@player", p.getName())));
        }

        // Se saiu um dos lutadores, o outro vence o duelo.
        if(isFighter(p)) {
            setFightLoser(p, false);
            return;
        }

        clan_session.remove(p);
        clearInventoryAndEquipment(p);

        PlayerLoseEvent lose = new PlayerLoseEvent(p, config.getString("filename").substring(0, config.getString("filename").length() - 4), getType());
        Bukkit.getPluginManager().callEvent(lose);

        this.remove(p);
    }

    @Override
    public void winner(Player p) {

        // Mande a mensagem de vitória.
        broadcast("Messages.Winner", "@winner", p.getName(), "@name", getConfig().getString("Evento.Title"));

        // Adicionar vitória e dar a tag no LegendChat.
        this.setWinner(p);

        // Encerre o evento.
        this.stop();

        // Execute todos os comandos de vitória.
        List<String> commands = config.getStringList("Rewards.Commands");
        for(String s : commands) {
            executeConsoleCommand(p, s.replace("@winner", p.getName()));
        }

    }

    @Override
    public void stop() {

        // Desative o friendly-fire dos jogadores.
        clan_session.clear();

        // Limpe o inventário dos jogadores.
        fighter1 = null;
        fighter2 = null;
        for(Player p: getPlayers()) {
            clearInventoryAndEquipment(p);
        }

        // Remova o listener do evento e chame a função cancel.
        HandlerList.unregisterAll(listener);
        this.removePlayers();

    }

}
