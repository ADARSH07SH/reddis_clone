package com.ash;

import com.ash.core.DataStore;
import com.ash.network.ClientHandler;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.*;

public class Server {

    public static void main(String[] args) throws IOException {
        DataStore dataStore = new DataStore();

        try (BufferedReader reader = new BufferedReader(new FileReader("aof.log"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(" ");
                if (parts.length >= 3 && parts[0].equals("SET")) {
                    if (parts.length == 5 && parts[3].equals("EX")) {
                        long ttl = Long.parseLong(parts[4]);
                        dataStore.set(parts[1], parts[2], ttl);
                    } else {
                        dataStore.set(parts[1], parts[2], Long.MAX_VALUE);
                    }
                }
            }
        } catch (FileNotFoundException e) {
            System.out.println("No AOF file found, starting fresh...");
        }

        try (ServerSocket server = new ServerSocket(6379)) {
            System.out.println("Server running on port 6379");

            ExecutorService pool = new ThreadPoolExecutor(
                    5,
                    10,
                    60,
                    TimeUnit.SECONDS,
                    new ArrayBlockingQueue<>(100),
                    new ThreadPoolExecutor.CallerRunsPolicy()
            );

            Runtime.getRuntime().addShutdownHook(new Thread(pool::shutdown));

            while (true) {
                Socket client = server.accept();
                System.out.println("Client connected: " + client.getRemoteSocketAddress());

                pool.submit(() -> {
                    try {
                        new ClientHandler(client, dataStore).handle();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            }
        }
    }
}
