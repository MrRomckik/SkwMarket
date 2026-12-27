package com.skwayzi.skwmarket.core.json;

/** Thrown when JSON cannot be parsed or does not match the expected structure. */
public class JsonException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public JsonException(String message) {
        super(message);
    }

    public JsonException(String message, Throwable cause) {
        super(message, cause);
    }
}
