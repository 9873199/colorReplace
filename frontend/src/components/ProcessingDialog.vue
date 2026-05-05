<template>
  <el-dialog
    :model-value="visible"
    @update:model-value="handleUpdateVisible"
    title="批量处理进度"
    width="600px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :show-close="taskInfo?.status === 'COMPLETED' || taskInfo?.status === 'FAILED'"
  >
    <div class="progress-content">
      <div v-if="taskInfo?.status === 'PROCESSING' || taskInfo?.status === 'PENDING'" class="processing-status">
        <div class="status-icon">
          <el-icon class="rotating" :size="60" color="#409EFF"><Loading /></el-icon>
        </div>
        <div class="status-text">正在处理图片...</div>
      </div>

      <div v-else-if="taskInfo?.status === 'COMPLETED'" class="completed-status">
        <div class="status-icon success">
          <el-icon :size="60" color="#67c23a"><CircleCheck /></el-icon>
        </div>
        <div class="status-text">处理完成！</div>
      </div>

      <div v-else-if="taskInfo?.status === 'FAILED'" class="failed-status">
        <div class="status-icon error">
          <el-icon :size="60" color="#f56c6c"><CircleClose /></el-icon>
        </div>
        <div class="status-text">处理失败</div>
      </div>

      <div class="progress-bar-section">
        <el-progress
          :percentage="Math.round(taskInfo?.progress || 0)"
          :status="taskInfo?.status === 'FAILED' ? 'exception' : taskInfo?.status === 'COMPLETED' ? 'success' : ''"
          :stroke-width="20"
        />
        <div class="progress-details">
          <span>已处理: {{ taskInfo?.processedImages || 0 }} / {{ taskInfo?.totalImages || 0 }}</span>
          <span>成功: <span class="success-text">{{ taskInfo?.successCount || 0 }}</span></span>
          <span>失败: <span class="error-text">{{ taskInfo?.failedCount || 0 }}</span></span>
        </div>
      </div>

      <div v-if="taskInfo?.failedImages?.length > 0" class="failed-images-section">
        <el-alert
          title="以下图片处理失败"
          type="warning"
          :closable="false"
          show-icon
        >
          <template #default>
            <div class="failed-list">
              <div v-for="(name, index) in taskInfo.failedImages" :key="index" class="failed-item">
                <el-icon :size="14" color="#e6a23c"><Warning /></el-icon>
                <span>{{ name }}</span>
              </div>
            </div>
          </template>
        </el-alert>
      </div>

      <div v-if="taskInfo?.status === 'COMPLETED' && processedImages?.length > 0" class="results-section">
        <el-divider>处理结果</el-divider>
        
        <div class="results-actions">
          <el-button type="primary" @click="handleDownloadAll">
            <el-icon><Download /></el-icon>
            下载全部 (ZIP)
          </el-button>
        </div>

        <div class="results-list">
          <div 
            v-for="image in processedImages" 
            :key="image.id"
            class="result-item"
          >
            <div class="result-thumbnail">
              <img :src="image.originalUrl" class="thumb-original" />
              <el-icon :size="16" color="#409EFF"><ArrowRight /></el-icon>
              <img :src="image.processedUrl" class="thumb-processed" />
            </div>
            <div class="result-info">
              <div class="result-name">{{ image.name }}</div>
              <div class="result-status success">
                <el-icon :size="12"><Check /></el-icon>
                处理成功
              </div>
            </div>
            <el-button type="primary" link size="small" @click="handleDownloadSingle(image.id)">
              <el-icon><Download /></el-icon>
              下载
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button 
          v-if="taskInfo?.status === 'COMPLETED' || taskInfo?.status === 'FAILED'"
          @click="handleClose"
        >
          关闭
        </el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  taskInfo: {
    type: Object,
    default: null
  },
  processedImages: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['update:visible', 'download-single', 'download-all'])

function handleUpdateVisible(val) {
  emit('update:visible', val)
}

function handleClose() {
  emit('update:visible', false)
}

function handleDownloadSingle(imageId) {
  emit('download-single', imageId)
}

function handleDownloadAll() {
  emit('download-all')
}
</script>

<style scoped>
.progress-content {
  text-align: center;
}

.status-icon {
  margin-bottom: 20px;
}

.rotating {
  animation: rotate 2s linear infinite;
}

@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

.status-text {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 25px;
}

.progress-bar-section {
  margin-bottom: 20px;
}

.progress-details {
  display: flex;
  justify-content: space-around;
  margin-top: 10px;
  font-size: 14px;
  color: #606266;
}

.success-text {
  color: #67c23a;
  font-weight: 600;
}

.error-text {
  color: #f56c6c;
  font-weight: 600;
}

.failed-images-section {
  margin-top: 20px;
}

.failed-list {
  margin-top: 10px;
}

.failed-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 5px 0;
  font-size: 13px;
  color: #e6a23c;
}

.results-section {
  margin-top: 20px;
}

.results-actions {
  margin-bottom: 15px;
}

.results-list {
  max-height: 300px;
  overflow-y: auto;
}

.result-item {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 8px;
  margin-bottom: 10px;
}

.result-thumbnail {
  display: flex;
  align-items: center;
  gap: 8px;
}

.thumb-original,
.thumb-processed {
  width: 60px;
  height: 60px;
  object-fit: cover;
  border-radius: 6px;
  border: 2px solid white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.result-info {
  flex: 1;
  text-align: left;
}

.result-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 200px;
}

.result-status {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
}

.result-status.success {
  color: #67c23a;
}

.result-status.error {
  color: #f56c6c;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
}
</style>
