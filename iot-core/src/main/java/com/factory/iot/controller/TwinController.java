package com.factory.iot.controller;

import com.factory.iot.common.Result;
import com.factory.iot.dto.MachineStatusResponse;
import com.factory.iot.dto.PlaybackResponse;
import com.factory.iot.dto.TelemetryHistoryResponse;
import com.factory.iot.dto.TelemetryRequest;
import com.factory.iot.entity.TelemetryData;
import com.factory.iot.service.TelemetryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/twin")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TwinController {

    private final TelemetryService telemetryService;

    @PutMapping("/telemetry")
    public Result<Void> receiveTelemetry(
            @Validated @RequestBody TelemetryRequest request) {
        log.info("接收到遥测数据: machineId={}, dataCount={}",
                request.getMachineId(), request.getData().size());

        telemetryService.saveTelemetry(request);

        return Result.success("遥测数据已接收", null);
    }

    @GetMapping("/machine/{machineId}/status")
    public Result<MachineStatusResponse> getMachineStatus(
            @PathVariable String machineId) {
        log.debug("查询机器状态: machineId={}", machineId);
        MachineStatusResponse status = telemetryService.getMachineStatus(machineId);
        return Result.success(status);
    }

    @GetMapping("/machine/status")
    public Result<MachineStatusResponse> getDefaultMachineStatus() {
        log.debug("查询默认机器状态");
        MachineStatusResponse status = telemetryService.getMachineStatus(null);
        return Result.success(status);
    }

    @GetMapping("/telemetry/history")
    public Result<List<TelemetryData>> getTelemetryHistory(
            @RequestParam(required = false) String machineId,
            @RequestParam(required = false) String sensorType,
            @RequestParam(required = false, defaultValue = "30") Integer minutes) {
        log.debug("查询历史遥测数据: machineId={}, sensorType={}, minutes={}",
                machineId, sensorType, minutes);
        List<TelemetryData> history = telemetryService.getTelemetryHistory(machineId, sensorType, minutes);
        return Result.success(history);
    }

    @GetMapping("/telemetry/history/grouped")
    public Result<TelemetryHistoryResponse> getTelemetryHistoryGrouped(
            @RequestParam(required = false) String machineId,
            @RequestParam(required = false) String sensorType,
            @RequestParam(required = false, defaultValue = "30") Integer minutes) {
        log.debug("查询分组历史遥测数据: machineId={}, sensorType={}, minutes={}",
                machineId, sensorType, minutes);
        TelemetryHistoryResponse history = telemetryService.getTelemetryHistoryGrouped(machineId, sensorType, minutes);
        return Result.success(history);
    }

    @GetMapping("/playback/snapshot")
    public Result<PlaybackResponse> getPlaybackSnapshot(
            @RequestParam(required = false) String machineId,
            @RequestParam(required = false) Long timestamp,
            @RequestParam(required = false) Long startTime,
            @RequestParam(required = false) Long endTime) {
        log.debug("查询回放快照: machineId={}, timestamp={}, startTime={}, endTime={}",
                machineId, timestamp, startTime, endTime);
        PlaybackResponse snapshot = telemetryService.getPlaybackSnapshot(machineId, timestamp, startTime, endTime);
        return Result.success(snapshot);
    }

    @GetMapping("/health")
    public Result<java.util.Map<String, Object>> healthCheck() {
        java.util.Map<String, Object> health = new java.util.HashMap<>();
        health.put("status", "UP");
        health.put("service", "iot-core");
        health.put("timestamp", System.currentTimeMillis());
        return Result.success(health);
    }
}
