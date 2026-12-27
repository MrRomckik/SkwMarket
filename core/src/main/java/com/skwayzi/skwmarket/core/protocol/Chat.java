package com.skwayzi.skwmarket.core.protocol;

import com.skwayzi.skwmarket.core.json.Json;

import java.util.LinkedHashMap;
import java.util.Map;

/** A chat summary as returned by the chats list endpoint. */
public final class Chat {

    public enum Type {
        DIRECT("direct"),
        GROUP("group"),
        SUPPORT("support");

        private final String wire;

        Type(String wire) {
            this.wire = wire;
        }

        public String getWire() {
            return wire;
        }

        public static Type fromWire(String wire) {
            for (Type t : values()) {
                if (t.wire.equals(wire)) {
                    return t;
                }
            }
            throw new IllegalArgumentException("Unknown chat type: " + wire);
        }
    }

    private final long id;
    private final Type type;
    private final String title;
    private final int unreadCount;
    private final Message lastMessage;

    private Chat(Builder b) {
        this.id = b.id;
        this.type = b.type;
        this.title = b.title;
        this.unreadCount = b.unreadCount;
        this.lastMessage = b.lastMessage;
    }

    public static Builder builder() {
        return new Builder();
    }

    public long getId() {
        return id;
    }

    public Type getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public int getUnreadCount() {
        return unreadCount;
    }

    public Message getLastMessage() {
        return lastMessage;
    }

    public Map<String, Object> toJsonObject() {
        Map<String, Object> obj = new LinkedHashMap<String, Object>();
        obj.put("id", Long.valueOf(id));
        obj.put("type", type.getWire());
        if (title != null) {
            obj.put("title", title);
        }
        obj.put("unreadCount", Integer.valueOf(unreadCount));
        if (lastMessage != null) {
            obj.put("lastMessage", lastMessage.toJsonObject());
        }
        return obj;
    }

    public String toJson() {
        return Json.stringify(toJsonObject());
    }

    public static Chat fromJsonObject(Map<String, Object> obj) {
        Map<String, Object> last = Json.optObject(obj, "lastMessage");
        return builder()
                .id(Json.getLong(obj, "id"))
                .type(Type.fromWire(Json.getString(obj, "type")))
                .title(Json.optString(obj, "title", null))
                .unreadCount(Json.optInt(obj, "unreadCount", Integer.valueOf(0)).intValue())
                .lastMessage(last == null ? null : Message.fromJsonObject(last))
                .build();
    }

    public static final class Builder {
        private long id;
        private Type type = Type.DIRECT;
        private String title;
        private int unreadCount;
        private Message lastMessage;

        private Builder() {
        }

        public Builder id(long v) {
            this.id = v;
            return this;
        }

        public Builder type(Type v) {
            this.type = v == null ? Type.DIRECT : v;
            return this;
        }

        public Builder title(String v) {
            this.title = v;
            return this;
        }

        public Builder unreadCount(int v) {
            this.unreadCount = v;
            return this;
        }

        public Builder lastMessage(Message v) {
            this.lastMessage = v;
            return this;
        }

        public Chat build() {
            if (id < 0) {
                throw new IllegalArgumentException("id must be >= 0");
            }
            if (unreadCount < 0) {
                throw new IllegalArgumentException("unreadCount must be >= 0");
            }
            return new Chat(this);
        }
    }
}
