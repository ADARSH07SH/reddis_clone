package com.ash.core;

public class ValueWrapper {
    final String value;
    final long expiryTime;
    volatile long lastAccessed;

    public ValueWrapper(String value, long expiryTime) {
        this.value = value;
        this.expiryTime = expiryTime;
        this.lastAccessed = System.currentTimeMillis();
    }

    public long getLongValue() {
        return Long.parseLong(value);
    }
}
