package com.ash.core;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

public class DataStore {

    private final int MAX_SIZE = 100;
    private final ConcurrentHashMap<String, ValueWrapper> store = new ConcurrentHashMap<>();
    private final AtomicLong accessCounter = new AtomicLong(0);

    public DataStore() {
        startCleanerThread();
    }

    public void set(String key, String value, long ttlSeconds) {
        long expiry = (ttlSeconds == Long.MAX_VALUE)
                ? Long.MAX_VALUE
                : System.currentTimeMillis() + ttlSeconds * 1000;

        store.put(key, new ValueWrapper(value, expiry));
        evictIfNeeded();
    }

    public String get(String key) {
        ValueWrapper wrapper = store.get(key);
        if (wrapper == null) return null;

        if (System.currentTimeMillis() > wrapper.expiryTime) {
            store.remove(key);
            return null;
        }

        wrapper.lastAccessed = accessCounter.incrementAndGet();
        return wrapper.value;
    }

    public boolean delete(String key) {
        return store.remove(key) != null;
    }

    public boolean exists(String key) {
        ValueWrapper wrapper = store.get(key);
        if (wrapper == null) return false;

        if (System.currentTimeMillis() > wrapper.expiryTime) {
            store.remove(key);
            return false;
        }
        return true;
    }

    public long increment(String key) {
        return store.compute(key, (k, wrapper) -> {
            if (wrapper == null) {
                return new ValueWrapper("1", Long.MAX_VALUE);
            }

            try {
                long value = Long.parseLong(wrapper.value) + 1;
                return new ValueWrapper(String.valueOf(value), wrapper.expiryTime);
            } catch (NumberFormatException e) {
                throw new RuntimeException("Value is not an integer");
            }
        }).getLongValue();
    }

    private void evictIfNeeded() {
        if (store.size() > MAX_SIZE) {
            store.entrySet().stream()
                    .min((e1, e2) -> Long.compare(e1.getValue().lastAccessed, e2.getValue().lastAccessed))
                    .ifPresent(entry -> store.remove(entry.getKey()));
        }
    }

    private void startCleanerThread() {
        Thread cleaner = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(1000);
                    
                    String[] keys = store.keySet().toArray(new String[0]);
                    int samplesToCheck = Math.min(20, keys.length);
                    
                    for (int i = 0; i < samplesToCheck; i++) {
                        String key = keys[ThreadLocalRandom.current().nextInt(keys.length)];
                        ValueWrapper wrapper = store.get(key);
                        
                        if (wrapper != null && System.currentTimeMillis() > wrapper.expiryTime) {
                            store.remove(key);
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });

        cleaner.setDaemon(true);
        cleaner.start();
    }
}