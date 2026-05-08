const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('factoryApi', {
  listSerial: () => ipcRenderer.invoke('serial:list'),
  readHardware: (payload) => ipcRenderer.invoke('hardware:read', payload),
  burnHardware: (payload) => ipcRenderer.invoke('hardware:burn', payload),
  printLabel: (payload) => ipcRenderer.invoke('label:print', payload),
  listPrinters: () => ipcRenderer.invoke('printer:list'),
  saveTextFile: (payload) => ipcRenderer.invoke('file:saveText', payload),
  openExternal: (url) => ipcRenderer.invoke('shell:openExternal', url)
});
