# Scripts

Current valid scripts:

- start-all.cmd: start Docker services and ensure EMQX mTLS certs exist.
- stop-all.cmd: stop Docker services.
- ensure-emqx-certs.cmd: generate EMQX server CA/server certificate if missing.
- generate-client-cert.cmd: generate device client certificate.
- build-factory-exe.cmd: build Factory Tool as Windows EXE.
- open-factory-tool.cmd: open EXE; if missing, build it first.
- open-uniapp-h5.cmd: start uni-app H5 app.
- run-python-device.cmd: run Python 3 real device simulator.
- run-python-device-ble.cmd: run Python 3 device simulator in offline BLE provisioning mode.
- run-go-devices.cmd: run Go batch device simulator.
- open-demo-portal.cmd: open local demo portal.
- list-scripts.cmd: list scripts.

Important Windows CMD rule: scripts use `call pnpm.cmd ...` to avoid exiting the parent BAT after pnpm starts.
