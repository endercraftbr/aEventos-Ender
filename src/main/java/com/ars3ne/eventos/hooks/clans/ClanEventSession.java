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

import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class ClanEventSession {

    private final ClanHook hook;
    private final Map<UUID, ClanMember> participants = new LinkedHashMap<>();
    private final Map<UUID, ClanMember> known_members = new LinkedHashMap<>();
    private final Map<UUID, ClanMember> changed_members = new LinkedHashMap<>();
    private final Map<Object, ClanMember> changed_clans = new LinkedHashMap<>();

    public ClanEventSession(ClanHook hook) {
        this.hook = hook;
    }

    public boolean hasClan(Player player) {
        return hook.findMember(player).isPresent();
    }

    public boolean track(Player player, boolean enable_friendly_fire) {
        Optional<ClanMember> optional_member = hook.findMember(player);
        if(!optional_member.isPresent()) return false;

        ClanMember member = optional_member.get();
        participants.put(member.getPlayerId(), member);
        known_members.put(member.getPlayerId(), member);

        if(!enable_friendly_fire) return true;

        if(hook.usesPerMemberFriendlyFire()) {
            if(!changed_members.containsKey(member.getPlayerId()) && hook.enableFriendlyFire(member)) {
                changed_members.put(member.getPlayerId(), member);
            }
            return true;
        }

        if(!changed_clans.containsKey(member.getClanId()) && hook.enableFriendlyFire(member)) {
            changed_clans.put(member.getClanId(), member);
        }
        return true;
    }

    public void trackAll(Collection<? extends Player> players, boolean enable_friendly_fire) {
        clear();
        for(Player player: players) {
            track(player, enable_friendly_fire);
        }
    }

    public void remove(Player player) {
        ClanMember member = participants.remove(player.getUniqueId());
        if(member == null) return;

        ClanMember changed_member = changed_members.remove(member.getPlayerId());
        if(changed_member != null) {
            hook.disableFriendlyFire(changed_member);
        }

        if(countClanMembers(member.getClanId()) == 0) {
            ClanMember changed_clan = changed_clans.remove(member.getClanId());
            if(changed_clan != null) {
                hook.disableFriendlyFire(changed_clan);
            }
        }
    }

    public int countClanMembers(Player player) {
        Optional<ClanMember> member = hook.findMember(player);
        if(!member.isPresent()) return 0;
        return countClanMembers(member.get().getClanId());
    }

    public int countEnemies(Player player) {
        Optional<ClanMember> member = hook.findMember(player);
        if(!member.isPresent()) return 0;
        return (int) participants.values().stream()
                .filter(map -> !Objects.equals(map.getClanId(), member.get().getClanId()))
                .count();
    }

    public int countClans() {
        return (int) participants.values().stream()
                .map(ClanMember::getClanId)
                .distinct()
                .count();
    }

    public Optional<ClanMember> getFirstClan() {
        return participants.values().stream().findFirst();
    }

    public Set<UUID> getKnownPlayerIds(Object clan_id) {
        Set<UUID> members = new LinkedHashSet<>();
        for(ClanMember member: known_members.values()) {
            if(Objects.equals(member.getClanId(), clan_id)) {
                members.add(member.getPlayerId());
            }
        }
        return members;
    }

    public void clear() {
        for(ClanMember member: changed_members.values()) {
            hook.disableFriendlyFire(member);
        }
        for(ClanMember member: changed_clans.values()) {
            hook.disableFriendlyFire(member);
        }
        participants.clear();
        known_members.clear();
        changed_members.clear();
        changed_clans.clear();
    }

    private int countClanMembers(Object clan_id) {
        return (int) participants.values().stream()
                .filter(map -> Objects.equals(map.getClanId(), clan_id))
                .count();
    }

}
