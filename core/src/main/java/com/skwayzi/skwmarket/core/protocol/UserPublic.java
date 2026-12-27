package com.skwayzi.skwmarket.core.protocol;

import com.skwayzi.skwmarket.core.json.Json;

import java.util.LinkedHashMap;
import java.util.Map;

/** Public user information shown next to reviews and messages. */
public final class UserPublic {

    private final long id;
    private final String nick;
    private final Rank rank;
    private final StaffRole staffRole;
    private final boolean sponsor;
    private final long registeredAt;

    public UserPublic(long id, String nick, Rank rank, StaffRole staffRole,
                      boolean sponsor, long registeredAt) {
        if (rank == null) {
            throw new IllegalArgumentException("rank == null");
        }
        this.id = id;
        this.nick = nick == null ? "" : nick;
        this.rank = rank;
        this.staffRole = staffRole;
        this.sponsor = sponsor;
        this.registeredAt = registeredAt;
    }

    public long getId() {
        return id;
    }

    public String getNick() {
        return nick;
    }

    public Rank getRank() {
        return rank;
    }

    public StaffRole getStaffRole() {
        return staffRole;
    }

    public boolean isSponsor() {
        return sponsor;
    }

    public long getRegisteredAt() {
        return registeredAt;
    }

    public Map<String, Object> toJsonObject() {
        Map<String, Object> obj = new LinkedHashMap<String, Object>();
        obj.put("id", Long.valueOf(id));
        obj.put("nick", nick);
        obj.put("rank", rank.getWire());
        if (staffRole != null) {
            obj.put("staffRole", staffRole.getWire());
        }
        obj.put("sponsor", Boolean.valueOf(sponsor));
        obj.put("registeredAt", Long.valueOf(registeredAt));
        return obj;
    }

    public String toJson() {
        return Json.stringify(toJsonObject());
    }

    public static UserPublic fromJsonObject(Map<String, Object> obj) {
        String role = Json.optString(obj, "staffRole", null);
        UserPublic user = new UserPublic(
                Json.getLong(obj, "id"),
                Json.getString(obj, "nick"),
                Rank.fromWire(Json.getString(obj, "rank")),
                role == null ? null : StaffRole.fromWire(role),
                Json.optBoolean(obj, "sponsor", false),
                Json.optLong(obj, "registeredAt", Long.valueOf(0L)).longValue());
        return user;
    }
}
