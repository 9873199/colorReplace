package com.colorreplace.controller;

import com.colorreplace.entity.HistoryRecord;
import com.colorreplace.service.HistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/history")
public class HistoryController {

    @Autowired
    private HistoryService historyService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getRecentHistory(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        Map<String, Object> response = new HashMap<>();
        List<HistoryRecord> history = historyService.getRecentHistory(limit);
        
        response.put("success", true);
        response.put("total", history.size());
        response.put("records", history);
        
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteHistory(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            historyService.deleteHistory(id);
            response.put("success", true);
            response.put("message", "History record deleted: " + id);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @DeleteMapping("/all")
    public ResponseEntity<Map<String, Object>> deleteAllHistory() {
        Map<String, Object> response = new HashMap<>();
        try {
            historyService.deleteAllHistory();
            response.put("success", true);
            response.put("message", "All history records deleted");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
