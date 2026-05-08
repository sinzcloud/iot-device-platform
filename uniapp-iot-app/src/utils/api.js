const API_BASE_URL = 'http://localhost:8080';

export function getApiBaseUrl() {
  return API_BASE_URL;
}

export function request(options) {
  return new Promise((resolve) => {
    uni.request({
      url: API_BASE_URL + options.url,
      method: options.method || 'GET',
      data: options.data || {},
      header: {
        'Content-Type': 'application/json',
        ...(options.header || {})
      },
      success: (res) => resolve(res.data),
      fail: (err) => resolve({ code: 500, message: err.errMsg, data: null })
    });
  });
}
