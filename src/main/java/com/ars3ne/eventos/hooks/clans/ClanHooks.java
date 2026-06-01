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

package com.ars3ne.eventos.hooks.clans;

import com.ars3ne.eventos.aEventos;
import me.ulrich.clans.data.ClanData;
import me.ulrich.clans.interfaces.UClans;
import net.sacredlabyrinth.phaed.simpleclans.ClanPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Optional;

public final class ClanHooks {

    private ClanHooks() {}

    public static ClanEventSession createSession() {
        return new ClanEventSession(create(aEventos.getInstance().getConfig().getString("Hook")));
    }

    private static ClanHook create(String configured_hook) {
        if(configured_hook == null) return new EmptyClanHook();

        switch(configured_hook.toLowerCase()) {
            case "simpleclans":
                if(aEventos.getInstance().getSimpleClans() != null) return new SimpleClansHook();
                break;
            case "ultimateclans":
                if(aEventos.getInstance().isHookedUltimateClans()) {
                    Plugin plugin = Bukkit.getPluginManager().getPlugin("UltimateClans");
                    if(plugin instanceof UClans) return new UltimateClansHook((UClans) plugin);
                }
                break;
            default:
                break;
        }

        return new EmptyClanHook();
    }

    private static final class EmptyClanHook implements ClanHook {

        @Override
        public Optional<ClanMember> findMember(Player player) {
            return Optional.empty();
        }

        @Override
        public boolean usesPerMemberFriendlyFire() {
            return false;
        }

        @Override
        public boolean enableFriendlyFire(ClanMember member) {
            return false;
        }

        @Override
        public void disableFriendlyFire(ClanMember member) {}

    }

    private static final class SimpleClansHook implements ClanHook {

        @Override
        public Optional<ClanMember> findMember(Player player) {
            ClanPlayer clan_player = aEventos.getInstance().getSimpleClans().getClanManager().getClanPlayer(player);
            if(clan_player == null || clan_player.getClan() == null) return Optional.empty();
            return Optional.of(new ClanMember(player.getUniqueId(), clan_player.getClan(), clan_player.getClan().getTag(), clan_player, clan_player.getClan()));
        }

        @Override
        public boolean usesPerMemberFriendlyFire() {
            return true;
        }

        @Override
        public boolean enableFriendlyFire(ClanMember member) {
            ((ClanPlayer) member.getPlayerHandle()).setFriendlyFire(true);
            return true;
        }

        @Override
        public void disableFriendlyFire(ClanMember member) {
            ((ClanPlayer) member.getPlayerHandle()).setFriendlyFire(false);
        }

    }

    private static final class UltimateClansHook implements ClanHook {

        private final UClans api;

        private UltimateClansHook(UClans api) {
            this.api = api;
        }

        @Override
        public Optional<ClanMember> findMember(Player player) {
            Optional<ClanData> clan = api.getPlayerAPI().getPlayerClan(player.getUniqueId());
            if(!clan.isPresent()) return Optional.empty();
            ClanData clan_data = clan.get();
            return Optional.of(new ClanMember(player.getUniqueId(), clan_data.getId(), clan_data.getTag(), null, clan_data));
        }

        @Override
        public boolean usesPerMemberFriendlyFire() {
            return false;
        }

        @Override
        public boolean enableFriendlyFire(ClanMember member) {
            ClanData clan = (ClanData) member.getClanHandle();
            return !clan.isFf() && api.getClanAPI().toggleFF(clan);
        }

        @Override
        public void disableFriendlyFire(ClanMember member) {
            ClanData clan = (ClanData) member.getClanHandle();
            if(clan.isFf()) {
                api.getClanAPI().toggleFF(clan);
            }
        }

    }

}
