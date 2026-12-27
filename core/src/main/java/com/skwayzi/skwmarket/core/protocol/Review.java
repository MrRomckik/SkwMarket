package com.skwayzi.skwmarket.core.protocol;

import com.skwayzi.skwmarket.core.json.Json;

import java.util.LinkedHashMap;
import java.util.Map;

/** A review of an app version, always carrying the author's device snapshot. */
public final class Review {

    private final long id;
    private final String appPackage;
    private final int versionCode;
    private final UserPublic author;
    private final int rating;
    private final WorksResult works;
    private final String text;
    private final DeviceSnapshot device;
    private final long createdAt;
    private final long updatedAt;

    private Review(Builder b) {
        this.id = b.id;
        this.appPackage = b.appPackage;
        this.versionCode = b.versionCode;
        this.author = b.author;
        this.rating = b.rating;
        this.works = b.works;
        this.text = b.text;
        this.device = b.device;
        this.createdAt = b.createdAt;
        this.updatedAt = b.updatedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public long getId() {
        return id;
    }

    public String getAppPackage() {
        return appPackage;
    }

    public int getVersionCode() {
        return versionCode;
    }

    public UserPublic getAuthor() {
        return author;
    }

    public int getRating() {
        return rating;
    }

    public WorksResult getWorks() {
        return works;
    }

    public String getText() {
        return text;
    }

    public DeviceSnapshot getDevice() {
        return device;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public Map<String, Object> toJsonObject() {
        Map<String, Object> obj = new LinkedHashMap<String, Object>();
        obj.put("id", Long.valueOf(id));
        obj.put("appPackage", appPackage);
        obj.put("versionCode", Integer.valueOf(versionCode));
        if (author != null) {
            obj.put("author", author.toJsonObject());
        }
        obj.put("rating", Integer.valueOf(rating));
        if (works != null) {
            obj.put("works", works.getWire());
        }
        obj.put("text", text);
        obj.put("device", device.toJsonObject());
        obj.put("createdAt", Long.valueOf(createdAt));
        if (updatedAt != 0) {
            obj.put("updatedAt", Long.valueOf(updatedAt));
        }
        return obj;
    }

    public String toJson() {
        return Json.stringify(toJsonObject());
    }

    public static Review fromJsonObject(Map<String, Object> obj) {
        Map<String, Object> authorObj = Json.optObject(obj, "author");
        String works = Json.optString(obj, "works", null);
        return builder()
                .id(Json.getLong(obj, "id"))
                .appPackage(Json.getString(obj, "appPackage"))
                .versionCode(Json.getInt(obj, "versionCode"))
                .author(authorObj == null ? null : UserPublic.fromJsonObject(authorObj))
                .rating(Json.getInt(obj, "rating"))
                .works(works == null ? null : WorksResult.fromWire(works))
                .text(Json.getString(obj, "text"))
                .device(DeviceSnapshot.fromJsonObject(Json.getObject(obj, "device")))
                .createdAt(Json.getLong(obj, "createdAt"))
                .updatedAt(Json.optLong(obj, "updatedAt", Long.valueOf(0L)).longValue())
                .build();
    }

    public static final class Builder {
        private long id;
        private String appPackage;
        private int versionCode;
        private UserPublic author;
        private int rating;
        private WorksResult works;
        private String text = "";
        private DeviceSnapshot device;
        private long createdAt;
        private long updatedAt;

        private Builder() {
        }

        public Builder id(long v) {
            this.id = v;
            return this;
        }

        public Builder appPackage(String v) {
            this.appPackage = v;
            return this;
        }

        public Builder versionCode(int v) {
            this.versionCode = v;
            return this;
        }

        public Builder author(UserPublic v) {
            this.author = v;
            return this;
        }

        public Builder rating(int v) {
            this.rating = v;
            return this;
        }

        public Builder works(WorksResult v) {
            this.works = v;
            return this;
        }

        public Builder text(String v) {
            this.text = v == null ? "" : v;
            return this;
        }

        public Builder device(DeviceSnapshot v) {
            this.device = v;
            return this;
        }

        public Builder createdAt(long v) {
            this.createdAt = v;
            return this;
        }

        public Builder updatedAt(long v) {
            this.updatedAt = v;
            return this;
        }

        public Review build() {
            if (appPackage == null || appPackage.trim().length() == 0) {
                throw new IllegalArgumentException("appPackage is required");
            }
            if (versionCode < 0) {
                throw new IllegalArgumentException("versionCode must be >= 0");
            }
            if (rating < 0 || rating > 5) {
                throw new IllegalArgumentException("rating must be in 0..5");
            }
            if (works == null && rating == 0) {
                throw new IllegalArgumentException("either works or a non-zero rating is required");
            }
            if (device == null) {
                throw new IllegalArgumentException("device snapshot is required");
            }
            return new Review(this);
        }
    }
}
