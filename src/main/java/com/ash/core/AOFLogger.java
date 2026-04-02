package com.ash.core;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class AOFLogger {

    private final String filePath = "aof.log";
    private final BlockingQueue<String> logQueue = new LinkedBlockingQueue<>();
    private volatile boolean running = true;

    public AOFLogger() {
        Thread loggerThread = new Thread(this::processLogs);
        loggerThread.setDaemon(true);
        loggerThread.start();
    }

    public void log(String command) {
        if (running) {
            logQueue.offer(command);
        }
    }

    private void processLogs() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath, true))) {
            while (running || !logQueue.isEmpty()) {
                String command = logQueue.poll();
                if (command != null) {
                    writer.write(command);
                    writer.newLine();
                    writer.flush();
                } else {
                    Thread.sleep(10);
                }
            }
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }

    public void shutdown() {
        running = false;
    }
}
