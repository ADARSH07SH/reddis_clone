package com.ash.core;

import com.ash.model.Command;

import java.io.BufferedReader;
import java.io.IOException;

public class RespParser {

    public Command parse(BufferedReader reader) throws IOException {

        String firstLine = reader.readLine();
        if (firstLine == null || firstLine.isEmpty()) return null;

        if (firstLine.charAt(0) != '*') {
            throw new RuntimeException("Invalid RESP format");
        }

        int count = Integer.parseInt(firstLine.substring(1));
        String[] parts = new String[count];

        for (int i = 0; i < count; i++) {
            String lenLine = reader.readLine(); // $length
            int len = Integer.parseInt(lenLine.substring(1));

            String value = reader.readLine();

            if (value.length() != len) {
                throw new RuntimeException("Invalid bulk string length");
            }

            parts[i] = value;
        }

        String name = parts[0];

        String[] args = new String[count - 1];
        System.arraycopy(parts, 1, args, 0, count - 1);

        return new Command(name, args);
    }
}