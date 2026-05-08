package main

import (
    "crypto/sha256"
    "encoding/hex"
    "encoding/json"
    "flag"
    "fmt"
    "os"
    "sync"
    "time"

    mqtt "github.com/eclipse/paho.mqtt.golang"
    "gopkg.in/yaml.v3"
)

type Config struct {
    MqttHost string `yaml:"mqttHost"`
    MqttPort int `yaml:"mqttPort"`
    Prefix string `yaml:"prefix"`
    Count int `yaml:"count"`
    HeartbeatSeconds int `yaml:"heartbeatSeconds"`
    ShadowSeconds int `yaml:"shadowSeconds"`
    Qos byte `yaml:"qos"`
}

func sha256Hex(v string) string { sum := sha256.Sum256([]byte(v)); return hex.EncodeToString(sum[:]) }

func runDevice(cfg Config, sn string, wg *sync.WaitGroup) {
    defer wg.Done()
    secret := sha256Hex(sn)[:32]
    opts := mqtt.NewClientOptions().AddBroker(fmt.Sprintf("tcp://%s:%d", cfg.MqttHost, cfg.MqttPort))
    opts.SetClientID("go-device-" + sn)
    opts.SetUsername(sn)
    opts.SetPassword(sha256Hex(secret))
    opts.SetCleanSession(false)
    opts.SetAutoReconnect(true)
    opts.OnConnect = func(c mqtt.Client) {
        fmt.Println(sn, "connected")
        c.Subscribe(fmt.Sprintf("device/%s/command", sn), cfg.Qos, func(c mqtt.Client, m mqtt.Message) {
            fmt.Println(sn, "command", string(m.Payload()))
            payload, _ := json.Marshal(map[string]any{"deviceId": sn, "status": "SUCCESS", "ts": time.Now().Unix()})
            c.Publish(fmt.Sprintf("device/%s/command/reply", sn), cfg.Qos, false, payload)
        })
    }
    client := mqtt.NewClient(opts)
    if token := client.Connect(); token.Wait() && token.Error() != nil { fmt.Println(sn, token.Error()); return }
    hb := time.NewTicker(time.Duration(cfg.HeartbeatSeconds) * time.Second)
    sh := time.NewTicker(time.Duration(cfg.ShadowSeconds) * time.Second)
    for {
        select {
        case <-hb.C:
            p, _ := json.Marshal(map[string]any{"deviceId": sn, "ts": time.Now().Unix(), "rssi": -40})
            client.Publish(fmt.Sprintf("device/%s/heartbeat", sn), cfg.Qos, false, p)
        case <-sh.C:
            p, _ := json.Marshal(map[string]any{"reported": map[string]any{"power": "on", "firmware": "1.0.0"}})
            client.Publish(fmt.Sprintf("device/%s/shadow/report", sn), cfg.Qos, false, p)
        }
    }
}

func main() {
    configPath := flag.String("config", "config.yaml", "配置文件")
    count := flag.Int("count", 0, "设备数量")
    flag.Parse()
    data, _ := os.ReadFile(*configPath)
    var cfg Config
    yaml.Unmarshal(data, &cfg)
    if *count > 0 { cfg.Count = *count }
    if cfg.Count <= 0 { cfg.Count = 1 }
    var wg sync.WaitGroup
    for i := 1; i <= cfg.Count; i++ {
        sn := fmt.Sprintf("%s-%06d", cfg.Prefix, i)
        wg.Add(1)
        go runDevice(cfg, sn, &wg)
        time.Sleep(30 * time.Millisecond)
    }
    wg.Wait()
}
