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

import java.util.UUID;

public class ClanMember {

    private final UUID player_id;
    private final Object clan_id;
    private final String clan_name;
    private final Object player_handle;
    private final Object clan_handle;

    public ClanMember(UUID player_id, Object clan_id, String clan_name, Object player_handle, Object clan_handle) {
        this.player_id = player_id;
        this.clan_id = clan_id;
        this.clan_name = clan_name;
        this.player_handle = player_handle;
        this.clan_handle = clan_handle;
    }

    public UUID getPlayerId() {
        return player_id;
    }

    public Object getClanId() {
        return clan_id;
    }

    public String getClanName() {
        return clan_name;
    }

    public Object getPlayerHandle() {
        return player_handle;
    }

    public Object getClanHandle() {
        return clan_handle;
    }

}
