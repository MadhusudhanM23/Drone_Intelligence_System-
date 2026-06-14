package com.drone.backend.util;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CsvReader {

    public static List<Map<String, String>> readCsv(String filePath) {
        List<Map<String, String>> records = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line = br.readLine();
            if (line == null) {
                return records;
            }
            String[] headers = parseCsvLine(line);
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] values = parseCsvLine(line);
                Map<String, String> record = new HashMap<>();
                for (int i = 0; i < headers.length; i++) {
                    String header = headers[i].trim();
                    String value = (i < values.length) ? values[i].trim() : "";
                    record.put(header, value);
                }
                records.add(record);
            }
        } catch (IOException e) {
            System.err.println("Error reading CSV file " + filePath + ": " + e.getMessage());
        }
        return records;
    }

    private static String[] parseCsvLine(String line) {
        // Simple CSV line parser handling basic quotes if needed, otherwise split by comma
        if (!line.contains("\"")) {
            return line.split(",");
        }
        List<String> tokens = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                tokens.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        tokens.add(sb.toString());
        return tokens.toArray(new String[0]);
    }
}
