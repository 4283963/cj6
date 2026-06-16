package main

import (
	"edge-gateway/config"
	"edge-gateway/gateway"
	"edge-gateway/sensor"
	"fmt"
	"log"
	"os"
	"os/signal"
	"syscall"
)

func main() {
	cfg := config.LoadConfig()

	fmt.Println("========================================")
	fmt.Println("  注塑机边缘网关 - Edge Gateway")
	fmt.Println("========================================")
	fmt.Printf("机器ID: %s\n", cfg.MachineID)
	fmt.Printf("服务端地址: %s\n", cfg.ServerURL)
	fmt.Printf("推送间隔: %dms\n", cfg.PushIntervalMs)
	fmt.Printf("振动采样率: %dHz\n", cfg.VibrationSampleRate)
	fmt.Println("========================================")

	sensorSim := sensor.NewSensorSimulator(cfg)
	gw := gateway.NewGateway(cfg)

	go sensorSim.Start()
	go gw.Start(sensorSim)

	sigChan := make(chan os.Signal, 1)
	signal.Notify(sigChan, syscall.SIGINT, syscall.SIGTERM)
	<-sigChan

	log.Println("正在关闭边缘网关...")
	sensorSim.Stop()
	gw.Stop()
	log.Println("边缘网关已停止")
}

func init() {
	log.SetOutput(os.Stdout)
	log.SetFlags(log.Ldate | log.Ltime | log.Lmicroseconds)
}
