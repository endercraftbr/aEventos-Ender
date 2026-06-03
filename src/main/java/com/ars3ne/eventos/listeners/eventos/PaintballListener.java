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
import com.ars3ne.eventos.eventos.Paintball;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;

public class PaintballListener implements Listener {

    private static final double SNOWBALL_DAMAGE = 2.0;

    Paintball evento;

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent e) {

        if(evento == null) return;
        if(!(e.getEntity() instanceof Player)) return;
        if(!(e.getDamager() instanceof Snowball)) return;

        Player p = (Player) e.getEntity();
        Snowball snowball = (Snowball) e.getDamager();

        if(!(snowball.getShooter() instanceof Player)) return;

        Player shooter = (Player) snowball.getShooter();

        if(!evento.getPlayers().contains(p) || !evento.getPlayers().contains(shooter)) return;

        e.setCancelled(true);

        if(!evento.isPvPEnabled()) {
            return;
        }

        if((evento.getBlueTeam().contains(p) && evento.getBlueTeam().contains(shooter))
                || (evento.getRedTeam().contains(p) && evento.getRedTeam().contains(shooter))) {
            return;
        }

        p.playHurtAnimation(p.getLocation().getYaw());

        if((p.getHealth() - SNOWBALL_DAMAGE) <= 0) {
            evento.eliminate(p);
            return;
        }

        p.setHealth(p.getHealth() - SNOWBALL_DAMAGE);

    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent e) {

        if(evento == null) return;
        if(!(e.getEntity() instanceof Snowball)) return;
        if(!(e.getEntity().getShooter() instanceof Player)) return;

        Player shooter = (Player) e.getEntity().getShooter();
        if(!evento.getPlayers().contains(shooter)) return;

        Bukkit.getScheduler().runTask(aEventos.getInstance(), () -> {
            if(evento == null) return;
            if(!evento.getPlayers().contains(shooter)) return;
            evento.replenishSnowballs(shooter);
        });

    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent e) {

        if(evento == null) return;
        if(!(e.getEntity() instanceof Snowball)) return;
        if(!(e.getEntity().getShooter() instanceof Player)) return;
        if(e.getHitBlock() == null) return;

        Player shooter = (Player) e.getEntity().getShooter();
        if(!evento.getPlayers().contains(shooter)) return;

        evento.paint(shooter, e.getHitBlock(), e.getHitBlockFace());

    }

    @EventHandler
    public void onRegainHealth(EntityRegainHealthEvent e) {

        if(evento == null) return;
        if(!(e.getEntity() instanceof Player)) return;
        if(!evento.getPlayers().contains((Player) e.getEntity())) return;

        e.setCancelled(true);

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
        if(!(e.getWhoClicked() instanceof Player)) return;
        if (!evento.getPlayers().contains((Player) e.getWhoClicked())) return;
        e.setCancelled(true);
    }

    public void setEvento() {
        evento = (Paintball) aEventos.getEventoManager().getEvento();
    }
}
