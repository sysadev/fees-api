package com.fees.controller;

import com.fees.entity.Anomaly;
import com.fees.service.AnomalyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/anomalies")
@RequiredArgsConstructor
@Tag(name = "Anomalies", description = "Anomaly detection — negative balances, duplicate refs, overpayments")
public class AnomalyController {

    private final AnomalyService anomalyService;

    @GetMapping
    @Operation(summary = "List detected anomalies")
    public ResponseEntity<Map<String, Object>> list() {
        List<Anomaly> anomalies = anomalyService.listAnomalies();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("data", anomalies);
        result.put("total", anomalies.size());
        return ResponseEntity.ok(result);
    }
}
