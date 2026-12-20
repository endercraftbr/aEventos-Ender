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
import com.ars3ne.eventos.listeners.eventos.PilaresDaFortunaListener;
import com.ars3ne.eventos.utils.TextColor;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Pilares da Fortuna 100% automático: monta plataforma e um pilar por jogador dentro da área Pos1/Pos2, entrega itens
 * aleatórios, fecha a borda e, no tempo máximo, entra em morte súbita. A área precisa estar vazia (só ar): no fim tudo
 * o que estiver nela é apagado.
 */
public class PilaresDaFortuna extends Evento {

    private static final List<String> DEFAULT_BLACKLIST = Arrays.asList(
            "BEDROCK", "BARRIER", "LIGHT", "STRUCTURE_*", "JIGSAW", "*COMMAND_BLOCK*", "DEBUG_STICK", "KNOWLEDGE_BOOK",
            "*_SPAWN_EGG", "SPAWNER", "TRIAL_SPAWNER", "VAULT", "END_PORTAL_FRAME", "REINFORCED_DEEPSLATE",
            "TEST_BLOCK", "TEST_INSTANCE_BLOCK", "PETRIFIED_OAK_SLAB", "FILLED_MAP", "WRITTEN_BOOK",
            "ENDER_CHEST", "WITHER_SKELETON_SKULL");

    private final YamlConfiguration config;
    private final PilaresDaFortunaListener listener = new PilaresDaFortunaListener();
    private final NamespacedKey marker = new NamespacedKey(aEventos.getInstance(), "pilares_box");

    private final World world;
    private final int center_x, center_z, floor_y, half_size;
    private final int pillar_height, extra_radius, spacing, round_interval, countdown;
    private final int max_time, shrink_start, shrink_end, final_radius;
    private final double border_damage, sudden_damage;
    private final int collapse_start, collapse_end;
    private final List<Block> collapsing = new ArrayList<>(); // vidro vermelho, some no próximo segundo
    private final boolean sudden_death;

    private final List<Material> item_pool = new ArrayList<>();
    private final Map<Player, GameMode> previous_modes = new HashMap<>();
    private final Map<Player, WorldBorder> borders = new HashMap<>();
    private final Map<Player, Location> pillar_tops = new HashMap<>();

    private BukkitTask runnable;
    private BossBar bar;
    private int[] box; // minX, minY, minZ, maxX, maxY, maxZ
    private int elapsed;
    private double start_radius;
    private boolean ended = false;

    public PilaresDaFortuna(YamlConfiguration config) {
        super(config);
        this.config = config;

        this.world = Bukkit.getWorld(config.getString("Locations.Pos1.world"));
        int x1 = config.getInt("Locations.Pos1.x"), x2 = config.getInt("Locations.Pos2.x");
        int z1 = config.getInt("Locations.Pos1.z"), z2 = config.getInt("Locations.Pos2.z");
        this.center_x = Math.floorDiv(x1 + x2, 2);
        this.center_z = Math.floorDiv(z1 + z2, 2);
        this.floor_y = Math.min(config.getInt("Locations.Pos1.y"), config.getInt("Locations.Pos2.y"));
        this.half_size = Math.min(Math.abs(x1 - x2), Math.abs(z1 - z2)) / 2;

        this.pillar_height = number("Pillar height", 12, 2);
        this.spacing = number("Pillar spacing", 6, 3);
        this.extra_radius = number("Extra radius", 3, 0);
        this.round_interval = number("Round interval", 10, 1);
        this.countdown = number("Countdown", 5, 0);
        this.max_time = number("Max time", 510, 60);
        this.shrink_start = Math.min(number("Border shrink start", 180, 0), max_time - 2);
        this.shrink_end = Math.max(shrink_start + 1, Math.min(number("Border shrink end", 420, 1), max_time));
        this.final_radius = number("Border final radius", 4, 2);
        this.collapse_start = Math.min(number("Collapse start", 420, 0), max_time - 2);
        this.collapse_end = Math.max(collapse_start + 1, Math.min(collapse_start + number("Collapse duration", 90, 1), max_time));
        this.border_damage = Math.max(0.5, config.getDouble("Evento.Border damage", 3.0));
        this.sudden_damage = Math.max(0.5, config.getDouble("Evento.Sudden death damage", 2.0));
        this.sudden_death = config.getBoolean("Evento.Sudden death", true);
    }

    private int number(String key, int fallback, int min) {
        return Math.max(min, config.getInt("Evento." + key, fallback));
    }

    /** Se a montagem falhar, cancela e devolve todo mundo em vez de deixar os jogadores caírem. */
    @Override
    public void start() {
        try {
            buildMatch();
        } catch (RuntimeException | LinkageError error) {
            aEventos.getInstance().getLogger().log(java.util.logging.Level.SEVERE, "[Pilares] Falha ao montar a partida.", error);
            cancelEvent("Messages.Cancelled");
        }
    }

    private void buildMatch() {

        // Restos de uma partida interrompida (restart no meio do evento). Só apaga área que este evento montou.
        clearMarkedArena();

        List<Player> players = new ArrayList<>(getPlayers());
        Collections.shuffle(players);

        PilaresRegras.Layout layout = world == null ? null
                : PilaresRegras.layout(players.size(), spacing, 6, half_size - 2);
        // Abre o anel além do mínimo que cabe, sem passar da área configurada.
        if(layout != null) layout = PilaresRegras.layout(players.size(), spacing,
                Math.min(layout.radius + extra_radius, half_size - 2), half_size - 2);
        if(layout == null || floor_y - 6 < world.getMinHeight() || floor_y + pillar_height + 20 >= world.getMaxHeight()) {
            cancelEvent("Messages.No space");
            return;
        }

        int platform = Math.min(layout.radius + 4, half_size);
        start_radius = platform + 3;
        int reach = platform + 3;
        int[] area = {center_x - reach, floor_y - 6, center_z - reach,
                center_x + reach, floor_y + pillar_height + 20, center_z + reach};

        if(!isEmpty(area)) {
            aEventos.getInstance().getLogger().warning("[Pilares] A area da arena tem blocos; nada foi alterado.");
            cancelEvent("Messages.No space");
            return;
        }

        box = area;
        world.getPersistentDataContainer().set(marker, PersistentDataType.STRING,
                box[0] + "," + box[1] + "," + box[2] + "," + box[3] + "," + box[4] + "," + box[5]);
        loadItemPool();

        Material platform_material = block("Platform material", Material.SMOOTH_STONE);
        Material pillar_material = block("Pillar material", Material.BEDROCK);
        for(int x = -platform; x <= platform; x++) {
            for(int z = -platform; z <= platform; z++) {
                if(x * x + z * z <= platform * platform + platform) {
                    world.getBlockAt(center_x + x, floor_y, center_z + z).setType(platform_material, false);
                }
            }
        }

        aEventos.getInstance().getServer().getPluginManager().registerEvents(listener, aEventos.getInstance());
        listener.setEvento(this);
        bar = Bukkit.createBossBar("", BarColor.PURPLE, BarStyle.SOLID);

        for(int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            int x = center_x + layout.pillars.get(i)[0];
            int z = center_z + layout.pillars.get(i)[1];
            for(int y = floor_y + 1; y <= floor_y + pillar_height; y++) {
                world.getBlockAt(x, y, z).setType(pillar_material, false);
            }
            Location top = new Location(world, x + 0.5, floor_y + pillar_height + 1, z + 0.5);
            top.setDirection(new Vector(center_x - x, 0, center_z - z));
            previous_modes.put(player, player.getGameMode());
            player.teleport(top);
            player.setGameMode(GameMode.SURVIVAL);
            player.setFallDistance(0);
            player.setHealth(player.getMaxHealth());
            player.setFoodLevel(20);
            pillar_tops.put(player, top);
            showBorder(player);
        }

        elapsed = -countdown;
        updateBar();
        runnable = Bukkit.getScheduler().runTaskTimer(aEventos.getInstance(), this::tick, 20L, 20L);

    }

    private void cancelEvent(String message) {
        ended = true;
        broadcast(message, "@name", config.getString("Evento.Title"));
        stop();
    }

    /** Uma vez por segundo. elapsed negativo = contagem regressiva. */
    private void tick() {

        if(ended || !isHappening()) return;

        dropBordersOfWhoLeft();
        if(getPlayers().size() <= 1) {
            checkEliminationEnd();
            return;
        }

        elapsed++;
        if(elapsed <= 0) {
            title("", elapsed == 0 ? "&aValendo!" : "&e" + -elapsed);
            updateBar();
            return;
        }

        if(elapsed % round_interval == 0) giveRoundItems();
        announce();
        if(elapsed == shrink_start) shrinkBorders();
        if(elapsed >= collapse_start) collapse();
        updateBar();
        eliminateFallen();
        damageOutsideBorder();
        if(!ended && elapsed >= max_time) timeIsUp();

    }

    private void announce() {

        int left = max_time - elapsed;
        int to_shrink = shrink_start - elapsed;

        if(to_shrink == 60 || to_shrink == 30 || to_shrink == 10) message("Messages.Border warning", to_shrink);
        if(to_shrink == 0) {
            message("Messages.Border start", shrink_end - shrink_start);
            title("&cA borda está fechando!", "&7Vá para o centro");
        }
        if(left == 300 || left == 180 || left == 120 || left == 60 || left == 30 || left == 10) message("Messages.Time warning", left);
        if(left > 0 && left <= 5) title("", "&c" + left);

    }

    /** A cada segundo some uma parte dos blocos (avisando em vidro vermelho) até não sobrar nenhum. */
    private void collapse() {

        if(elapsed == collapse_start) {
            List<String> lines = config.getStringList("Messages.Collapse start");
            if(lines.isEmpty()) lines = Collections.singletonList(" &8» <#ff0000>A arena está desmoronando!");
            broadcastLines(lines, 0);
            title("&cA arena está desmoronando!", "&7Blocos vermelhos vão sumir");
        }

        for(Block block : collapsing) block.setType(Material.AIR, false);
        collapsing.clear();

        List<Block> solid = new ArrayList<>();
        for(int x = box[0]; x <= box[3]; x++) {
            for(int z = box[2]; z <= box[5]; z++) {
                for(int y = box[1]; y <= box[4]; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    if(!block.getType().isAir()) solid.add(block);
                }
            }
        }

        Collections.shuffle(solid);
        int batch = PilaresRegras.collapseBatch(solid.size(), collapse_end - elapsed);
        for(Block block : solid.subList(0, batch)) {
            if(block.getState() instanceof InventoryHolder) ((InventoryHolder) block.getState()).getInventory().clear();
            block.setType(Material.RED_STAINED_GLASS, false);
            collapsing.add(block);
        }

    }

    /** Quem caiu dentro de um barco não dispara o evento de movimento. */
    private void eliminateFallen() {
        for(Player player : new ArrayList<>(getPlayers())) {
            if(ended) return;
            if(player.getLocation().getY() < getEliminationY()) eliminate(player);
        }
    }

    private void timeIsUp() {

        if(!sudden_death) {
            ended = true;
            broadcast("Messages.No winner", "@name", config.getString("Evento.Title"));
            stop();
            return;
        }

        if(elapsed == max_time) {
            message("Messages.Sudden death", 0);
            title("&4Morte súbita!", "&7Último vivo vence");
        }

        // Quem tem menos vida cai primeiro; sobra sempre um vencedor.
        List<Player> players = new ArrayList<>(getPlayers());
        Collections.shuffle(players);
        players.sort(Comparator.comparingDouble(Player::getHealth));
        for(Player player : players) {
            if(ended) return;
            hurt(player, sudden_damage);
        }

    }

    private void damageOutsideBorder() {

        double radius = PilaresRegras.borderRadius(elapsed, shrink_start, shrink_end, start_radius, final_radius);
        for(Player player : new ArrayList<>(getPlayers())) {
            if(ended) return;
            Location at = player.getLocation();
            if(Math.abs(at.getX() - (center_x + 0.5)) > radius + 0.5 || Math.abs(at.getZ() - (center_z + 0.5)) > radius + 0.5) {
                player.sendActionBar(TextColor.parse("§cVocê está fora da borda!"));
                hurt(player, border_damage);
            }
        }

    }

    /** Dano direto na vida: armadura, poção ou outro plugin não seguram a borda nem a morte súbita. */
    private void hurt(Player player, double amount) {
        if(player.getHealth() - amount <= 0) {
            eliminate(player);
            return;
        }
        player.setHealth(player.getHealth() - amount);
        player.playHurtAnimation(0);
    }

    private void showBorder(Player player) {
        WorldBorder border = Bukkit.createWorldBorder();
        border.setCenter(center_x + 0.5, center_z + 0.5);
        border.setSize(start_radius * 2 + 1);
        border.setDamageAmount(0);
        border.setWarningDistance(2);
        player.setWorldBorder(border);
        borders.put(player, border);
    }

    private void shrinkBorders() {
        for(WorldBorder border : borders.values()) {
            border.setSize(final_radius * 2 + 1, shrink_end - shrink_start);
        }
    }

    private void dropBordersOfWhoLeft() {
        for(Player player : new ArrayList<>(borders.keySet())) {
            if(getPlayers().contains(player)) continue;
            borders.remove(player);
            if(player.isOnline()) player.setWorldBorder(null);
        }
    }

    private void updateBar() {

        if(bar == null) return;

        String text;
        double progress;
        if(elapsed <= 0) {
            text = "§eComeçando em " + -elapsed + "s";
            progress = 1;
        } else {
            String border = elapsed >= collapse_start ? "§cdesmoronando§7"
                    : elapsed < shrink_start ? "borda fecha em " + PilaresRegras.clock(shrink_start - elapsed)
                    : elapsed < shrink_end ? "§cborda fechando§7" : "borda fechada";
            text = elapsed >= max_time ? "§4§lMORTE SÚBITA §7| vivos: §f" + getPlayers().size()
                    : "§7Item em §f" + (round_interval - elapsed % round_interval) + "s §7| vivos: §f" + getPlayers().size()
                    + " §7| " + border + " §7| fim em §f" + PilaresRegras.clock(max_time - elapsed);
            progress = Math.max(0, Math.min(1, (max_time - elapsed) / (double) max_time));
        }

        bar.setTitle(text);
        bar.setProgress(progress);
        bar.removeAll();
        for(Player player : getPlayers()) bar.addPlayer(player);
        for(Player player : getSpectators()) bar.addPlayer(player);

    }

    private void giveRoundItems() {

        if(item_pool.isEmpty()) return;

        for(Player player : getPlayers()) {
            Material material = item_pool.get(ThreadLocalRandom.current().nextInt(item_pool.size()));
            for(ItemStack left : player.getInventory().addItem(new ItemStack(material, 1)).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), left);
            }
            player.sendActionBar(TextColor.parse("§7Você recebeu ").append(Component.translatable(material.translationKey())));
        }

    }

    private void loadItemPool() {

        List<String> blacklist = config.isSet("Evento.Item blacklist")
                ? config.getStringList("Evento.Item blacklist") : DEFAULT_BLACKLIST;

        item_pool.clear();
        for(Material material : Material.values()) {
            if(material.isLegacy() || !material.isItem() || material.isAir()) continue;
            if(PilaresRegras.blocked(material.name(), blacklist)) continue;
            item_pool.add(material);
        }

    }

    private Material block(String key, Material fallback) {
        Material material = Material.matchMaterial(config.getString("Evento." + key, fallback.name()));
        return material == null || material.isAir() || !material.isBlock() ? fallback : material;
    }

    private void message(String path, int seconds) {
        broadcastLines(config.getStringList(path), seconds);
    }

    private void broadcastLines(List<String> lines, int seconds) {
        for(String line : lines) {
            Component parsed = TextColor.parse(line.replace("&", "\u00A7").replace("@time", PilaresRegras.clock(seconds)));
            for(Player player : getPlayers()) player.sendMessage(parsed);
            for(Player player : getSpectators()) player.sendMessage(parsed);
        }
    }

    private void title(String title, String subtitle) {
        for(Player player : getPlayers()) {
            player.sendTitle(title.replace("&", "\u00A7"), subtitle.replace("&", "\u00A7"), 0, 30, 5);
        }
    }

    @Override
    public void winner(Player p) {

        if(ended) return;
        ended = true;

        broadcast("Messages.Winner", "@winner", p.getName(), "@name", config.getString("Evento.Title"));
        this.setWinner(p);
        this.stop();

        for(String s : config.getStringList("Rewards.Commands")) {
            executeConsoleCommand(p, s.replace("@winner", p.getName()));
        }

    }

    @Override
    public void stop() {

        ended = true;
        if(runnable != null) {
            runnable.cancel();
            runnable = null;
        }
        if(bar != null) {
            bar.removeAll();
            bar = null;
        }

        HandlerList.unregisterAll(listener);
        for(Player player : borders.keySet()) {
            if(player.isOnline()) player.setWorldBorder(null);
        }
        borders.clear();
        collapsing.clear();
        this.removePlayers();

        for(Map.Entry<Player, GameMode> entry : previous_modes.entrySet()) {
            if(entry.getKey().isOnline()) entry.getKey().setGameMode(entry.getValue());
        }
        previous_modes.clear();

        if(box != null) {
            clearMarkedArena();
            box = null;
        }

    }

    /** Fora da partida (saiu com /sair ou desconectou) o jogador precisa voltar ao normal. */
    public void release(Player p) {
        borders.remove(p);
        p.setWorldBorder(null);
        if(bar != null) bar.removePlayer(p);
        GameMode mode = previous_modes.remove(p);
        if(mode != null) p.setGameMode(mode);
    }

    @Override
    public void leave(Player p) {
        boolean participant = getPlayers().contains(p);
        if(participant) release(p);
        super.leave(p);
    }

    public void eliminate(Player p) {

        if(ended || !getPlayers().contains(p)) return;

        p.sendMessage(TextColor.parse(aEventos.getInstance().getConfig().getString("Messages.Eliminated").replace("&", "\u00A7")));
        String died = aEventos.getInstance().getConfig().getString("Messages.Died", "")
                .replace("&", "\u00A7").replace("@players", String.valueOf(getPlayers().size() - 1)).replace("@player", p.getName());
        List<Player> audience = new ArrayList<>(getPlayers());
        audience.addAll(getSpectators());
        for(Player player : audience) player.sendMessage(TextColor.parse(died));

        borders.remove(p);
        p.setWorldBorder(null);
        dropInventory(p);
        eliminateToSpectator(p);
        if(!ended && getSpectators().contains(p)) {
            p.teleport(new Location(world, center_x + 0.5, floor_y + pillar_height + 6, center_z + 0.5, 0, 60));
        }
        notifyLeave(p);
        PlayerLoseEvent lose = new PlayerLoseEvent(p, getConfig().getString("filename").substring(0, getConfig().getString("filename").length() - 4), getType());
        Bukkit.getPluginManager().callEvent(lose);

    }

    /** Quem morre solta os itens onde estava, para os outros pegarem. */
    private void dropInventory(Player p) {
        for(ItemStack item : p.getInventory().getContents()) {
            if(item != null && !item.getType().isAir()) p.getWorld().dropItemNaturally(p.getLocation(), item);
        }
        p.getInventory().clear();
    }

    public boolean isCountdown() {
        return elapsed <= 0;
    }

    public Location getPillarTop(Player p) {
        return pillar_tops.get(p);
    }

    public int getEliminationY() {
        return floor_y - 4;
    }

    public boolean isArenaWorld(World other) {
        return world.equals(other);
    }

    public boolean inArena(Location at) {
        return box != null && at.getWorld() != null && at.getWorld().equals(world)
                && at.getBlockX() >= box[0] && at.getBlockX() <= box[3]
                && at.getBlockY() >= box[1] && at.getBlockY() <= box[4]
                && at.getBlockZ() >= box[2] && at.getBlockZ() <= box[5];
    }

    private boolean isEmpty(int[] area) {
        for(int x = area[0]; x <= area[3]; x++) {
            for(int z = area[2]; z <= area[5]; z++) {
                for(int y = area[1]; y <= area[4]; y++) {
                    if(!world.getBlockAt(x, y, z).getType().isAir()) return false;
                }
            }
        }
        return true;
    }

    private void clearMarkedArena() {

        if(world == null) return;
        String saved = world.getPersistentDataContainer().get(marker, PersistentDataType.STRING);
        if(saved == null) return;

        int[] area = Arrays.stream(saved.split(",")).mapToInt(Integer::parseInt).toArray();
        for(int x = area[0]; x <= area[3]; x++) {
            for(int z = area[2]; z <= area[5]; z++) {
                for(int y = area[1]; y <= area[4]; y++) {
                    Block found = world.getBlockAt(x, y, z);
                    if(found.getType().isAir()) continue;
                    if(found.getState() instanceof InventoryHolder) ((InventoryHolder) found.getState()).getInventory().clear();
                    found.setType(Material.AIR, false);
                }
            }
        }

        BoundingBox bounds = new BoundingBox(area[0] - 8, area[1] - 16, area[2] - 8, area[3] + 9, area[4] + 1, area[5] + 9);
        for(Entity entity : world.getNearbyEntities(bounds, entity -> !(entity instanceof Player))) entity.remove();
        world.getPersistentDataContainer().remove(marker);

    }

}
