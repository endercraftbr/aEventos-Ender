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

import com.ars3ne.eventos.eventos.PilaresDaFortuna;
import io.papermc.paper.event.entity.EntityPushedByEntityAttackEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityKnockbackByEntityEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public class PilaresDaFortunaListener implements Listener {

    private PilaresDaFortuna evento;

    private boolean playing(Player player) {
        return evento != null && evento.getPlayers().contains(player);
    }

    private boolean watching(Player player) {
        return evento != null && evento.getSpectators().contains(player);
    }

    /** Roda por último entre os que decidem: PvP e dano dentro do evento valem mesmo com clã ou região protegendo. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent e) {

        if(!(e.getEntity() instanceof Player)) return;
        Player player = (Player) e.getEntity();
        if(!playing(player)) return;

        if(evento.isCountdown()) {
            e.setCancelled(true);
            return;
        }

        if(e instanceof EntityDamageByEntityEvent && fromParticipant(((EntityDamageByEntityEvent) e).getDamager())) {
            e.setCancelled(false);
        }

        if(e.isCancelled() || player.getHealth() - e.getFinalDamage() > 0) return;
        if(e.getCause() != EntityDamageEvent.DamageCause.VOID && e.getCause() != EntityDamageEvent.DamageCause.KILL
                && (player.getInventory().getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING
                || player.getInventory().getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING)) return;

        e.setCancelled(true);
        evento.eliminate(player);

    }

    /** O WorldGuard cancela o empurrão onde o PvP é negado, num evento separado do dano. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPush(EntityPushedByEntityAttackEvent e) {
        if(allowPush(e.getEntity(), e.getPushedBy())) e.setCancelled(false);
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onKnockback(EntityKnockbackByEntityEvent e) {
        if(allowPush(e.getEntity(), e.getSourceEntity())) e.setCancelled(false);
    }

    private boolean allowPush(Entity target, Entity source) {
        return target instanceof Player && playing((Player) target) && !evento.isCountdown() && fromParticipant(source);
    }

    private boolean fromParticipant(Entity damager) {
        Object source = damager;
        if(damager instanceof Projectile) source = ((Projectile) damager).getShooter();
        else if(damager instanceof TNTPrimed) source = ((TNTPrimed) damager).getSource();
        return source instanceof Player && playing((Player) source);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {

        Player player = e.getPlayer();
        if(!playing(player) || e.getTo() == null) return;

        if(evento.isCountdown()) {
            Location top = evento.getPillarTop(player);
            if(top != null && (e.getFrom().getX() != e.getTo().getX() || e.getFrom().getZ() != e.getTo().getZ())) {
                Location back = e.getFrom().clone();
                back.setYaw(e.getTo().getYaw());
                back.setPitch(e.getTo().getPitch());
                e.setTo(back);
            }
            return;
        }

        if(evento.isArenaWorld(e.getTo().getWorld()) && e.getTo().getY() < evento.getEliminationY()) evento.eliminate(player);

    }

    /** Dentro da arena pode construir e quebrar; fora dela, não. */
    private boolean denyBuild(Player player, Block block) {
        return evento.isCountdown() || !evento.inArena(block.getLocation());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlace(BlockPlaceEvent e) {
        if(playing(e.getPlayer())) e.setCancelled(denyBuild(e.getPlayer(), e.getBlockPlaced()));
        else if(watching(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBreak(BlockBreakEvent e) {
        if(playing(e.getPlayer())) e.setCancelled(denyBuild(e.getPlayer(), e.getBlock()));
        else if(watching(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBucketEmpty(PlayerBucketEmptyEvent e) {
        if(playing(e.getPlayer())) e.setCancelled(denyBuild(e.getPlayer(), e.getBlock()));
        else if(watching(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBucketFill(PlayerBucketFillEvent e) {
        if(playing(e.getPlayer())) e.setCancelled(denyBuild(e.getPlayer(), e.getBlock()));
        else if(watching(e.getPlayer())) e.setCancelled(true);
    }

    // O Eventos2 nega construção fora de regiões no WorldGuard; aqui libera o resto do que se "constrói" na arena.
    private boolean allowed(Player player, Location at) {
        return player != null && playing(player) && !evento.isCountdown() && evento.inArena(at);
    }

    /** Barco, carrinho, cristal, isqueiro e afins passam pelo clique antes de existir. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent e) {
        if(!playing(e.getPlayer()) || evento.isCountdown()) return;
        Block clicked = e.getClickedBlock();
        if(clicked != null && !evento.inArena(clicked.getLocation())) return;
        if(clicked != null) e.setUseInteractedBlock(Event.Result.ALLOW);
        e.setUseItemInHand(Event.Result.ALLOW);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityPlace(EntityPlaceEvent e) {
        if(allowed(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(false);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onHangingPlace(HangingPlaceEvent e) {
        if(allowed(e.getPlayer(), e.getEntity().getLocation())) e.setCancelled(false);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityClick(PlayerInteractEntityEvent e) {
        if(allowed(e.getPlayer(), e.getRightClicked().getLocation())) e.setCancelled(false);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onVehicleDamage(VehicleDamageEvent e) {
        if(e.getAttacker() instanceof Player && allowed((Player) e.getAttacker(), e.getVehicle().getLocation())) e.setCancelled(false);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onVehicleDestroy(VehicleDestroyEvent e) {
        if(e.getAttacker() instanceof Player && allowed((Player) e.getAttacker(), e.getVehicle().getLocation())) e.setCancelled(false);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onIgnite(BlockIgniteEvent e) {
        if(allowed(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(false);
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        if(evento != null && evento.inArena(e.getLocation())) e.blockList().removeIf(b -> !evento.inArena(b.getLocation()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        if(evento != null && evento.inArena(e.getBlock().getLocation())) e.blockList().removeIf(b -> !evento.inArena(b.getLocation()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent e) {
        if(evento != null && evento.inArena(e.getBlock().getLocation()) && !evento.inArena(e.getToBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPiston(BlockPistonExtendEvent e) {
        if(evento == null || !evento.inArena(e.getBlock().getLocation())) return;
        for(Block block : e.getBlocks()) {
            if(!evento.inArena(block.getRelative(e.getDirection()).getLocation())) e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFallingBlock(EntityChangeBlockEvent e) {
        if(evento == null || !(e.getEntity() instanceof FallingBlock)) return;
        Location origin = e.getEntity().getOrigin();
        if(origin != null && evento.inArena(origin) && !evento.inArena(e.getBlock().getLocation())) e.setCancelled(true);
    }

    /** Libera baús e bancadas da arena; o baú do fim guardaria itens do evento para fora dele. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onOpen(InventoryOpenEvent e) {
        if(!(e.getPlayer() instanceof Player) || !playing((Player) e.getPlayer())) return;
        if(e.getInventory().getType() == InventoryType.ENDER_CHEST) e.setCancelled(true);
        else if(e.getInventory().getLocation() != null && evento.inArena(e.getInventory().getLocation())) e.setCancelled(false);
    }

    @EventHandler
    public void onPortal(PlayerPortalEvent e) {
        if(playing(e.getPlayer())) e.setCancelled(true);
    }

    /** Pérola e fruta do coro: o WorldGuard nega no Eventos2, aqui valem desde que caiam dentro da arena. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onTeleport(PlayerTeleportEvent e) {
        if(!playing(e.getPlayer()) || e.getTo() == null) return;
        boolean item = e.getCause() == PlayerTeleportEvent.TeleportCause.ENDER_PEARL
                || "CHORUS_FRUIT".equals(e.getCause().name()) || "CONSUMABLE_EFFECT".equals(e.getCause().name());
        if(item) e.setCancelled(evento.isCountdown() || !evento.inArena(e.getTo()));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent e) {
        if(playing(e.getPlayer())) evento.release(e.getPlayer());
    }

    public void setEvento(PilaresDaFortuna current) {
        evento = current;
    }

}
