package com.factory.iot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TelemetryRequest {

    @NotBlank(message = "机器ID不能为空")
    private String machineId;

    @NotNull(message = "遥测数据不能为空")
    private List<TelemetryItem> data;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TelemetryItem {
        @NotBlank(message = "传感器ID不能为空")
        private String sensorId;

        @NotBlank(message = "传感器类型不能为空")
        private String sensorType;

        @NotNull(message = "数值不能为空")
        private Double value;

        private Long timestamp;

        private String unit;
    }
}
