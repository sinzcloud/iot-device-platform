import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.response.use(
  (response) => {
    const result = response.data
    if (result && result.code !== 0) {
      ElMessage.error(result.message || '接口请求失败')
      return Promise.reject(new Error(result.message || '接口请求失败'))
    }
    return result?.data ?? result
  },
  (error) => {
    ElMessage.error(error.message || '网络异常')
    return Promise.reject(error)
  }
)

export default http
