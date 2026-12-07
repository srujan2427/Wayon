package com.wayon.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        boolean dbUp = false;
        try (Connection conn = dataSource.getConnection()) {
            dbUp = conn.isValid(2);
        } catch (Exception ignored) {
            dbUp = false;
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("service", "wayon-backend");
        res.put("status", dbUp ? "UP" : "DEGRADED");
        res.put("database", dbUp ? "CONNECTED" : "DISCONNECTED");
        res.put("timestamp", Instant.now().toString());
        return ResponseEntity.ok(res);
    }
}
