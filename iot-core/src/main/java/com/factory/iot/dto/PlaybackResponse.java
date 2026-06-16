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
public class PlaybackResponse {

    private String machineId;
    private Long startTime;
    private Long endTime;
    private Long currentTime;
    private Integer speed;
    private Boolean isPlaying;
    
    private Map<String, SensorSnapshot> sensors;
    private List<TimelineEvent> events;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SensorSnapshot {
        private String sensorId;
        private String sensorName;
        private String sensorType;
        private Double value;
        private String unit;
        private Double minValue;
        private Double maxValue;
        private Double avgValue;
        private String status;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TimelineEvent {
        private Long timestamp;
        private String type;
        private String level;
        private String message;
        private String sensorId;
        private Double value;
    }
}
