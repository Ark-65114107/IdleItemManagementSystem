import axios from 'axios'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true,
})

request.interceptors.response.use(
  (response) => {
    const data = response.data
    if (data && typeof data === 'object' && 'code' in data && data.code !== 200) {
      return Promise.reject(data)
    }
    return data
  },
  (error) => {
    const data = error.response?.data
    if (data?.code === 401) {
      window.location.href = '/login'
    }
    return Promise.reject(data ?? error)
  },
)

export default request
