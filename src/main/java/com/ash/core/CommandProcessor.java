package com.ash.core;

import com.ash.model.Command;

public class CommandProcessor {

    private DataStore dataStore;
    private AOFLogger logger;

    public CommandProcessor(DataStore dataStore, AOFLogger logger) {
        this.dataStore = dataStore;
        this.logger = logger;
    }

    public String process(Command command) {

        String cmd = command.getName().toUpperCase();
        String[] args = command.getArgs();

        switch (cmd) {

            case "PING":
                return "+PONG\r\n";

            case "SET":
                if (args.length < 2) {
                    return "-ERR wrong number of arguments\r\n";
                }

                long ttl = Long.MAX_VALUE;

                if (args.length >= 4 && args[2].equalsIgnoreCase("EX")) {
                    try {
                        ttl = Long.parseLong(args[3]);
                    } catch (Exception e) {
                        return "-ERR invalid TTL\r\n";
                    }
                }

                dataStore.set(args[0], args[1], ttl);

                if (ttl != Long.MAX_VALUE) {
                    logger.log("SET " + args[0] + " " + args[1] + " EX " + ttl);
                } else {
                    logger.log("SET " + args[0] + " " + args[1]);
                }

                return "+OK\r\n";

            case "GET":
                if (args.length < 1) {
                    return "-ERR wrong number of arguments\r\n";
                }

                String value = dataStore.get(args[0]);

                if (value == null) {
                    return "$-1\r\n";
                }

                return "$" + value.length() + "\r\n" + value + "\r\n";

            case "DEL":
                if (args.length < 1) {
                    return "-ERR wrong number of arguments\r\n";
                }

                boolean removed = dataStore.delete(args[0]);
                return ":" + (removed ? 1 : 0) + "\r\n";

            case "EXISTS":
                if (args.length < 1) {
                    return "-ERR wrong number of arguments\r\n";
                }

                boolean exists = dataStore.exists(args[0]);
                return ":" + (exists ? 1 : 0) + "\r\n";

            case "INCR":
                if (args.length < 1) {
                    return "-ERR wrong number of arguments\r\n";
                }

                try {
                    long result = dataStore.increment(args[0]);
                    return ":" + result + "\r\n";
                } catch (Exception e) {
                    return "-ERR value is not an integer\r\n";
                }

            case "QUIT":
                return "+OK\r\n";

            default:
                return "-ERR unknown command\r\n";
        }
    }
}