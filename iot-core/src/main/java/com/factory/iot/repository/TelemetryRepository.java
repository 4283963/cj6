package com.factory.iot.repository;

import com.factory.iot.entity.TelemetryData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TelemetryRepository extends JpaRepository<TelemetryData, Long> {

    @Query("SELECT t FROM TelemetryData t WHERE t.machineId = :machineId AND t.sensorId = :sensorId ORDER BY t.timestamp DESC LIMIT 1")
    Optional<TelemetryData> findLatestByMachineIdAndSensorId(
            @Param("machineId") String machineId,
            @Param("sensorId") String sensorId);

    @Query("SELECT t FROM TelemetryData t WHERE t.machineId = :machineId AND t.sensorType = :sensorType ORDER BY t.timestamp DESC")
    List<TelemetryData> findByMachineIdAndSensorTypeOrderByTimestampDesc(
            @Param("machineId") String machineId,
            @Param("sensorType") String sensorType);

    @Query("SELECT t FROM TelemetryData t WHERE t.machineId = :machineId AND t.timestamp >= :startTime ORDER BY t.timestamp ASC")
    List<TelemetryData> findByMachineIdAndTimestampAfter(
            @Param("machineId") String machineId,
            @Param("startTime") LocalDateTime startTime);

    @Query("SELECT t FROM TelemetryData t WHERE t.machineId = :machineId AND t.sensorType = :sensorType AND t.timestamp >= :startTime ORDER BY t.timestamp ASC")
    List<TelemetryData> findByMachineIdAndSensorTypeAndTimestampAfter(
            @Param("machineId") String machineId,
            @Param("sensorType") String sensorType,
            @Param("startTime") LocalDateTime startTime);

    List<TelemetryData> findByMachineIdOrderByTimestampDesc(String machineId);

    @Query("SELECT t FROM TelemetryData t WHERE t.machineId = :machineId AND t.timestamp >= :startTime AND t.timestamp <= :endTime ORDER BY t.timestamp ASC")
    List<TelemetryData> findByMachineIdAndTimestampBetweenOrderByTimestampAsc(
            @Param("machineId") String machineId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query("SELECT t FROM TelemetryData t WHERE t.machineId = :machineId AND t.sensorType = :sensorType AND t.timestamp >= :startTime AND t.timestamp <= :endTime ORDER BY t.timestamp ASC")
    List<TelemetryData> findByMachineIdAndSensorTypeAndTimestampBetweenOrderByTimestampAsc(
            @Param("machineId") String machineId,
            @Param("sensorType") String sensorType,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
}
