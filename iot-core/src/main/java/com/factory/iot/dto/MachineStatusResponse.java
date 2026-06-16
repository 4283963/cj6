package com.factory.iot.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MachineStatusResponse {

    private String machineId;
    private String machineName;
    private String status;
    private Map<String, SensorData> temperatureSensors;
    private Map<String, SensorData> pressureSensors;
    private Map<String, SensorData> vibrationSensors;
    private Long lastUpdateTime;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SensorData {
        private String sensorId;
        private String sensorName;
        private Double value;
        private String unit;
        private Long timestamp;
        private Double minValue;
        private Double maxValue;
    }
}
