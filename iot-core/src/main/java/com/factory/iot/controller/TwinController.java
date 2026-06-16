package com.factory.iot.controller;

import com.factory.iot.dto.MachineStatusResponse;
import com.factory.iot.dto.TelemetryRequest;
import com.factory.iot.entity.TelemetryData;
import com.factory.iot.service.TelemetryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/twin")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TwinController {

    private final TelemetryService telemetryService;

    @PutMapping("/telemetry")
    public ResponseEntity<Map<String, Object>> receiveTelemetry(
            @Validated @RequestBody TelemetryRequest request) {
        log.info("接收到遥测数据: machineId={}, dataCount={}",
                request.getMachineId(), request.getData().size());

        telemetryService.saveTelemetry(request);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "遥测数据已接收");
        result.put("count", request.getData().size());
        result.put("machineId", request.getMachineId());

        return ResponseEntity.ok(result);
    }

    @GetMapping("/machine/{machineId}/status")
    public ResponseEntity<MachineStatusResponse> getMachineStatus(
            @PathVariable String machineId) {
        log.debug("查询机器状态: machineId={}", machineId);
        MachineStatusResponse status = telemetryService.getMachineStatus(machineId);
        return ResponseEntity.ok(status);
    }

    @GetMapping("/machine/status")
    public ResponseEntity<MachineStatusResponse> getDefaultMachineStatus() {
        log.debug("查询默认机器状态");
        MachineStatusResponse status = telemetryService.getMachineStatus(null);
        return ResponseEntity.ok(status);
    }

    @GetMapping("/telemetry/history")
    public ResponseEntity<List<TelemetryData>> getTelemetryHistory(
            @RequestParam(required = false) String machineId,
            @RequestParam(required = false) String sensorType,
            @RequestParam(required = false, defaultValue = "30") Integer minutes) {
        log.debug("查询历史遥测数据: machineId={}, sensorType={}, minutes={}",
                machineId, sensorType, minutes);
        List<TelemetryData> history = telemetryService.getTelemetryHistory(machineId, sensorType, minutes);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "iot-core");
        health.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(health);
    }
}
