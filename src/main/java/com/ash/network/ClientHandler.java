package com.ash.network;

import com.ash.core.AOFLogger;
import com.ash.core.CommandProcessor;
import com.ash.core.DataStore;
import com.ash.core.RespParser;
import com.ash.model.Command;

import java.io.*;
import java.net.Socket;

public class ClientHandler {

    private final Socket client;
    private final CommandProcessor processor;
    private final RespParser parser;
    private final AOFLogger logger;

    public ClientHandler(Socket client, DataStore dataStore) {
        this.client = client;
        this.logger = new AOFLogger();
        this.processor = new CommandProcessor(dataStore, logger);
        this.parser = new RespParser();
    }

    public void handle() throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(client.getInputStream()));
             PrintWriter writer = new PrintWriter(client.getOutputStream(), true)) {

            while (!client.isClosed()) {
                Command command = parser.parse(reader);
                if (command == null) break;

                String response = processor.process(command);
                writer.print(response);
                writer.flush();

                if (command.getName().equalsIgnoreCase("QUIT")) {
                    break;
                }
            }
        } finally {
            if (!client.isClosed()) {
                client.close();
            }
            logger.shutdown();
            System.out.println("Client disconnected");
        }
    }
}