package com.factory.iot.service;

import com.factory.iot.dto.MachineStatusResponse;
import com.factory.iot.dto.PlaybackResponse;
import com.factory.iot.dto.TelemetryHistoryResponse;
import com.factory.iot.dto.TelemetryRequest;
import com.factory.iot.entity.TelemetryData;
import com.factory.iot.repository.TelemetryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelemetryService {

    private final TelemetryRepository telemetryRepository;

    @Value("${telemetry.machine.id}")
    private String defaultMachineId;

    @Value("${telemetry.temperature.min}")
    private double tempMin;

    @Value("${telemetry.temperature.max}")
    private double tempMax;

    @Value("${telemetry.pressure.min}")
    private double pressureMin;

    @Value("${telemetry.pressure.max}")
    private double pressureMax;

    @Value("${telemetry.vibration.min}")
    private double vibrationMin;

    @Value("${telemetry.vibration.max}")
    private double vibrationMax;

    private final Map<String, TelemetryData> latestDataCache = new ConcurrentHashMap<>();

    private static final String[] TEMP_SENSORS = {
            "temp_barrel_1", "temp_barrel_2", "temp_barrel_3",
            "temp_nozzle", "temp_mold_1", "temp_mold_2",
            "temp_hydraulic_oil", "temp_motor"
    };

    private static final String[] PRESSURE_SENSORS = {
            "pressure_injection", "pressure_holding",
            "pressure_back", "pressure_clamp"
    };

    private static final String[] VIBRATION_SENSORS = {
            "vibration_injection_unit", "vibration_clamp_unit",
            "vibration_hydraulic_pump", "vibration_motor"
    };

    private static final Map<String, String> SENSOR_NAMES = new HashMap<>();

    static {
        SENSOR_NAMES.put("temp_barrel_1", "料筒温度-1区");
        SENSOR_NAMES.put("temp_barrel_2", "料筒温度-2区");
        SENSOR_NAMES.put("temp_barrel_3", "料筒温度-3区");
        SENSOR_NAMES.put("temp_nozzle", "喷嘴温度");
        SENSOR_NAMES.put("temp_mold_1", "模具温度-前模");
        SENSOR_NAMES.put("temp_mold_2", "模具温度-后模");
        SENSOR_NAMES.put("temp_hydraulic_oil", "液压油温度");
        SENSOR_NAMES.put("temp_motor", "电机温度");

        SENSOR_NAMES.put("pressure_injection", "注射压力");
        SENSOR_NAMES.put("pressure_holding", "保压压力");
        SENSOR_NAMES.put("pressure_back", "背压");
        SENSOR_NAMES.put("pressure_clamp", "合模压力");

        SENSOR_NAMES.put("vibration_injection_unit", "注射单元振动");
        SENSOR_NAMES.put("vibration_clamp_unit", "合模单元振动");
        SENSOR_NAMES.put("vibration_hydraulic_pump", "液压泵振动");
        SENSOR_NAMES.put("vibration_motor", "电机振动");
    }

    private final Random random = new Random();
    private final Map<String, Double> currentValues = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        for (String sensor : TEMP_SENSORS) {
            currentValues.put(sensor, tempMin + random.nextDouble() * (tempMax - tempMin) * 0.5);
        }
        for (String sensor : PRESSURE_SENSORS) {
            currentValues.put(sensor, pressureMin + random.nextDouble() * (pressureMax - pressureMin) * 0.5);
        }
        for (String sensor : VIBRATION_SENSORS) {
            currentValues.put(sensor, vibrationMin + random.nextDouble() * (vibrationMax - vibrationMin) * 0.5);
        }
    }

    @Scheduled(fixedRate = 2000)
    public void simulateSensorData() {
        LocalDateTime now = LocalDateTime.now();

        for (String sensor : TEMP_SENSORS) {
            double current = currentValues.getOrDefault(sensor, (tempMin + tempMax) / 2);
            double delta = (random.nextDouble() - 0.5) * 5;
            double newValue = Math.max(tempMin, Math.min(tempMax, current + delta));
            currentValues.put(sensor, newValue);

            TelemetryData data = TelemetryData.builder()
                    .machineId(defaultMachineId)
                    .sensorId(sensor)
                    .sensorType("temperature")
                    .value(newValue)
                    .timestamp(now)
                    .unit("°C")
                    .build();
            telemetryRepository.save(data);
            latestDataCache.put(sensor, data);
        }

        for (String sensor : PRESSURE_SENSORS) {
            double current = currentValues.getOrDefault(sensor, (pressureMin + pressureMax) / 2);
            double delta = (random.nextDouble() - 0.5) * 20;
            double newValue = Math.max(pressureMin, Math.min(pressureMax, current + delta));
            currentValues.put(sensor, newValue);

            TelemetryData data = TelemetryData.builder()
                    .machineId(defaultMachineId)
                    .sensorId(sensor)
                    .sensorType("pressure")
                    .value(newValue)
                    .timestamp(now)
                    .unit("bar")
                    .build();
            telemetryRepository.save(data);
            latestDataCache.put(sensor, data);
        }

        for (String sensor : VIBRATION_SENSORS) {
            double current = currentValues.getOrDefault(sensor, (vibrationMin + vibrationMax) / 2);
            double delta = (random.nextDouble() - 0.5) * 3;
            double newValue = Math.max(vibrationMin, Math.min(vibrationMax, current + delta));
            currentValues.put(sensor, newValue);

            TelemetryData data = TelemetryData.builder()
                    .machineId(defaultMachineId)
                    .sensorId(sensor)
                    .sensorType("vibration")
                    .value(newValue)
                    .timestamp(now)
                    .unit("mm/s")
                    .build();
            telemetryRepository.save(data);
            latestDataCache.put(sensor, data);
        }

        log.debug("模拟传感器数据已生成: {} 个传感器", TEMP_SENSORS.length + PRESSURE_SENSORS.length + VIBRATION_SENSORS.length);
    }

    public void saveTelemetry(TelemetryRequest request) {
        LocalDateTime now = LocalDateTime.now();

        for (TelemetryRequest.TelemetryItem item : request.getData()) {
            LocalDateTime timestamp = item.getTimestamp() != null
                    ? LocalDateTime.ofInstant(
                            new Date(item.getTimestamp()).toInstant(),
                            ZoneId.systemDefault())
                    : now;

            TelemetryData data = TelemetryData.builder()
                    .machineId(request.getMachineId())
                    .sensorId(item.getSensorId())
                    .sensorType(item.getSensorType())
                    .value(item.getValue())
                    .timestamp(timestamp)
                    .unit(item.getUnit())
                    .build();

            telemetryRepository.save(data);
            latestDataCache.put(item.getSensorId(), data);

            if ("temperature".equals(item.getSensorType())) {
                currentValues.put(item.getSensorId(), item.getValue());
            }
        }

        log.info("遥测数据已保存: 机器ID={}, 数据条数={}", request.getMachineId(), request.getData().size());
    }

    public MachineStatusResponse getMachineStatus(String machineId) {
        String mid = (machineId != null && !machineId.isEmpty()) ? machineId : defaultMachineId;

        Map<String, MachineStatusResponse.SensorData> tempSensors = new LinkedHashMap<>();
        Map<String, MachineStatusResponse.SensorData> pressureSensors = new LinkedHashMap<>();
        Map<String, MachineStatusResponse.SensorData> vibrationSensors = new LinkedHashMap<>();

        long lastUpdate = 0;

        for (String sensorId : TEMP_SENSORS) {
            TelemetryData data = latestDataCache.get(sensorId);
            if (data != null) {
                MachineStatusResponse.SensorData sensorData = buildSensorData(data, tempMin, tempMax);
                tempSensors.put(sensorId, sensorData);
                long ts = data.getTimestamp().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                if (ts > lastUpdate) lastUpdate = ts;
            }
        }

        for (String sensorId : PRESSURE_SENSORS) {
            TelemetryData data = latestDataCache.get(sensorId);
            if (data != null) {
                MachineStatusResponse.SensorData sensorData = buildSensorData(data, pressureMin, pressureMax);
                pressureSensors.put(sensorId, sensorData);
            }
        }

        for (String sensorId : VIBRATION_SENSORS) {
            TelemetryData data = latestDataCache.get(sensorId);
            if (data != null) {
                MachineStatusResponse.SensorData sensorData = buildSensorData(data, vibrationMin, vibrationMax);
                vibrationSensors.put(sensorId, sensorData);
            }
        }

        return MachineStatusResponse.builder()
                .machineId(mid)
                .machineName("注塑机 " + mid)
                .status("running")
                .temperatureSensors(tempSensors)
                .pressureSensors(pressureSensors)
                .vibrationSensors(vibrationSensors)
                .lastUpdateTime(lastUpdate)
                .build();
    }

    private MachineStatusResponse.SensorData buildSensorData(TelemetryData data, double min, double max) {
        return MachineStatusResponse.SensorData.builder()
                .sensorId(data.getSensorId())
                .sensorName(SENSOR_NAMES.getOrDefault(data.getSensorId(), data.getSensorId()))
                .value(data.getValue())
                .unit(data.getUnit())
                .timestamp(data.getTimestamp().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                .minValue(min)
                .maxValue(max)
                .build();
    }

    public List<TelemetryData> getTelemetryHistory(String machineId, String sensorType, Integer minutes) {
        String mid = (machineId != null && !machineId.isEmpty()) ? machineId : defaultMachineId;
        int mins = (minutes != null && minutes > 0) ? minutes : 30;
        LocalDateTime startTime = LocalDateTime.now().minusMinutes(mins);

        if (sensorType != null && !sensorType.isEmpty()) {
            return telemetryRepository.findByMachineIdAndSensorTypeAndTimestampAfter(mid, sensorType, startTime);
        }
        return telemetryRepository.findByMachineIdAndTimestampAfter(mid, startTime);
    }

    public TelemetryHistoryResponse getTelemetryHistoryGrouped(String machineId, String sensorType, Integer minutes) {
        String mid = (machineId != null && !machineId.isEmpty()) ? machineId : defaultMachineId;
        int mins = (minutes != null && minutes > 0) ? minutes : 30;
        LocalDateTime startTime = LocalDateTime.now().minusMinutes(mins);

        List<TelemetryData> allData;
        if (sensorType != null && !sensorType.isEmpty()) {
            allData = telemetryRepository.findByMachineIdAndSensorTypeAndTimestampAfter(mid, sensorType, startTime);
        } else {
            allData = telemetryRepository.findByMachineIdAndTimestampAfter(mid, startTime);
        }

        Map<String, java.util.List<TelemetryData>> groupedBySensor = allData.stream()
                .collect(java.util.stream.Collectors.groupingBy(TelemetryData::getSensorId));

        Map<String, TelemetryHistoryResponse.SensorHistoryData> sensors = new LinkedHashMap<>();

        String[] sensorIds;
        if ("temperature".equals(sensorType)) {
            sensorIds = TEMP_SENSORS;
        } else if ("pressure".equals(sensorType)) {
            sensorIds = PRESSURE_SENSORS;
        } else if ("vibration".equals(sensorType)) {
            sensorIds = VIBRATION_SENSORS;
        } else {
            sensorIds = groupedBySensor.keySet().toArray(new String[0]);
        }

        for (String sensorId : sensorIds) {
            java.util.List<TelemetryData> sensorDataList = groupedBySensor.getOrDefault(sensorId, java.util.Collections.emptyList());

            java.util.List<TelemetryHistoryResponse.DataPoint> dataPoints = sensorDataList.stream()
                    .map(d -> TelemetryHistoryResponse.DataPoint.builder()
                            .timestamp(d.getTimestamp().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                            .value(d.getValue())
                            .build())
                    .collect(java.util.stream.Collectors.toList());

            double minVal = sensorDataList.stream().mapToDouble(TelemetryData::getValue).min().orElse(0);
            double maxVal = sensorDataList.stream().mapToDouble(TelemetryData::getValue).max().orElse(0);
            double avgVal = sensorDataList.stream().mapToDouble(TelemetryData::getValue).average().orElse(0);

            String unit = sensorDataList.isEmpty() ? "" : sensorDataList.get(0).getUnit();

            TelemetryHistoryResponse.SensorHistoryData sensorHistory = TelemetryHistoryResponse.SensorHistoryData.builder()
                    .sensorId(sensorId)
                    .sensorName(SENSOR_NAMES.getOrDefault(sensorId, sensorId))
                    .unit(unit)
                    .dataPoints(dataPoints)
                    .dataCount(dataPoints.size())
                    .minValue(minVal)
                    .maxValue(maxVal)
                    .avgValue(Math.round(avgVal * 100.0) / 100.0)
                    .build();

            sensors.put(sensorId, sensorHistory);
        }

        return TelemetryHistoryResponse.builder()
                .machineId(mid)
                .sensorType(sensorType)
                .minutes(mins)
                .sensors(sensors)
                .queryTime(System.currentTimeMillis())
                .build();
    }

    public PlaybackResponse getPlaybackSnapshot(String machineId, Long timestamp, Long startTime, Long endTime) {
        String mid = (machineId != null && !machineId.isEmpty()) ? machineId : defaultMachineId;
        
        LocalDateTime queryTime;
        if (timestamp != null) {
            queryTime = LocalDateTime.ofInstant(
                    new Date(timestamp).toInstant(),
                    ZoneId.systemDefault());
        } else {
            queryTime = LocalDateTime.now();
        }

        LocalDateTime startLdt;
        LocalDateTime endLdt;
        if (startTime != null && endTime != null) {
            startLdt = LocalDateTime.ofInstant(new Date(startTime).toInstant(), ZoneId.systemDefault());
            endLdt = LocalDateTime.ofInstant(new Date(endTime).toInstant(), ZoneId.systemDefault());
        } else {
            startLdt = queryTime.minusHours(1);
            endLdt = queryTime.plusHours(1);
        }

        List<TelemetryData> allData = telemetryRepository
                .findByMachineIdAndTimestampBetweenOrderByTimestampAsc(mid, startLdt, endLdt);

        Map<String, java.util.List<TelemetryData>> groupedBySensor = allData.stream()
                .collect(java.util.stream.Collectors.groupingBy(TelemetryData::getSensorId));

        Map<String, PlaybackResponse.SensorSnapshot> sensors = new LinkedHashMap<>();
        java.util.List<PlaybackResponse.TimelineEvent> events = new ArrayList<>();

        String[] allSensorIds = concatArrays(TEMP_SENSORS, PRESSURE_SENSORS, VIBRATION_SENSORS);
        
        for (String sensorId : allSensorIds) {
            java.util.List<TelemetryData> sensorDataList = groupedBySensor.getOrDefault(
                    sensorId, java.util.Collections.emptyList());

            TelemetryData currentValue = findValueAtTime(sensorDataList, queryTime);

            String sensorType = getSensorType(sensorId);
            double minVal = sensorDataList.stream().mapToDouble(TelemetryData::getValue).min().orElse(0);
            double maxVal = sensorDataList.stream().mapToDouble(TelemetryData::getValue).max().orElse(0);
            double avgVal = sensorDataList.stream().mapToDouble(TelemetryData::getValue).average().orElse(0);

            double value = currentValue != null ? currentValue.getValue() : 0;
            String status = calculateStatus(sensorType, value, minVal, maxVal);
            String unit = currentValue != null ? currentValue.getUnit() : "";

            PlaybackResponse.SensorSnapshot snapshot = PlaybackResponse.SensorSnapshot.builder()
                    .sensorId(sensorId)
                    .sensorName(SENSOR_NAMES.getOrDefault(sensorId, sensorId))
                    .sensorType(sensorType)
                    .value(value)
                    .unit(unit)
                    .minValue(minVal)
                    .maxValue(maxVal)
                    .avgValue(Math.round(avgVal * 100.0) / 100.0)
                    .status(status)
                    .build();

            sensors.put(sensorId, snapshot);

            if ("warning".equals(status) || "error".equals(status)) {
                events.add(PlaybackResponse.TimelineEvent.builder()
                        .timestamp(currentValue != null 
                                ? currentValue.getTimestamp().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                : queryTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                        .type("sensor_alert")
                        .level(status)
                        .message(SENSOR_NAMES.getOrDefault(sensorId, sensorId) + 
                                ("error".equals(status) ? " 异常" : " 预警"))
                        .sensorId(sensorId)
                        .value(value)
                        .build());
            }
        }

        return PlaybackResponse.builder()
                .machineId(mid)
                .startTime(startTime != null ? startTime : 
                        startLdt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                .endTime(endTime != null ? endTime : 
                        endLdt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                .currentTime(queryTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                .speed(1)
                .isPlaying(false)
                .sensors(sensors)
                .events(events)
                .build();
    }

    private TelemetryData findValueAtTime(java.util.List<TelemetryData> dataList, LocalDateTime targetTime) {
        if (dataList == null || dataList.isEmpty()) {
            return null;
        }

        for (int i = dataList.size() - 1; i >= 0; i--) {
            TelemetryData data = dataList.get(i);
            if (!data.getTimestamp().isAfter(targetTime)) {
                return data;
            }
        }

        return dataList.isEmpty() ? null : dataList.get(0);
    }

    private String getSensorType(String sensorId) {
        if (sensorId.startsWith("temp_")) return "temperature";
        if (sensorId.startsWith("pressure_")) return "pressure";
        if (sensorId.startsWith("vibration_")) return "vibration";
        return "unknown";
    }

    private String calculateStatus(String sensorType, double value, double min, double max) {
        if (max == min) return "normal";
        double ratio = (value - min) / (max - min);
        
        if (ratio > 0.85) return "error";
        if (ratio > 0.7) return "warning";
        return "normal";
    }

    private String[] concatArrays(String[]... arrays) {
        int totalLength = 0;
        for (String[] array : arrays) {
            totalLength += array.length;
        }
        String[] result = new String[totalLength];
        int index = 0;
        for (String[] array : arrays) {
            System.arraycopy(array, 0, result, index, array.length);
            index += array.length;
        }
        return result;
    }
}
