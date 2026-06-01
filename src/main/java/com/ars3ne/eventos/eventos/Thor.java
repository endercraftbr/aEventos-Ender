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
import com.ars3ne.eventos.listeners.eventos.ThorListener;
import com.ars3ne.eventos.utils.Cuboid;
import com.ars3ne.eventos.utils.TextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;

public class Thor extends Evento {

    private final YamlConfiguration config;
    private final ThorListener listener = new ThorListener();

    private final int time;
    private final int delay;
    private final Cuboid cuboid;

    private BukkitTask runnable;
    private long lightningStartedAt;
    private final BukkitScheduler scheduler = aEventos.getInstance().getServer().getScheduler();

    public Thor(YamlConfiguration config) {
        super(config);
        this.config = config;
        this.time = config.getInt("Evento.Time");
        this.delay = config.getInt("Evento.Delay");

        World world = aEventos.getInstance().getServer().getWorld(config.getString("Locations.Pos1.world"));
        Location pos1 = new Location(world, config.getDouble("Locations.Pos1.x"), config.getDouble("Locations.Pos1.y"), config.getDouble("Locations.Pos1.z"));
        Location pos2 = new Location(world, config.getDouble("Locations.Pos2.x"), config.getDouble("Locations.Pos2.y"), config.getDouble("Locations.Pos2.z"));
        this.cuboid = new Cuboid(pos1, pos2);
    }

    @Override
    public void start() {

        // Registre o listener do evento
        aEventos.getInstance().getServer().getPluginManager().registerEvents(listener, aEventos.getInstance());
        listener.setEvento();

        // Envie a mensagem para todos os usuários no evento.
        List<String> starting_level = config.getStringList("Messages.Starting");
        for (Player player : getPlayers()) {
            for(String s : starting_level) {
                player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@time", String.valueOf(time)).replace("@name", config.getString("Evento.Title"))));
            }
        }

        for (Player player : getSpectators()) {
            for(String s : starting_level) {
                player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@time", String.valueOf(time)).replace("@name", config.getString("Evento.Title"))));
            }
        }


        // Depois do tempo da config, inicie o evento.
        lightningStartedAt = 0L;
        runnable = scheduler.runTaskTimer(aEventos.getInstance(), () -> {

            if(!isHappening()) {
                runnable.cancel();
                return;
            }

            if(getPlayers().size() > 1) {

                // Invoque raios em locais aleatórios da arena.
                if(lightningStartedAt == 0L) lightningStartedAt = System.currentTimeMillis();
                int elapsed_minutes = (int) ((System.currentTimeMillis() - lightningStartedAt) / 60000L);
                int lightnings_per_round = 1 + elapsed_minutes;

                for(int i = 0; i < lightnings_per_round; i++) {
                    Location location = cuboid.getRandomLocation();
                    location.getWorld().spawnEntity(location, EntityType.LIGHTNING_BOLT);
                }

            }else {
                win();
                runnable.cancel();
            }

        }, time * 20L, delay * 20L);
    }

    public void win() {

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
    public void stop() {
        // Remova o listener do evento e chame a função cancel.
        HandlerList.unregisterAll(listener);
        this.removePlayers();
    }

}
