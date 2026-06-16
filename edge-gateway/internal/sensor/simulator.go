package sensor

import (
	"edge-gateway/config"
	"math"
	"math/rand"
	"sync"
	"time"
)

type TelemetryData struct {
	SensorID   string  `json:"sensorId"`
	SensorType string  `json:"sensorType"`
	Value      float64 `json:"value"`
	Timestamp  int64   `json:"timestamp,omitempty"`
	Unit       string  `json:"unit,omitempty"`
}

type SensorSimulator struct {
	config      *config.Config
	mu          sync.RWMutex
	currentVals map[string]float64
	vibBuffer   []TelemetryData
	vibBufferMu sync.Mutex
	running     bool
	stopChan    chan struct{}
	rand        *rand.Rand
}

var tempSensors = []string{
	"temp_barrel_1", "temp_barrel_2", "temp_barrel_3",
	"temp_nozzle", "temp_mold_1", "temp_mold_2",
	"temp_hydraulic_oil", "temp_motor",
}

var pressureSensors = []string{
	"pressure_injection", "pressure_holding",
	"pressure_back", "pressure_clamp",
}

var vibrationSensors = []string{
	"vibration_injection_unit", "vibration_clamp_unit",
	"vibration_hydraulic_pump", "vibration_motor",
}

func NewSensorSimulator(cfg *config.Config) *SensorSimulator {
	s := &SensorSimulator{
		config:      cfg,
		currentVals: make(map[string]float64),
		vibBuffer:   make([]TelemetryData, 0),
		stopChan:    make(chan struct{}),
		rand:        rand.New(rand.NewSource(time.Now().UnixNano())),
	}

	for _, id := range tempSensors {
		s.currentVals[id] = cfg.TemperatureMin + s.rand.Float64()*(cfg.TemperatureMax-cfg.TemperatureMin)*0.5
	}
	for _, id := range pressureSensors {
		s.currentVals[id] = cfg.PressureMin + s.rand.Float64()*(cfg.PressureMax-cfg.PressureMin)*0.5
	}
	for _, id := range vibrationSensors {
		s.currentVals[id] = cfg.VibrationMin + s.rand.Float64()*(cfg.VibrationMax-cfg.VibrationMin)*0.5
	}

	return s
}

func (s *SensorSimulator) Start() {
	s.running = true

	go s.sampleTemperature()
	go s.samplePressure()
	go s.sampleVibration()
}

func (s *SensorSimulator) Stop() {
	s.running = false
	close(s.stopChan)
}

func (s *SensorSimulator) sampleTemperature() {
	ticker := time.NewTicker(500 * time.Millisecond)
	defer ticker.Stop()

	for {
		select {
		case <-s.stopChan:
			return
		case <-ticker.C:
			s.mu.Lock()
			for _, id := range tempSensors {
				current := s.currentVals[id]
				delta := (s.rand.Float64() - 0.5) * 3.0
				newVal := math.Max(s.config.TemperatureMin, math.Min(s.config.TemperatureMax, current+delta))
				s.currentVals[id] = newVal
			}
			s.mu.Unlock()
		}
	}
}

func (s *SensorSimulator) samplePressure() {
	ticker := time.NewTicker(500 * time.Millisecond)
	defer ticker.Stop()

	for {
		select {
		case <-s.stopChan:
			return
		case <-ticker.C:
			s.mu.Lock()
			for _, id := range pressureSensors {
				current := s.currentVals[id]
				delta := (s.rand.Float64() - 0.5) * 15.0
				newVal := math.Max(s.config.PressureMin, math.Min(s.config.PressureMax, current+delta))
				s.currentVals[id] = newVal
			}
			s.mu.Unlock()
		}
	}
}

func (s *SensorSimulator) sampleVibration() {
	sampleInterval := time.Second / time.Duration(s.config.VibrationSampleRate)
	ticker := time.NewTicker(sampleInterval)
	defer ticker.Stop()

	phase := 0.0
	freq := 5.0

	for {
		select {
		case <-s.stopChan:
			return
		case <-ticker.C:
			now := time.Now().UnixNano() / int64(time.Millisecond)
			phase += 2 * math.Pi * freq / float64(s.config.VibrationSampleRate)
			if phase > 2*math.Pi {
				phase -= 2 * math.Pi
			}

			s.vibBufferMu.Lock()
			s.mu.RLock()
			for _, id := range vibrationSensors {
				base := s.currentVals[id]
				noise := (s.rand.Float64() - 0.5) * 2.0
				wave := math.Sin(phase) * base * 0.3
				value := base + wave + noise
				value = math.Max(s.config.VibrationMin, math.Min(s.config.VibrationMax, value))

				s.vibBuffer = append(s.vibBuffer, TelemetryData{
					SensorID:   id,
					SensorType: "vibration",
					Value:      value,
					Timestamp:  now,
					Unit:       "mm/s",
				})
			}
			s.mu.RUnlock()
			s.vibBufferMu.Unlock()
		}
	}
}

func (s *SensorSimulator) GetTemperatureData() []TelemetryData {
	s.mu.RLock()
	defer s.mu.RUnlock()

	now := time.Now().UnixNano() / int64(time.Millisecond)
	data := make([]TelemetryData, 0, len(tempSensors))

	for _, id := range tempSensors {
		data = append(data, TelemetryData{
			SensorID:   id,
			SensorType: "temperature",
			Value:      s.currentVals[id],
			Timestamp:  now,
			Unit:       "°C",
		})
	}

	return data
}

func (s *SensorSimulator) GetPressureData() []TelemetryData {
	s.mu.RLock()
	defer s.mu.RUnlock()

	now := time.Now().UnixNano() / int64(time.Millisecond)
	data := make([]TelemetryData, 0, len(pressureSensors))

	for _, id := range pressureSensors {
		data = append(data, TelemetryData{
			SensorID:   id,
			SensorType: "pressure",
			Value:      s.currentVals[id],
			Timestamp:  now,
			Unit:       "bar",
		})
	}

	return data
}

func (s *SensorSimulator) GetAndClearVibrationBuffer() []TelemetryData {
	s.vibBufferMu.Lock()
	defer s.vibBufferMu.Unlock()

	data := make([]TelemetryData, len(s.vibBuffer))
	copy(data, s.vibBuffer)
	s.vibBuffer = s.vibBuffer[:0]

	return data
}

func (s *SensorSimulator) GetAllCurrentData() []TelemetryData {
	data := make([]TelemetryData, 0)
	data = append(data, s.GetTemperatureData()...)
	data = append(data, s.GetPressureData()...)

	vibData := s.GetAndClearVibrationBuffer()
	if len(vibData) > 0 {
		compressed := compressVibrationData(vibData)
		data = append(data, compressed...)
	}

	return data
}

func compressVibrationData(data []TelemetryData) []TelemetryData {
	if len(data) == 0 {
		return data
	}

	sensorGroups := make(map[string][]TelemetryData)
	for _, d := range data {
		sensorGroups[d.SensorID] = append(sensorGroups[d.SensorID], d)
	}

	result := make([]TelemetryData, 0)
	for sensorID, readings := range sensorGroups {
		if len(readings) == 0 {
			continue
		}

		var sum, max, min float64
		sum = 0
		max = -1e9
		min = 1e9

		for _, r := range readings {
			sum += r.Value
			if r.Value > max {
				max = r.Value
			}
			if r.Value < min {
				min = r.Value
			}
		}

		avg := sum / float64(len(readings))
		lastReading := readings[len(readings)-1]

		result = append(result, TelemetryData{
			SensorID:   sensorID,
			SensorType: "vibration",
			Value:      avg,
			Timestamp:  lastReading.Timestamp,
			Unit:       "mm/s",
		})
		_ = max
		_ = min
	}

	return result
}
