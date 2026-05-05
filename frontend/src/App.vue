<template>
  <div class="app-container">
    <el-container>
      <el-header class="app-header">
        <div class="header-content">
          <h1 class="app-title">
            <el-icon :size="28" color="#409EFF"><Picture /></el-icon>
            批量图片颜色替换工具
          </h1>
          <span class="app-version">v1.0.0</span>
        </div>
      </el-header>
      
      <el-main class="app-main">
        <el-row :gutter="20">
          <el-col :xs="24" :lg="16">
            <ImageUploadPanel 
              :uploaded-images="uploadedImages"
              :selected-image-ids="selectedImageIds"
              @upload="handleUpload"
              @select-images="handleSelectImages"
              @remove-image="handleRemoveImage"
            />
            
            <ImagePreviewPanel 
              :selected-image="selectedImage"
              :show-compare="showCompare"
              :color-picker-mode="colorPickerMode"
              @toggle-compare="toggleCompare"
              @pick-color="handlePickColor"
            />
          </el-col>
          
          <el-col :xs="24" :lg="8">
            <ColorReplacePanel 
              ref="colorReplacePanelRef"
              :has-selected-images="hasSelectedImages"
              :is-processing="isProcessing"
              :selected-image-ids="selectedImageIds"
              :color-picker-mode="colorPickerMode"
              @process="handleProcess"
              @apply-history="handleApplyHistory"
              @start-picker="handleStartPicker"
            />
          </el-col>
        </el-row>
      </el-main>
      
      <el-footer class="app-footer">
        <span>&copy; 2024 批量图片颜色替换工具 | 使用 Vue 3 + Spring Boot 构建</span>
      </el-footer>
    </el-container>
    
    <ProcessingDialog 
      v-model:visible="showProcessingDialog"
      :task-info="taskInfo"
      :processed-images="uploadedImages.filter(img => img.processed)"
      @download-single="handleDownloadSingle"
      @download-all="handleDownloadAll"
    />
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ImageUploadPanel from './components/ImageUploadPanel.vue'
import ImagePreviewPanel from './components/ImagePreviewPanel.vue'
import ColorReplacePanel from './components/ColorReplacePanel.vue'
import ProcessingDialog from './components/ProcessingDialog.vue'
import api from './api/index.js'

const uploadedImages = ref([])
const selectedImageIds = ref([])
const selectedImage = ref(null)
const showCompare = ref(false)
const isProcessing = ref(false)
const showProcessingDialog = ref(false)
const taskInfo = ref(null)
let taskPollingInterval = null

const colorPickerMode = ref(null)
const colorReplacePanelRef = ref(null)

const hasSelectedImages = computed(() => selectedImageIds.value.length > 0)

watch(selectedImageIds, (newIds) => {
  if (newIds.length > 0) {
    const firstSelected = uploadedImages.value.find(img => newIds.includes(img.id))
    if (firstSelected) {
      selectedImage.value = firstSelected
    }
  } else {
    selectedImage.value = null
  }
})

function handleUpload(files) {
  const formData = new FormData()
  files.forEach(file => formData.append('files', file))
  
  api.uploadBatchImages(formData).then(response => {
    if (response.success) {
      const newImages = response.uploaded.map(img => ({
        id: img.id,
        name: img.name,
        size: img.size,
        format: img.format,
        originalUrl: `/api/images/original/${img.id}`,
        processed: false,
        processedUrl: null
      }))
      uploadedImages.value = [...uploadedImages.value, ...newImages]
      ElMessage.success(`成功上传 ${response.uploaded.length} 张图片`)
      if (response.failedCount > 0) {
        ElMessage.warning(`${response.failedCount} 张图片上传失败`)
      }
    } else {
      ElMessage.error(response.error || '上传失败')
    }
  }).catch(err => {
    ElMessage.error('上传失败: ' + (err.message || '未知错误'))
  })
}

function handleSelectImages(ids) {
  selectedImageIds.value = ids
}

function handleRemoveImage(id) {
  const index = uploadedImages.value.findIndex(img => img.id === id)
  if (index > -1) {
    uploadedImages.value.splice(index, 1)
    const selectedIndex = selectedImageIds.value.indexOf(id)
    if (selectedIndex > -1) {
      selectedImageIds.value.splice(selectedIndex, 1)
    }
    if (selectedImage.value?.id === id) {
      selectedImage.value = selectedImageIds.value.length > 0 
        ? uploadedImages.value.find(img => selectedImageIds.value.includes(img.id))
        : null
    }
    api.deleteImage(id).catch(() => {})
  }
}

function toggleCompare() {
  showCompare.value = !showCompare.value
}

function handleStartPicker(mode) {
  colorPickerMode.value = mode
}

function handlePickColor({ mode, color }) {
  if (color && colorReplacePanelRef.value) {
    if (mode === 'src') {
      colorReplacePanelRef.value.setSrcColor(color)
      ElMessage.success(`已设置源颜色: ${color}`)
    } else if (mode === 'dst') {
      colorReplacePanelRef.value.setDstColor(color)
      ElMessage.success(`已设置目标颜色: ${color}`)
    }
  }
  colorPickerMode.value = null
}

function handleProcess(params) {
  isProcessing.value = true
  
  if (selectedImageIds.value.length === 1) {
    const imageId = selectedImageIds.value[0]
    api.processImage({
      imageId,
      ...params
    }).then(response => {
      if (response.success) {
        const imageIndex = uploadedImages.value.findIndex(img => img.id === imageId)
        if (imageIndex > -1) {
          const updatedImage = {
            ...uploadedImages.value[imageIndex],
            processed: true,
            processedUrl: `/api/images/preview/${imageId}?t=${Date.now()}`
          }
          uploadedImages.value.splice(imageIndex, 1, updatedImage)
          
          if (selectedImage.value?.id === imageId) {
            selectedImage.value = updatedImage
          }
          
          showCompare.value = true
        }
        ElMessage.success('处理完成！')
        isProcessing.value = false
      } else {
        ElMessage.error(response.error || '处理失败')
        isProcessing.value = false
      }
    }).catch(err => {
      ElMessage.error('处理失败: ' + (err.message || '未知错误'))
      isProcessing.value = false
    })
  } else {
    api.processBatchImages({
      imageIds: selectedImageIds.value,
      ...params
    }).then(response => {
      if (response.success) {
        showProcessingDialog.value = true
        taskInfo.value = {
          taskId: response.taskId,
          status: 'PROCESSING',
          progress: 0,
          totalImages: response.totalImages,
          processedImages: 0,
          successCount: 0,
          failedCount: 0
        }
        startTaskPolling(response.taskId)
      } else {
        ElMessage.error(response.error || '处理失败')
        isProcessing.value = false
      }
    }).catch(err => {
      ElMessage.error('处理失败: ' + (err.message || '未知错误'))
      isProcessing.value = false
    })
  }
}

function startTaskPolling(taskId) {
  if (taskPollingInterval) {
    clearInterval(taskPollingInterval)
  }
  
  taskPollingInterval = setInterval(() => {
    api.getTaskStatus(taskId).then(response => {
      if (response.success) {
        taskInfo.value = {
          ...response,
          taskId: response.taskId
        }
        
        if (response.status === 'COMPLETED' || response.status === 'FAILED') {
          clearInterval(taskPollingInterval)
          taskPollingInterval = null
          isProcessing.value = false
          
          if (response.successCount > 0) {
            selectedImageIds.value.forEach(id => {
              const imageIndex = uploadedImages.value.findIndex(img => img.id === id)
              if (imageIndex > -1) {
                const updatedImage = {
                  ...uploadedImages.value[imageIndex],
                  processed: true,
                  processedUrl: `/api/images/preview/${id}?t=${Date.now()}`
                }
                uploadedImages.value.splice(imageIndex, 1, updatedImage)
                
                if (selectedImage.value?.id === id) {
                  selectedImage.value = updatedImage
                }
              }
            })
            ElMessage.success(`处理完成！成功 ${response.successCount} 张，失败 ${response.failedCount} 张`)
          } else {
            ElMessage.error('所有图片处理失败')
          }
        }
      }
    }).catch(() => {
      clearInterval(taskPollingInterval)
      taskPollingInterval = null
      isProcessing.value = false
    })
  }, 1000)
}

function handleApplyHistory(item) {
  ElMessage.info(`已加载历史配置: ${item.srcColor} → ${item.dstColor}, 容差: ${item.tolerance}`)
}

function handleDownloadSingle(imageId) {
  const image = uploadedImages.value.find(img => img.id === imageId)
  if (image && image.processedUrl) {
    const link = document.createElement('a')
    link.href = image.processedUrl
    link.download = image.name.replace(/\.[^.]+$/, '') + '_processed' + image.name.match(/\.[^.]+$/)?.[0] || '.png'
    link.click()
  }
}

function handleDownloadAll() {
  const processedIds = selectedImageIds.value.filter(id => {
    const image = uploadedImages.value.find(img => img.id === id)
    return image?.processed
  })
  
  if (processedIds.length === 0) {
    ElMessage.warning('没有可下载的处理后图片')
    return
  }
  
  api.downloadBatchImages({ imageIds: processedIds }).then(response => {
    const url = window.URL.createObjectURL(new Blob([response]))
    const link = document.createElement('a')
    link.href = url
    link.download = `processed_images_${Date.now()}.zip`
    link.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('下载已开始')
  }).catch(err => {
    ElMessage.error('下载失败: ' + (err.message || '未知错误'))
  })
}
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html, body {
  height: 100%;
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', Arial, sans-serif;
}

#app {
  height: 100%;
}

.app-container {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.el-container {
  height: 100%;
}

.app-header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 0 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.header-content {
  width: 100%;
  max-width: 1400px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.app-title {
  color: white;
  font-size: 22px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 12px;
}

.app-version {
  color: rgba(255, 255, 255, 0.8);
  font-size: 14px;
}

.app-main {
  padding: 20px;
  background: #f5f7fa;
  overflow-y: auto;
}

.app-footer {
  background: #fff;
  border-top: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 13px;
}

.el-card {
  margin-bottom: 20px;
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.el-card__header {
  background: linear-gradient(135deg, #f5f7fa 0%, #e4e7ed 100%);
  border-bottom: 1px solid #ebeef5;
  padding: 15px 20px;
  border-radius: 12px 12px 0 0;
  font-weight: 600;
  color: #303133;
}

.el-card__body {
  padding: 20px;
}
</style>
