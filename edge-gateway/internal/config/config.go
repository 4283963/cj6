package config

import (
	"os"
	"strconv"
)

type Config struct {
	MachineID           string
	ServerURL           string
	PushIntervalMs      int
	VibrationSampleRate int
	TemperatureMin      float64
	TemperatureMax      float64
	PressureMin         float64
	PressureMax         float64
	VibrationMin        float64
	VibrationMax        float64
	EnableCompression   bool
}

func LoadConfig() *Config {
	return &Config{
		MachineID:           getEnv("MACHINE_ID", "INJ-MACHINE-001"),
		ServerURL:           getEnv("SERVER_URL", "http://localhost:8080"),
		PushIntervalMs:      getEnvInt("PUSH_INTERVAL_MS", 2000),
		VibrationSampleRate: getEnvInt("VIBRATION_SAMPLE_RATE", 100),
		TemperatureMin:      getEnvFloat("TEMP_MIN", 20.0),
		TemperatureMax:      getEnvFloat("TEMP_MAX", 200.0),
		PressureMin:         getEnvFloat("PRESSURE_MIN", 0.0),
		PressureMax:         getEnvFloat("PRESSURE_MAX", 300.0),
		VibrationMin:        getEnvFloat("VIBRATION_MIN", 0.0),
		VibrationMax:        getEnvFloat("VIBRATION_MAX", 50.0),
		EnableCompression:   getEnvBool("ENABLE_COMPRESSION", true),
	}
}

func getEnv(key, defaultValue string) string {
	if value, exists := os.LookupEnv(key); exists {
		return value
	}
	return defaultValue
}

func getEnvInt(key string, defaultValue int) int {
	if value, exists := os.LookupEnv(key); exists {
		if intValue, err := strconv.Atoi(value); err == nil {
			return intValue
		}
	}
	return defaultValue
}

func getEnvFloat(key string, defaultValue float64) float64 {
	if value, exists := os.LookupEnv(key); exists {
		if floatValue, err := strconv.ParseFloat(value, 64); err == nil {
			return floatValue
		}
	}
	return defaultValue
}

func getEnvBool(key string, defaultValue bool) bool {
	if value, exists := os.LookupEnv(key); exists {
		if boolValue, err := strconv.ParseBool(value); err == nil {
			return boolValue
		}
	}
	return defaultValue
}
