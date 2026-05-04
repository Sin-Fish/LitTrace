import axios from 'axios'
import { ElMessage } from 'element-plus'

const client = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

client.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.code === 'ERR_CANCELED' || error.message === 'canceled') {
      return Promise.reject(error)
    }
    const message = error.response?.data?.message || error.message || '请求失败'
    ElMessage.error(message)
    return Promise.reject(new Error(message))
  },
)

function unwrap(payload) {
  if (payload?.success) {
    return payload.data
  }
  throw new Error(payload?.message || '请求失败')
}

export async function apiGet(url, config = {}) {
  return unwrap(await client.get(url, config))
}

export async function apiPost(url, data, config = {}) {
  return unwrap(await client.post(url, data, config))
}

export async function apiPut(url, data, config = {}) {
  return unwrap(await client.put(url, data, config))
}

export async function apiDelete(url, config = {}) {
  return unwrap(await client.delete(url, config))
}
