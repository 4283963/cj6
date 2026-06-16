package gateway

import (
	"bytes"
	"edge-gateway/config"
	"edge-gateway/sensor"
	"encoding/json"
	"fmt"
	"log"
	"net/http"
	"sync"
	"time"
)

type TelemetryPayload struct {
	MachineID string                 `json:"machineId"`
	Data      []sensor.TelemetryData `json:"data"`
}

type Gateway struct {
	config   *config.Config
	client   *http.Client
	running  bool
	stopChan chan struct{}
	wg       sync.WaitGroup
	stats    *GatewayStats
	statsMu  sync.Mutex
}

type GatewayStats struct {
	TotalPushes   int64
	SuccessPushes int64
	FailedPushes  int64
	TotalDataSize int64
	StartTime     time.Time
}

func NewGateway(cfg *config.Config) *Gateway {
	return &Gateway{
		config: cfg,
		client: &http.Client{
			Timeout: 10 * time.Second,
			Transport: &http.Transport{
				MaxIdleConns:       10,
				IdleConnTimeout:    30 * time.Second,
				DisableCompression: false,
			},
		},
		stopChan: make(chan struct{}),
		stats: &GatewayStats{
			StartTime: time.Now(),
		},
	}
}

func (g *Gateway) Start(sim *sensor.SensorSimulator) {
	g.running = true
	log.Println("网关已启动，开始推送遥测数据...")

	ticker := time.NewTicker(time.Duration(g.config.PushIntervalMs) * time.Millisecond)
	defer ticker.Stop()

	for {
		select {
		case <-g.stopChan:
			log.Println("网关停止中...")
			return
		case <-ticker.C:
			g.pushTelemetry(sim)
		}
	}
}

func (g *Gateway) Stop() {
	g.running = false
	close(g.stopChan)
	g.wg.Wait()
}

func (g *Gateway) pushTelemetry(sim *sensor.SensorSimulator) {
	data := sim.GetAllCurrentData()
	if len(data) == 0 {
		return
	}

	payload := TelemetryPayload{
		MachineID: g.config.MachineID,
		Data:      data,
	}

	jsonData, err := json.Marshal(payload)
	if err != nil {
		log.Printf("JSON序列化失败: %v", err)
		g.recordFailure()
		return
	}

	url := fmt.Sprintf("%s/api/v1/twin/telemetry", g.config.ServerURL)

	req, err := http.NewRequest("PUT", url, bytes.NewBuffer(jsonData))
	if err != nil {
		log.Printf("创建HTTP请求失败: %v", err)
		g.recordFailure()
		return
	}

	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("User-Agent", "Edge-Gateway/1.0")
	req.Header.Set("X-Machine-ID", g.config.MachineID)

	startTime := time.Now()
	resp, err := g.client.Do(req)
	duration := time.Since(startTime)

	g.statsMu.Lock()
	g.stats.TotalPushes++
	g.stats.TotalDataSize += int64(len(jsonData))
	g.statsMu.Unlock()

	if err != nil {
		log.Printf("推送失败 (耗时: %v): %v", duration, err)
		g.recordFailure()
		return
	}
	defer resp.Body.Close()

	if resp.StatusCode >= 200 && resp.StatusCode < 300 {
		g.statsMu.Lock()
		g.stats.SuccessPushes++
		g.statsMu.Unlock()
		log.Printf("推送成功 | 状态: %d | 数据点: %d | 大小: %d bytes | 耗时: %v",
			resp.StatusCode, len(data), len(jsonData), duration)
	} else {
		g.recordFailure()
		log.Printf("推送失败 | 状态码: %d | 数据点: %d", resp.StatusCode, len(data))
	}
}

func (g *Gateway) recordFailure() {
	g.statsMu.Lock()
	defer g.statsMu.Unlock()
	g.stats.FailedPushes++
}

func (g *Gateway) GetStats() GatewayStats {
	g.statsMu.Lock()
	defer g.statsMu.Unlock()
	return *g.stats
}
