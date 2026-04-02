package com.ash;

import java.io.*;
import java.net.Socket;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class AutoTest {

    private static final String HOST = "localhost";
    private static final int PORT = 6379;
    private static final int NUM_CLIENTS = 5;
    private static final int OPERATIONS_PER_CLIENT = 20;

    public static void main(String[] args) {
        AutoTest test = new AutoTest();
        
        System.out.println("Starting Redis Clone Tests");
        System.out.println("Clients: " + NUM_CLIENTS);
        System.out.println("Operations per client: " + OPERATIONS_PER_CLIENT);
        System.out.println();
        
        try {
            test.runBasicTests();
            test.runConcurrentTests();
            System.out.println("All tests completed successfully");
        } catch (Exception e) {
            System.err.println("Test failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void runBasicTests() throws Exception {
        System.out.println("Running basic functionality tests...");
        
        testPing();
        testSetGet();
        testIncrement();
        testExistsDelete();
        testErrors();
        
        System.out.println("Basic tests passed");
    }

    private void runConcurrentTests() throws Exception {
        System.out.println("Running concurrent tests...");
        
        ExecutorService executor = Executors.newFixedThreadPool(NUM_CLIENTS);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);
        
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < NUM_CLIENTS; i++) {
            final int clientId = i;
            executor.submit(() -> {
                try {
                    runClientOperations(clientId, successCount, errorCount);
                } catch (Exception e) {
                    System.err.println("Client " + clientId + " failed: " + e.getMessage());
                    errorCount.incrementAndGet();
                }
            });
        }
        
        executor.shutdown();
        executor.awaitTermination(30, TimeUnit.SECONDS);
        
        long duration = System.currentTimeMillis() - startTime;
        
        System.out.println("Concurrent test results:");
        System.out.println("Duration: " + duration + "ms");
        System.out.println("Successful operations: " + successCount.get());
        System.out.println("Failed operations: " + errorCount.get());
        System.out.println("Operations per second: " + (successCount.get() * 1000.0 / duration));
        
        if (errorCount.get() > 0) {
            throw new RuntimeException("Some concurrent operations failed");
        }
    }

    private void runClientOperations(int clientId, AtomicInteger successCount, AtomicInteger errorCount) {
        try (Socket socket = new Socket(HOST, PORT)) {
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            for (int i = 0; i < OPERATIONS_PER_CLIENT; i++) {
                String key = "client" + clientId + "_key" + i;
                String value = "value" + i;

                if (performSetGet(out, in, key, value)) {
                    successCount.addAndGet(2);
                } else {
                    errorCount.incrementAndGet();
                }

                if (i % 5 == 0 && performIncrement(out, in, "counter" + clientId)) {
                    successCount.incrementAndGet();
                } else if (i % 5 == 0) {
                    errorCount.incrementAndGet();
                }
            }
        } catch (Exception e) {
            errorCount.addAndGet(OPERATIONS_PER_CLIENT * 2);
        }
    }

    private boolean performSetGet(PrintWriter out, BufferedReader in, String key, String value) throws IOException {
        String setCmd = String.format("*3\r\n$3\r\nSET\r\n$%d\r\n%s\r\n$%d\r\n%s\r\n", 
                                    key.length(), key, value.length(), value);
        out.print(setCmd);
        out.flush();
        
        if (!"+OK".equals(in.readLine())) return false;

        String getCmd = String.format("*2\r\n$3\r\nGET\r\n$%d\r\n%s\r\n", key.length(), key);
        out.print(getCmd);
        out.flush();
        
        String response = in.readLine();
        if (response.startsWith("$")) {
            int length = Integer.parseInt(response.substring(1));
            if (length > 0) {
                String data = in.readLine();
                return value.equals(data);
            }
        }
        return false;
    }

    private boolean performIncrement(PrintWriter out, BufferedReader in, String key) throws IOException {
        String cmd = String.format("*2\r\n$4\r\nINCR\r\n$%d\r\n%s\r\n", key.length(), key);
        out.print(cmd);
        out.flush();
        
        String response = in.readLine();
        return response.startsWith(":");
    }

    private void testPing() throws Exception {
        try (Socket socket = new Socket(HOST, PORT)) {
            String response = sendCommand(socket, "*1\r\n$4\r\nPING\r\n");
            if (!response.equals("+PONG\r\n")) {
                throw new AssertionError("PING test failed: " + response);
            }
        }
    }

    private void testSetGet() throws Exception {
        try (Socket socket = new Socket(HOST, PORT)) {
            String setResponse = sendCommand(socket, "*3\r\n$3\r\nSET\r\n$4\r\ntest\r\n$5\r\nvalue\r\n");
            if (!setResponse.equals("+OK\r\n")) {
                throw new AssertionError("SET test failed: " + setResponse);
            }
            
            String getResponse = sendCommand(socket, "*2\r\n$3\r\nGET\r\n$4\r\ntest\r\n");
            if (!getResponse.equals("$5\r\nvalue\r\n")) {
                throw new AssertionError("GET test failed: " + getResponse);
            }
        }
    }

    private void testIncrement() throws Exception {
        try (Socket socket = new Socket(HOST, PORT)) {
            sendCommand(socket, "*3\r\n$3\r\nSET\r\n$7\r\ncounter\r\n$2\r\n10\r\n");
            
            String incr1 = sendCommand(socket, "*2\r\n$4\r\nINCR\r\n$7\r\ncounter\r\n");
            if (!incr1.equals(":11\r\n")) {
                throw new AssertionError("INCR test failed: " + incr1);
            }
        }
    }

    private void testExistsDelete() throws Exception {
        try (Socket socket = new Socket(HOST, PORT)) {
            sendCommand(socket, "*3\r\n$3\r\nSET\r\n$7\r\ntestkey\r\n$9\r\ntestvalue\r\n");
            
            String exists1 = sendCommand(socket, "*2\r\n$6\r\nEXISTS\r\n$7\r\ntestkey\r\n");
            if (!exists1.equals(":1\r\n")) {
                throw new AssertionError("EXISTS test failed: " + exists1);
            }
            
            String del = sendCommand(socket, "*2\r\n$3\r\nDEL\r\n$7\r\ntestkey\r\n");
            if (!del.equals(":1\r\n")) {
                throw new AssertionError("DELETE test failed: " + del);
            }
        }
    }

    private void testErrors() throws Exception {
        try (Socket socket = new Socket(HOST, PORT)) {
            String error1 = sendCommand(socket, "*1\r\n$3\r\nGET\r\n");
            if (!error1.startsWith("-ERR")) {
                throw new AssertionError("Error handling test failed: " + error1);
            }
        }
    }

    private String sendCommand(Socket socket, String command) throws IOException {
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        
        out.print(command);
        out.flush();
        
        StringBuilder response = new StringBuilder();
        String line = in.readLine();
        
        if (line.startsWith("+") || line.startsWith("-") || line.startsWith(":")) {
            response.append(line).append("\r\n");
        } else if (line.startsWith("$")) {
            response.append(line).append("\r\n");
            int length = Integer.parseInt(line.substring(1));
            if (length >= 0) {
                String data = in.readLine();
                response.append(data).append("\r\n");
            }
        }
        
        return response.toString();
    }
}