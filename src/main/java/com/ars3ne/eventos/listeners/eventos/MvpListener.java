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
import com.ars3ne.eventos.eventos.Mvp;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.projectiles.ProjectileSource;

public class MvpListener implements Listener {

    private Mvp evento;

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamageByEntity(EntityDamageByEntityEvent e) {

        if(evento == null) return;

        if(e.getEntity() instanceof Player) {
            Player damaged = (Player) e.getEntity();
            if(evento.getPlayers().contains(damaged)) {
                Player damager = getDamager(e);
                LivingEntity living_damager = getLivingDamager(e);

                if(damager != null && evento.getPlayers().contains(damager)) {
                    e.setCancelled(true);
                    return;
                }

                if(living_damager != null && !evento.isMvpMob(living_damager)) {
                    e.setCancelled(true);
                }
            }
        }

        if(e.getEntity() instanceof LivingEntity) {
            LivingEntity damaged = (LivingEntity) e.getEntity();
            if(evento.isMvpMob(damaged)) {
                Player damager = getDamager(e);
                if(damager == null || !evento.getPlayers().contains(damager)) {
                    e.setCancelled(true);
                }
            }
        }

    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onMobDamage(EntityDamageEvent e) {

        if(evento == null) return;
        if(e instanceof EntityDamageByEntityEvent) return;
        if(!(e.getEntity() instanceof LivingEntity)) return;

        LivingEntity entity = (LivingEntity) e.getEntity();
        if(!evento.isMvpMob(entity)) return;

        e.setCancelled(true);

    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLethalDamage(EntityDamageEvent e) {

        if(evento == null) return;
        if(!(e.getEntity() instanceof Player)) return;

        Player player = (Player) e.getEntity();
        if(!evento.getPlayers().contains(player)) return;
        if(player.getHealth() - e.getFinalDamage() > 0) return;

        e.setCancelled(true);
        evento.eliminate(player);

    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {

        if(evento == null) return;
        if(!evento.isMvpMob(e.getEntity())) return;

        if(evento.shouldClearMobDrops()) {
            e.getDrops().clear();
            e.setDroppedExp(0);
        }

        evento.handleMobDeath(e.getEntity());

    }

    @EventHandler
    public void onTarget(EntityTargetLivingEntityEvent e) {

        if(evento == null) return;
        if(!(e.getEntity() instanceof LivingEntity)) return;
        if(!evento.isMvpMob((LivingEntity) e.getEntity())) return;
        if(!(e.getTarget() instanceof Player)) return;

        Player target = (Player) e.getTarget();
        if(!evento.getPlayers().contains(target)) {
            e.setCancelled(true);
            e.setTarget(null);
        }

    }

    public void setEvento() {
        evento = (Mvp) aEventos.getEventoManager().getEvento();
    }

    private Player getDamager(EntityDamageByEntityEvent e) {

        if(e.getDamager() instanceof Player) return (Player) e.getDamager();

        if(e.getDamager() instanceof Projectile) {
            Projectile projectile = (Projectile) e.getDamager();
            ProjectileSource shooter = projectile.getShooter();
            if(shooter instanceof Player) return (Player) shooter;
        }

        return null;

    }

    private LivingEntity getLivingDamager(EntityDamageByEntityEvent e) {

        if(e.getDamager() instanceof LivingEntity) return (LivingEntity) e.getDamager();

        if(e.getDamager() instanceof Projectile) {
            Projectile projectile = (Projectile) e.getDamager();
            ProjectileSource shooter = projectile.getShooter();
            if(shooter instanceof LivingEntity) return (LivingEntity) shooter;
        }

        return null;

    }

}
