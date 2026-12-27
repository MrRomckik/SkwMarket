package com.skwayzi.skwmarket.core.protocol;

import com.skwayzi.skwmarket.core.json.Json;

import java.util.LinkedHashMap;
import java.util.Map;

/** A chat message (user, system, or an admin replying from Telegram). */
public final class Message {

    public enum AuthorType {
        USER("user"),
        SYSTEM("system"),
        TELEGRAM_ADMIN("telegram_admin");

        private final String wire;

        AuthorType(String wire) {
            this.wire = wire;
        }

        public String getWire() {
            return wire;
        }

        public static AuthorType fromWire(String wire) {
            for (AuthorType t : values()) {
                if (t.wire.equals(wire)) {
                    return t;
                }
            }
            throw new IllegalArgumentException("Unknown author type: " + wire);
        }
    }

    private final long id;
    private final long chatId;
    private final Long authorId;
    private final AuthorType authorType;
    private final String authorNick;
    private final String text;
    private final long createdAt;
    private final String clientMsgId;

    private Message(Builder b) {
        this.id = b.id;
        this.chatId = b.chatId;
        this.authorId = b.authorId;
        this.authorType = b.authorType;
        this.authorNick = b.authorNick;
        this.text = b.text;
        this.createdAt = b.createdAt;
        this.clientMsgId = b.clientMsgId;
    }

    public static Builder builder() {
        return new Builder();
    }

    public long getId() {
        return id;
    }

    public long getChatId() {
        return chatId;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public AuthorType getAuthorType() {
        return authorType;
    }

    public String getAuthorNick() {
        return authorNick;
    }

    public String getText() {
        return text;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public String getClientMsgId() {
        return clientMsgId;
    }

    public Map<String, Object> toJsonObject() {
        Map<String, Object> obj = new LinkedHashMap<String, Object>();
        obj.put("id", Long.valueOf(id));
        obj.put("chatId", Long.valueOf(chatId));
        if (authorId != null) {
            obj.put("authorId", authorId);
        }
        obj.put("authorType", authorType.getWire());
        if (authorNick != null) {
            obj.put("authorNick", authorNick);
        }
        obj.put("text", text);
        obj.put("createdAt", Long.valueOf(createdAt));
        if (clientMsgId != null) {
            obj.put("clientMsgId", clientMsgId);
        }
        return obj;
    }

    public String toJson() {
        return Json.stringify(toJsonObject());
    }

    public static Message fromJsonObject(Map<String, Object> obj) {
        return builder()
                .id(Json.getLong(obj, "id"))
                .chatId(Json.getLong(obj, "chatId"))
                .authorId(Json.optLong(obj, "authorId", null))
                .authorType(AuthorType.fromWire(Json.getString(obj, "authorType")))
                .authorNick(Json.optString(obj, "authorNick", null))
                .text(Json.getString(obj, "text"))
                .createdAt(Json.getLong(obj, "createdAt"))
                .clientMsgId(Json.optString(obj, "clientMsgId", null))
                .build();
    }

    public static final class Builder {
        private long id;
        private long chatId;
        private Long authorId;
        private AuthorType authorType = AuthorType.USER;
        private String authorNick;
        private String text = "";
        private long createdAt;
        private String clientMsgId;

        private Builder() {
        }

        public Builder id(long v) {
            this.id = v;
            return this;
        }

        public Builder chatId(long v) {
            this.chatId = v;
            return this;
        }

        public Builder authorId(Long v) {
            this.authorId = v;
            return this;
        }

        public Builder authorType(AuthorType v) {
            this.authorType = v == null ? AuthorType.USER : v;
            return this;
        }

        public Builder authorNick(String v) {
            this.authorNick = v;
            return this;
        }

        public Builder text(String v) {
            this.text = v == null ? "" : v;
            return this;
        }

        public Builder createdAt(long v) {
            this.createdAt = v;
            return this;
        }

        public Builder clientMsgId(String v) {
            this.clientMsgId = v;
            return this;
        }

        public Message build() {
            if (chatId < 0) {
                throw new IllegalArgumentException("chatId must be >= 0");
            }
            if (text.trim().length() == 0) {
                throw new IllegalArgumentException("text must not be empty");
            }
            if (authorType == AuthorType.USER && authorId == null) {
                throw new IllegalArgumentException("authorId is required for user messages");
            }
            return new Message(this);
        }
    }
}
