package com.factory.iot.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TelemetryHistoryResponse {

    private String machineId;
    private String sensorType;
    private Integer minutes;
    private Map<String, SensorHistoryData> sensors;
    private Long queryTime;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SensorHistoryData {
        private String sensorId;
        private String sensorName;
        private String unit;
        private List<DataPoint> dataPoints;
        private Integer dataCount;
        private Double minValue;
        private Double maxValue;
        private Double avgValue;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DataPoint {
        private Long timestamp;
        private Double value;
    }
}
