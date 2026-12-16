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

package com.ars3ne.eventos.listeners.eventos;

import com.ars3ne.eventos.aEventos;
import com.ars3ne.eventos.eventos.Nexus;
import com.ars3ne.eventos.utils.TextColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class NexusListener implements Listener {

    private static final long NEXUS_HIT_DELAY_MILLIS = 1000L;
    private static final double NEXUS_HIT_SOUND_DISTANCE_SQUARED = 16 * 16;
    private static final double NEXUS_KNOCKBACK_RADIUS_SQUARED = 1.25D * 1.25D;
    private static final double NEXUS_KNOCKBACK_HEIGHT = 2.0D;
    private static final double NEXUS_KNOCKBACK_STRENGTH = 0.8D;
    private static final double NEXUS_KNOCKBACK_Y = 0.2D;

    Nexus evento;
    private final HashMap<UUID, Long> nexus_hit_delays = new HashMap<>();

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent e) {

        if(e.getEntity() instanceof EnderCrystal) {

            EnderCrystal crystal = (EnderCrystal) e.getEntity();
            if(evento == null) {
                if(!crystal.hasMetadata("Nexus")) return;
                e.setCancelled(true);
                return;
            }

            boolean blue_nexus = isBlueNexus(crystal);
            boolean red_nexus = isRedNexus(crystal);
            if(!blue_nexus && !red_nexus) return;
            e.setCancelled(true);

            // Se o dano foi para um EnderCrystal, então verifique se o mesmo é um nexus.
            Player player = getDamager(e);

            if(player == null) return;
            if(!evento.isPvPEnabled()) return;
            if(!evento.getPlayers().contains(player)) return;

            // Se o nexus possuir o metadata "Blue", significa que é do time Azul.
            if(blue_nexus) {

                // Se um jogador está batendo no nexus do seu time, retorne.
                if(evento.getBlueTeam().containsKey(player)) {
                    List<String> same_hit = evento.getConfig().getStringList("Messages.Same hit");
                    for(String s: same_hit) {
                        player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@name", evento.getConfig().getString("Evento.Title"))));
                    }
                    return;
                }

                if(isNexusHitDelayed(player)) return;
                nexus_hit_delays.put(player.getUniqueId(), System.currentTimeMillis());

                // Dê dano ao nexus.
                int new_health = evento.getBlueNexusHealth() - evento.getNexusDamage();
                playNexusHitSound(player, crystal, evento.getRedTeam().keySet());
                spawnNexusDamageParticles(crystal);

                // Se a vida do nexus for negativa, então dê a vitória para o time adversário.
                if(new_health <= 0) {
                    evento.win("red");
                }else {
                    // Se não, então atualize o nome e a vida do nexus.
                    evento.setBlueNexusHealth(new_health);
                    crystal.customName(TextColor.parse(evento.getNexusName().replace("&", "§").replace("@team_color", "§9").replace("@team_uppercase", evento.getBlueTeamName().toUpperCase()).replace("@team", evento.getBlueTeamName()).replace("@health", String.valueOf(new_health))));
                }

            }else {

                // Se um jogador está batendo no nexus do seu time, retorne.
                if(evento.getRedTeam().containsKey(player)) {
                    List<String> same_hit = evento.getConfig().getStringList("Messages.Same hit");
                    for(String s: same_hit) {
                        player.sendMessage(TextColor.parse(s.replace("&", "§").replace("@name", evento.getConfig().getString("Evento.Title"))));
                    }
                    return;
                }

                if(isNexusHitDelayed(player)) return;
                nexus_hit_delays.put(player.getUniqueId(), System.currentTimeMillis());

                // Dê dano ao nexus.
                int new_health = evento.getRedNexusHealth() - evento.getNexusDamage();
                playNexusHitSound(player, crystal, evento.getBlueTeam().keySet());
                spawnNexusDamageParticles(crystal);

                // Se a vida do nexus for negativa, então dê a vitória para o time adversário.
                if(new_health <= 0) {
                    evento.win("blue");
                }else {
                    // Se não, então atualize o nome e a vida do nexus.
                    evento.setRedNexusHealth(new_health);
                    crystal.customName(TextColor.parse(evento.getNexusName().replace("&", "§").replace("@team_color", "§c").replace("@team_uppercase", evento.getRedTeamName().toUpperCase()).replace("@team", evento.getRedTeamName()).replace("@health", String.valueOf(new_health))));
                }

            }

        }else if((e.getEntity() instanceof Player)) {

            // Se o dano foi para um jogador, faça as verificações necessárias.
            if(evento == null) return;
            Player damaged = (Player) e.getEntity();
            Player damager = getDamager(e);
            if(damager == null) return;

            if(!evento.getPlayers().contains(damaged) || !evento.getPlayers().contains(damager)) return;

            if(evento.getSpectators().contains(damaged) || evento.getSpectators().contains(damager)) {
                e.setCancelled(true);
                return;
            }

            if(evento.getDeadPlayers().contains(damaged) || evento.getDeadPlayers().contains(damager)) {
                e.setCancelled(true);
                return;
            }

            if(evento.getInvinciblePlayers().contains(damaged) || evento.getInvinciblePlayers().contains(damager)) {
                e.setCancelled(true);
                return;
            }

            if(!evento.isPvPEnabled()) {
                e.setCancelled(true);
                return;
            }

            if((evento.getBlueTeam().containsKey(damaged) && evento.getBlueTeam().containsKey(damager))
                    || (evento.getRedTeam().containsKey(damaged) && evento.getRedTeam().containsKey(damager))) {
                e.setCancelled(true);
                return;
            }

            if(((damaged.getHealth() - e.getFinalDamage()) <= 0)) {
                e.setCancelled(true);
                evento.eliminate(damaged);
            }
        }

    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if(evento == null) return;
        if(e.getTo() == null) return;

        Player player = e.getPlayer();
        if(!evento.getPlayers().contains(player)) return;
        if(evento.getSpectators().contains(player)) return;
        if(evento.getDeadPlayers().contains(player)) return;
        if(evento.getInvinciblePlayers().contains(player)) return;

        pushPlayerAwayFromNexus(player, evento.getBlueNexus().getLocation(), e.getTo());
        pushPlayerAwayFromNexus(player, evento.getRedNexus().getLocation(), e.getTo());
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if(evento == null) return;
        if (!evento.getPlayers().contains(e.getPlayer())) return;
        e.setCancelled(true);
    }

    @EventHandler
    public void onPickup(PlayerPickupItemEvent e) {
        if(evento == null) return;
        if (!evento.getPlayers().contains(e.getPlayer())) return;
        e.setCancelled(true);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if(evento == null) return;
        if (!evento.getPlayers().contains((Player) e.getWhoClicked())) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLethalDamage(EntityDamageEvent e) {

        if(evento == null) return;
        if(!(e.getEntity() instanceof Player)) return;

        Player player = (Player) e.getEntity();
        if(!evento.getPlayers().contains(player) || evento.getDeadPlayers().contains(player) || evento.getInvinciblePlayers().contains(player)) return;
        if(player.getHealth() - e.getFinalDamage() > 0) return;

        if(e instanceof EntityDamageByEntityEvent) {
            Player killer = getDamager((EntityDamageByEntityEvent) e);
            if(killer != null && evento.getPlayers().contains(killer)
                    && (evento.getDeadPlayers().contains(killer) || evento.getInvinciblePlayers().contains(killer))) return;
        }

        e.setCancelled(true);
        evento.eliminate(player);

    }

    public void setEvento() {
        evento = (Nexus) aEventos.getEventoManager().getEvento();
    }

    private boolean isNexusHitDelayed(Player player) {
        Long last_hit = nexus_hit_delays.get(player.getUniqueId());
        return last_hit != null && System.currentTimeMillis() - last_hit < NEXUS_HIT_DELAY_MILLIS;
    }

    private void playNexusHitSound(Player hitter, EnderCrystal crystal, Iterable<Player> players) {
        hitter.playSound(hitter.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 1.0F);

        for(Player player: players) {
            if(player.getUniqueId().equals(hitter.getUniqueId())) continue;
            if(!player.getWorld().equals(crystal.getWorld())) continue;
            if(player.getLocation().distanceSquared(crystal.getLocation()) > NEXUS_HIT_SOUND_DISTANCE_SQUARED) continue;
            player.playSound(player.getLocation(), Sound.ENTITY_ALLAY_HURT, 1.0F, 1.0F);
        }
    }

    private void spawnNexusDamageParticles(EnderCrystal crystal) {
        crystal.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, crystal.getLocation().add(0, 1, 0), 12, 0.7, 0.8, 0.7, 0.1);
    }

    private void pushPlayerAwayFromNexus(Player player, Location nexus_location, Location player_location) {
        if(nexus_location == null || player_location == null) return;
        if(nexus_location.getWorld() == null || player_location.getWorld() == null) return;
        if(!nexus_location.getWorld().equals(player_location.getWorld())) return;
        if(Math.abs(player_location.getY() - nexus_location.getY()) > NEXUS_KNOCKBACK_HEIGHT) return;

        double x = player_location.getX() - nexus_location.getX();
        double z = player_location.getZ() - nexus_location.getZ();
        double distance_squared = x * x + z * z;
        if(distance_squared > NEXUS_KNOCKBACK_RADIUS_SQUARED) return;

        Vector knockback = new Vector(x, 0, z);
        if(knockback.lengthSquared() <= 0.0001D) {
            knockback = player.getLocation().getDirection().multiply(-1);
            knockback.setY(0);
        }
        if(knockback.lengthSquared() <= 0.0001D) {
            knockback = new Vector(0, 0, 1);
        }

        knockback.normalize().multiply(NEXUS_KNOCKBACK_STRENGTH);
        knockback.setY(NEXUS_KNOCKBACK_Y);
        player.setVelocity(knockback);
    }

    private Player getDamager(EntityDamageByEntityEvent e) {

        if(e.getDamager() instanceof Player) return (Player) e.getDamager();

        if(e.getDamager() instanceof Projectile) {
            Projectile projectile = (Projectile) e.getDamager();
            if(projectile.getShooter() instanceof Player) return (Player) projectile.getShooter();
        }

        return null;

    }

    private boolean isBlueNexus(EnderCrystal crystal) {
        return crystal.getUniqueId().equals(evento.getBlueNexus().getUniqueId());
    }

    private boolean isRedNexus(EnderCrystal crystal) {
        return crystal.getUniqueId().equals(evento.getRedNexus().getUniqueId());
    }
}
