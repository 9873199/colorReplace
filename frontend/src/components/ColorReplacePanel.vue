<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>
          <el-icon :size="18" color="#409EFF"><MagicStick /></el-icon>
          颜色替换设置
        </span>
      </div>
    </template>

    <el-form label-position="top">
      <div class="color-picker-section">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="源颜色">
              <div class="color-input-group">
                <el-color-picker 
                  v-model="srcColor" 
                  size="large"
                  @change="handleColorChange"
                />
                <el-input 
                  v-model="srcColorHex" 
                  placeholder="#FF0000"
                  size="small"
                  @change="handleHexChange('src')"
                  clearable
                />
                <el-tooltip content="从图片取色" placement="top" :disabled="!props.hasSelectedImages">
                  <el-button 
                    size="small"
                    :type="colorPickerMode === 'src' ? 'success' : 'primary'"
                    :disabled="!props.hasSelectedImages"
                    @click="startPicker('src')"
                    text
                  >
                    <el-icon><ColorPicker /></el-icon>
                    {{ colorPickerMode === 'src' ? '取色中...' : '取色' }}
                  </el-button>
                </el-tooltip>
              </div>
            </el-form-item>
          </el-col>
          
          <el-col :span="12">
            <el-form-item label="目标颜色">
              <div class="color-input-group">
                <el-color-picker 
                  v-model="dstColor" 
                  size="large"
                  @change="handleColorChange"
                />
                <el-input 
                  v-model="dstColorHex" 
                  placeholder="#00FF00"
                  size="small"
                  @change="handleHexChange('dst')"
                  clearable
                />
                <el-tooltip content="从图片取色" placement="top" :disabled="!props.hasSelectedImages">
                  <el-button 
                    size="small"
                    :type="colorPickerMode === 'dst' ? 'success' : 'primary'"
                    :disabled="!props.hasSelectedImages"
                    @click="startPicker('dst')"
                    text
                  >
                    <el-icon><ColorPicker /></el-icon>
                    {{ colorPickerMode === 'dst' ? '取色中...' : '取色' }}
                  </el-button>
                </el-tooltip>
              </div>
            </el-form-item>
          </el-col>
        </el-row>

        <div class="color-preview-row">
          <div class="preview-box" :style="{ background: srcColor }">
            <span class="preview-label">源</span>
          </div>
          <el-icon :size="24" color="#c0c4cc"><ArrowRight /></el-icon>
          <div class="preview-box" :style="{ background: dstColor }">
            <span class="preview-label">目标</span>
          </div>
        </div>
      </div>

      <el-divider />

      <el-form-item label="容差设置">
        <div class="tolerance-section">
          <el-slider 
            v-model="tolerance" 
            :min="0" 
            :max="100" 
            :step="1"
            show-input
            show-input-controls
            :marks="toleranceMarks"
          />
          <div class="tolerance-tips">
            <span class="tip-low">精确匹配</span>
            <span class="tip-high">相似颜色</span>
          </div>
        </div>
      </el-form-item>

      <el-form-item label="颜色相似度算法">
        <el-radio-group v-model="algorithm">
          <el-radio value="CIEDE2000">
            CIEDE2000 (推荐，感知更准确)
          </el-radio>
          <el-radio value="RGB">
            RGB 欧氏距离
          </el-radio>
        </el-radio-group>
      </el-form-item>

      <el-divider />

      <div class="action-section">
        <el-button 
          type="primary" 
          :size="'large'"
          :loading="isProcessing"
          :disabled="!hasSelectedImages"
          @click="handleProcess"
          block
        >
          <el-icon><Promotion /></el-icon>
          {{ isProcessing ? '处理中...' : buttonText }}
        </el-button>
        
        <div class="action-tips">
          <el-icon v-if="hasSelectedImages"><InfoFilled /></el-icon>
          {{ actionTips }}
        </div>
      </div>
    </el-form>
  </el-card>

  <el-card class="history-card">
    <template #header>
      <div class="history-header">
        <span>
          <el-icon :size="18" color="#409EFF"><Clock /></el-icon>
          历史记录
        </span>
        <el-button 
          type="text" 
          size="small" 
          @click="loadHistory"
          :loading="historyLoading"
        >
          刷新
        </el-button>
      </div>
    </template>

    <div v-if="history.length === 0" class="empty-history">
      <el-empty description="暂无历史记录" :image-size="60">
        <template #image>
          <el-icon :size="60" color="#c0c4cc"><DocumentRemove /></el-icon>
        </template>
      </el-empty>
    </div>

    <div v-else class="history-list">
      <div 
        v-for="item in history" 
        :key="item.id" 
        class="history-item"
        @click="handleApplyHistory(item)"
      >
        <div class="history-colors">
          <div class="color-dot" :style="{ background: item.srcColor }"></div>
          <span class="color-hex">{{ item.srcColor }}</span>
          <el-icon :size="14" color="#c0c4cc"><ArrowRight /></el-icon>
          <div class="color-dot" :style="{ background: item.dstColor }"></div>
          <span class="color-hex">{{ item.dstColor }}</span>
        </div>
        <div class="history-info">
          <span class="tolerance-info">容差: {{ item.tolerance }}</span>
          <span class="time-info">{{ formatTime(item.createdAt) }}</span>
        </div>
        <div class="history-algorithm">
          {{ item.algorithm || 'CIEDE2000' }}
        </div>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/index.js'

const props = defineProps({
  hasSelectedImages: {
    type: Boolean,
    default: false
  },
  isProcessing: {
    type: Boolean,
    default: false
  },
  selectedImageIds: {
    type: Array,
    default: () => []
  },
  colorPickerMode: {
    type: String,
    default: null
  }
})

const emit = defineEmits(['process', 'apply-history', 'start-picker'])

const srcColor = ref('#FF0000')
const dstColor = ref('#00FF00')
const srcColorHex = ref('#FF0000')
const dstColorHex = ref('#00FF00')
const tolerance = ref(20)
const algorithm = ref('CIEDE2000')
const history = ref([])
const historyLoading = ref(false)

const toleranceMarks = {
  0: '0',
  25: '25',
  50: '50',
  75: '75',
  100: '100'
}

const buttonText = computed(() => {
  if (props.selectedImageIds.length === 0) {
    return '请先选择图片'
  } else if (props.selectedImageIds.length === 1) {
    return '处理图片'
  } else {
    return `批量处理 ${props.selectedImageIds.length} 张图片`
  }
})

const actionTips = computed(() => {
  if (!props.hasSelectedImages) {
    return '请先上传并选择要处理的图片'
  }
  const count = props.selectedImageIds.length
  return count === 1 ? '当前选择 1 张图片' : `当前选择 ${count} 张图片，将批量处理`
})

watch(srcColor, (val) => {
  srcColorHex.value = val?.toUpperCase() || '#000000'
})

watch(dstColor, (val) => {
  dstColorHex.value = val?.toUpperCase() || '#000000'
})

function handleColorChange() {
  // 颜色变化时触发
}

function handleHexChange(type) {
  if (type === 'src') {
    if (isValidHex(srcColorHex.value)) {
      srcColor.value = srcColorHex.value.toUpperCase()
    }
  } else {
    if (isValidHex(dstColorHex.value)) {
      dstColor.value = dstColorHex.value.toUpperCase()
    }
  }
}

function isValidHex(hex) {
  return /^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{3})$/.test(hex)
}

function startPicker(mode) {
  if (!props.hasSelectedImages) {
    ElMessage.warning('请先选择一张图片')
    return
  }
  
  if (props.colorPickerMode === mode) {
    emit('start-picker', null)
  } else {
    emit('start-picker', mode)
  }
}

function setSrcColor(color) {
  srcColor.value = color.toUpperCase()
  srcColorHex.value = color.toUpperCase()
}

function setDstColor(color) {
  dstColor.value = color.toUpperCase()
  dstColorHex.value = color.toUpperCase()
}

defineExpose({
  setSrcColor,
  setDstColor
})

function handleProcess() {
  if (!props.hasSelectedImages) {
    ElMessage.warning('请先选择要处理的图片')
    return
  }

  if (!srcColor.value || !dstColor.value) {
    ElMessage.warning('请选择源颜色和目标颜色')
    return
  }

  emit('process', {
    srcColor: srcColor.value,
    dstColor: dstColor.value,
    tolerance: tolerance.value,
    algorithm: algorithm.value
  })
}

function handleApplyHistory(item) {
  srcColor.value = item.srcColor
  dstColor.value = item.dstColor
  tolerance.value = item.tolerance
  if (item.algorithm) {
    algorithm.value = item.algorithm
  }
  emit('apply-history', item)
  ElMessage.success('已应用历史配置')
}

async function loadHistory() {
  historyLoading.value = true
  try {
    const response = await api.getHistory(10)
    if (response.success) {
      history.value = response.records || []
    }
  } catch (err) {
    console.error('Failed to load history:', err)
  } finally {
    historyLoading.value = false
  }
}

function formatTime(timeStr) {
  if (!timeStr) return ''
  try {
    const date = new Date(timeStr)
    return date.toLocaleString('zh-CN', {
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit'
    })
  } catch {
    return timeStr
  }
}

onMounted(() => {
  loadHistory()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.color-picker-section {
  padding: 10px 0;
}

.color-input-group {
  display: flex;
  gap: 10px;
  align-items: center;
}

.color-input-group .el-input {
  flex: 1;
}

.color-preview-row {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 15px;
  margin-top: 20px;
  padding: 15px;
  background: linear-gradient(135deg, #f5f7fa 0%, #e4e7ed 100%);
  border-radius: 8px;
}

.preview-box {
  width: 80px;
  height: 50px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  border: 2px solid white;
}

.preview-label {
  font-size: 12px;
  font-weight: 600;
  color: white;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.5);
}

.tolerance-section {
  padding: 10px 0;
}

.tolerance-tips {
  display: flex;
  justify-content: space-between;
  margin-top: 8px;
  font-size: 12px;
  color: #909399;
}

.tip-low {
  color: #67c23a;
}

.tip-high {
  color: #e6a23c;
}

.action-section {
  margin-top: 10px;
}

.action-tips {
  text-align: center;
  margin-top: 12px;
  font-size: 13px;
  color: #909399;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
}

.history-card {
  margin-top: 20px;
}

.history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.empty-history {
  padding: 20px 0;
}

.history-list {
  max-height: 300px;
  overflow-y: auto;
}

.history-item {
  padding: 12px;
  border-bottom: 1px solid #ebeef5;
  cursor: pointer;
  transition: all 0.3s;
  border-radius: 6px;
  margin-bottom: 5px;
}

.history-item:last-child {
  border-bottom: none;
  margin-bottom: 0;
}

.history-item:hover {
  background: #ecf5ff;
}

.history-colors {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.color-dot {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  border: 2px solid white;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.2);
}

.color-hex {
  font-size: 12px;
  color: #606266;
  font-family: monospace;
}

.history-info {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
}

.tolerance-info {
  color: #409EFF;
  font-weight: 500;
}

.time-info {
  color: #909399;
}

.history-algorithm {
  font-size: 11px;
  color: #c0c4cc;
  margin-top: 4px;
}
</style>
