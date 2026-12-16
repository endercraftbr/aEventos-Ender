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
import com.ars3ne.eventos.api.events.PlayerLoseEvent;
import com.ars3ne.eventos.eventos.TntRun;
import com.ars3ne.eventos.utils.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;

public class TntRunListener implements Listener {

    private TntRun evento;

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if(evento == null) return;
        if(!evento.getPlayers().contains(e.getPlayer())) return;

        if(e.getTo().getBlock().getType() == Material.WATER) {
            eliminate(e.getPlayer());
            return;
        }

        if(e.getFrom().getBlockX() == e.getTo().getBlockX()
                && e.getFrom().getBlockY() == e.getTo().getBlockY()
                && e.getFrom().getBlockZ() == e.getTo().getBlockZ()) return;

        Block block = e.getTo().getBlock().getRelative(0, -1, 0);
        evento.dropBlock(block);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityChangeBlock(EntityChangeBlockEvent e) {
        if(evento == null) return;
        if(e.getEntityType() != EntityType.FALLING_BLOCK) return;

        FallingBlock falling_block = (FallingBlock) e.getEntity();
        if(!evento.isFallingBlock(falling_block)) return;

        e.setCancelled(true);
        falling_block.setDropItem(false);
        falling_block.remove();
        evento.removeFallingBlock(falling_block);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if(evento == null) return;
        if(!evento.getPlayers().contains(e.getPlayer())) return;
        e.setCancelled(true);
    }

    @EventHandler
    public void onPickup(PlayerPickupItemEvent e) {
        if(evento == null) return;
        if(!evento.getPlayers().contains(e.getPlayer())) return;
        e.setCancelled(true);
    }

    @EventHandler
    public void onDamageByEntity(EntityDamageByEntityEvent e) {
        if(evento == null) return;
        if(!(e.getEntity() instanceof Player || e.getDamager() instanceof Player)) return;

        if(e.getEntity() instanceof Player && (evento.getPlayers().contains((Player) e.getEntity()) || evento.getSpectators().contains((Player) e.getEntity()))) {
            e.setCancelled(true);
            return;
        }

        if(e.getDamager() instanceof Player && (evento.getPlayers().contains((Player) e.getDamager()) || evento.getSpectators().contains((Player) e.getDamager()))) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if(evento == null) return;
        if(!(e.getEntity() instanceof Player)) return;

        Player player = (Player) e.getEntity();
        if(!evento.getPlayers().contains(player)) return;
        if(player.getHealth() - e.getFinalDamage() > 0) return;

        e.setCancelled(true);
        eliminate(player);
    }

    private void eliminate(Player player) {
        player.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Eliminated").replace("&", "\u00A7")));
        evento.eliminateToSpectator(player);
        evento.notifyLeave(player);
        PlayerLoseEvent lose = new PlayerLoseEvent(player, evento.getConfig().getString("filename").substring(0, evento.getConfig().getString("filename").length() - 4), evento.getType());
        Bukkit.getPluginManager().callEvent(lose);
    }

    public void setEvento() {
        evento = (TntRun) aEventos.getEventoManager().getEvento();
    }
}
