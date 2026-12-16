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
import com.ars3ne.eventos.eventos.PilaresDaFortuna;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;

public class PilaresDaFortunaListener implements Listener {

    private PilaresDaFortuna evento;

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
    public void onMove(PlayerMoveEvent e) {

        if(evento == null) return;
        if(e.getTo() == null) return;
        if(!evento.getPlayers().contains(e.getPlayer())) return;

        if(e.getTo().getY() < evento.getEliminationY() || e.getTo().getBlock().getType() == Material.WATER) {
            evento.eliminate(e.getPlayer());
        }

    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {

        if(evento == null) return;

        if(evento.getPlayers().contains(e.getPlayer())) {
            evento.trackPlacedBlock(e.getBlockPlaced(), e.getBlockReplacedState());
            return;
        }

        if(evento.getSpectators().contains(e.getPlayer())) {
            e.setCancelled(true);
        }

    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBreak(BlockBreakEvent e) {

        if(evento == null) return;
        if(!evento.getPlayers().contains(e.getPlayer()) && !evento.getSpectators().contains(e.getPlayer())) return;
        e.setCancelled(true);

    }

    @EventHandler
    public void onBucketEmpty(PlayerBucketEmptyEvent e) {

        if(evento == null) return;
        if(!evento.getPlayers().contains(e.getPlayer()) && !evento.getSpectators().contains(e.getPlayer())) return;
        e.setCancelled(true);

    }

    @EventHandler
    public void onBucketFill(PlayerBucketFillEvent e) {

        if(evento == null) return;
        if(!evento.getPlayers().contains(e.getPlayer()) && !evento.getSpectators().contains(e.getPlayer())) return;
        e.setCancelled(true);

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

    public void setEvento() {
        evento = (PilaresDaFortuna) aEventos.getEventoManager().getEvento();
    }

}
