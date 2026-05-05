import axios from 'axios'

const API_BASE_URL = '/api'

const api = axios.create({
  baseURL: API_BASE_URL,
  timeout: 300000,
  headers: {
    'Content-Type': 'application/json'
  }
})

export default {
  async uploadImage(file) {
    const formData = new FormData()
    formData.append('file', file)
    const response = await api.post('/images/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    return response.data
  },

  async uploadBatchImages(formData) {
    const response = await api.post('/images/upload/batch', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    return response.data
  },

  async processImage(params) {
    const response = await api.post('/images/process', null, {
      params: {
        imageId: params.imageId,
        srcColor: params.srcColor,
        dstColor: params.dstColor,
        tolerance: params.tolerance,
        algorithm: params.algorithm
      }
    })
    return response.data
  },

  async processBatchImages(params) {
    const response = await api.post('/images/process/batch', params)
    return response.data
  },

  async getTaskStatus(taskId) {
    const response = await api.get(`/images/task/${taskId}`)
    return response.data
  },

  async downloadBatchImages(params) {
    const response = await api.post('/images/download/batch', params, {
      responseType: 'blob'
    })
    return response.data
  },

  async deleteImage(imageId) {
    const response = await api.delete(`/images/${imageId}`)
    return response.data
  },

  async getHistory(limit = 10) {
    const response = await api.get('/history', { params: { limit } })
    return response.data
  },

  async deleteHistory(id) {
    const response = await api.delete(`/history/${id}`)
    return response.data
  },

  async deleteAllHistory() {
    const response = await api.delete('/history/all')
    return response.data
  }
}
