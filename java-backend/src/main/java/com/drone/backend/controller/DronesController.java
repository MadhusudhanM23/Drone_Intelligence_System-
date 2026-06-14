package com.drone.backend.controller;

import com.drone.backend.util.CsvReader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.util.List;
import java.util.Map;

@RestController
public class DronesController {

    @GetMapping("/drones")
    public List<Map<String, String>> getDrones() {
        // Look in data/processed/drones.csv relative to project dir or path in container
        String path = "data/processed/drones.csv";
        if (!new File(path).exists()) {
            path = "../data/processed/drones.csv";
        }
        return CsvReader.readCsv(path);
    }
}
