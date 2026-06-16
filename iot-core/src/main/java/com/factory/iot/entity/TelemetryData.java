package com.factory.iot.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "telemetry_data", indexes = {
    @Index(name = "idx_telemetry_machine_time", columnList = "machineId, timestamp"),
    @Index(name = "idx_telemetry_sensor_time", columnList = "sensorId, timestamp")
})
public class TelemetryData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String machineId;

    @Column(nullable = false, length = 64)
    private String sensorId;

    @Column(nullable = false, length = 32)
    private String sensorType;

    @Column(nullable = false)
    private Double value;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(length = 256)
    private String unit;
}
