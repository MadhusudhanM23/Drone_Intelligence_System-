package com.drone.backend.controller;

import com.drone.backend.util.CsvReader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.util.List;
import java.util.Map;

@RestController
public class RegulationsController {

    @GetMapping("/regulations")
    public List<Map<String, String>> getRegulations() {
        String path = "data/processed/regulations.csv";
        if (!new File(path).exists()) {
            path = "../data/processed/regulations.csv";
        }
        return CsvReader.readCsv(path);
    }
}
