<template>
  <el-card v-if="selectedImage">
    <template #header>
      <div class="card-header">
        <span>
          <el-icon :size="18" color="#409EFF"><View /></el-icon>
          图片预览
        </span>
        <div class="preview-controls">
          <el-radio-group v-model="previewMode" size="small">
            <el-radio-button value="original">原图</el-radio-button>
            <el-radio-button value="processed" :disabled="!selectedImage.processed">处理后</el-radio-button>
            <el-radio-button value="compare" :disabled="!selectedImage.processed">对比</el-radio-button>
          </el-radio-group>
          
          <el-button-group size="small">
            <el-button @click="zoomIn" :disabled="scale >= 2">
              <el-icon><ZoomIn /></el-icon>
            </el-button>
            <el-button @click="zoomOut" :disabled="scale <= 0.25">
              <el-icon><ZoomOut /></el-icon>
            </el-button>
            <el-button @click="resetZoom">
              <el-icon><Refresh /></el-icon>
            </el-button>
          </el-button-group>
        </div>
      </div>
    </template>

    <div 
      class="preview-container" 
      ref="previewContainer"
      :class="{ 'picker-mode': colorPickerMode !== null }"
    >
      <canvas ref="pickerCanvas" style="display: none;"></canvas>
      
      <div 
        class="preview-wrapper"
        :style="{ transform: `scale(${scale})` }"
        @wheel="handleWheel"
      >
        <template v-if="previewMode === 'original'">
          <div class="preview-single" ref="originalImageContainer">
            <div class="preview-label">原图: {{ selectedImage.name }}</div>
            <img 
              :src="selectedImage.originalUrl" 
              class="preview-image"
              ref="originalImage"
              @load="handleImageLoad('original')"
              @click="handleImageClick"
              @mousemove="handleImageMouseMove"
            />
          </div>
        </template>

        <template v-else-if="previewMode === 'processed'">
          <div class="preview-single">
            <div class="preview-label">处理后: {{ selectedImage.name }}</div>
            <img 
              :src="selectedImage.processedUrl" 
              class="preview-image"
              @click="handleImageClick"
              @mousemove="handleImageMouseMove"
            />
          </div>
        </template>

        <template v-else-if="previewMode === 'compare'">
          <div class="preview-compare">
            <div class="compare-item">
              <div class="preview-label">原图</div>
              <img 
                :src="selectedImage.originalUrl" 
                class="preview-image"
                @click="handleImageClick"
                @mousemove="handleImageMouseMove"
              />
            </div>
            <div class="compare-divider">
              <el-icon :size="30" color="#409EFF"><ArrowRight /></el-icon>
            </div>
            <div class="compare-item">
              <div class="preview-label">处理后</div>
              <img 
                :src="selectedImage.processedUrl" 
                class="preview-image"
                @click="handleImageClick"
                @mousemove="handleImageMouseMove"
              />
            </div>
          </div>
        </template>
      </div>

      <div class="zoom-info">
        {{ (scale * 100).toFixed(0) }}%
      </div>
      
      <transition name="fade">
        <div 
          v-if="colorPickerMode !== null && currentPreviewColor"
          class="picker-info"
          :style="{ left: pickerInfoLeft + 'px', top: pickerInfoTop + 'px' }"
        >
          <div class="picker-color-preview" :style="{ background: currentPreviewColor }"></div>
          <div class="picker-color-text">{{ currentPreviewColor }}</div>
          <div class="picker-hint">
            {{ colorPickerMode === 'src' ? '点击选取源颜色' : '点击选取目标颜色' }}
          </div>
          <div class="picker-cancel">
            <el-button type="danger" size="small" text @click="cancelPicker">
              <el-icon><Close /></el-icon> 取消
            </el-button>
          </div>
        </div>
      </transition>
      
      <div 
        v-if="colorPickerMode !== null"
        class="picker-crosshair"
        :style="{ 
          left: pickerCrosshairX + 'px', 
          top: pickerCrosshairY + 'px',
          transform: `translate(-50%, -50%) scale(${1/scale})`
        }"
      >
        <div class="crosshair-v"></div>
        <div class="crosshair-h"></div>
        <div class="crosshair-magnifier">
          <canvas ref="magnifierCanvas" width="80" height="80"></canvas>
        </div>
      </div>
    </div>
  </el-card>

  <el-card v-else class="empty-card">
    <el-empty description="请先选择一张图片进行预览">
      <template #image>
        <el-icon :size="80" color="#c0c4cc"><Picture /></el-icon>
      </template>
    </el-empty>
  </el-card>
</template>

<script setup>
import { ref, watch, computed, onMounted, nextTick } from 'vue'

const props = defineProps({
  selectedImage: {
    type: Object,
    default: null
  },
  showCompare: {
    type: Boolean,
    default: false
  },
  colorPickerMode: {
    type: String,
    default: null
  }
})

const emit = defineEmits(['toggle-compare', 'pick-color'])

const previewMode = ref('original')
const scale = ref(1)
const previewContainer = ref(null)
const originalImage = ref(null)
const originalImageContainer = ref(null)
const pickerCanvas = ref(null)
const magnifierCanvas = ref(null)

const currentPreviewColor = ref(null)
const pickerInfoLeft = ref(20)
const pickerInfoTop = ref(20)
const pickerCrosshairX = ref(0)
const pickerCrosshairY = ref(0)

const currentPreviewUrl = computed(() => {
  if (previewMode.value === 'processed' && props.selectedImage?.processed) {
    return props.selectedImage.processedUrl
  }
  return props.selectedImage?.originalUrl
})

let imageLoaded = false
let imageNaturalWidth = 0
let imageNaturalHeight = 0

watch(() => props.showCompare, (val) => {
  if (val && props.selectedImage?.processed) {
    previewMode.value = 'compare'
  }
}, { deep: true })

watch(() => props.selectedImage?.processed, (newVal) => {
  if (newVal && props.showCompare) {
    previewMode.value = 'compare'
  }
}, { deep: true })

watch(() => props.selectedImage, (newImage) => {
  if (newImage) {
    scale.value = 1
    imageLoaded = false
    if (newImage.processed && previewMode.value === 'processed') {
      // 保持当前模式
    } else if (!newImage.processed) {
      previewMode.value = 'original'
    }
  }
})

watch(() => props.colorPickerMode, (newMode) => {
  if (newMode && props.selectedImage) {
    nextTick(() => {
      ensureImageLoaded()
    })
  }
})

function zoomIn() {
  if (scale.value < 2) {
    scale.value = Math.min(2, scale.value + 0.25)
  }
}

function zoomOut() {
  if (scale.value > 0.25) {
    scale.value = Math.max(0.25, scale.value - 0.25)
  }
}

function resetZoom() {
  scale.value = 1
}

function handleWheel(e) {
  if (props.colorPickerMode === null) {
    e.preventDefault()
    if (e.deltaY < 0) {
      zoomIn()
    } else {
      zoomOut()
    }
  }
}

function handleImageLoad(type) {
  if (type === 'original' && originalImage.value) {
    imageNaturalWidth = originalImage.value.naturalWidth
    imageNaturalHeight = originalImage.value.naturalHeight
    imageLoaded = true
  }
}

function ensureImageLoaded() {
  if (!props.selectedImage) return
  
  if (imageLoaded && pickerCanvas.value) {
    return
  }
  
  const img = new Image()
  img.crossOrigin = 'anonymous'
  img.onload = () => {
    imageNaturalWidth = img.naturalWidth
    imageNaturalHeight = img.naturalHeight
    imageLoaded = true
    
    if (pickerCanvas.value) {
      pickerCanvas.value.width = imageNaturalWidth
      pickerCanvas.value.height = imageNaturalHeight
      const ctx = pickerCanvas.value.getContext('2d')
      ctx.drawImage(img, 0, 0)
    }
  }
  img.src = currentPreviewUrl.value
}

function getImagePixelColor(e) {
  if (!imageLoaded || !props.selectedImage) return null
  
  const target = e.target
  if (!target || target.tagName !== 'IMG') return null
  
  const rect = target.getBoundingClientRect()
  const scaleX = imageNaturalWidth / rect.width
  const scaleY = imageNaturalHeight / rect.height
  
  const x = Math.floor((e.clientX - rect.left) * scaleX)
  const y = Math.floor((e.clientY - rect.top) * scaleY)
  
  if (x < 0 || x >= imageNaturalWidth || y < 0 || y >= imageNaturalHeight) {
    return null
  }
  
  if (!pickerCanvas.value || !pickerCanvas.value.getContext) {
    return null
  }
  
  try {
    const ctx = pickerCanvas.value.getContext('2d', { willReadFrequently: true })
    
    if (pickerCanvas.value.width !== imageNaturalWidth || pickerCanvas.value.height !== imageNaturalHeight) {
      pickerCanvas.value.width = imageNaturalWidth
      pickerCanvas.value.height = imageNaturalHeight
      
      const img = new Image()
      img.crossOrigin = 'anonymous'
      img.onload = () => {
        ctx.drawImage(img, 0, 0)
      }
      img.src = currentPreviewUrl.value
      return null
    }
    
    const pixel = ctx.getImageData(x, y, 1, 1).data
    return rgbToHex(pixel[0], pixel[1], pixel[2])
  } catch (err) {
    console.warn('无法读取图片像素:', err)
    return null
  }
}

function updateMagnifier(e) {
  if (!magnifierCanvas.value || !props.selectedImage) return
  
  const target = e.target
  if (!target || target.tagName !== 'IMG') return
  
  const rect = target.getBoundingClientRect()
  const scaleX = imageNaturalWidth / rect.width
  const scaleY = imageNaturalHeight / rect.height
  
  const x = Math.floor((e.clientX - rect.left) * scaleX)
  const y = Math.floor((e.clientY - rect.top) * scaleY)
  
  const magnifierSize = 80
  const pixelRadius = 5
  
  const ctx = magnifierCanvas.value.getContext('2d')
  ctx.clearRect(0, 0, magnifierSize, magnifierSize)
  
  ctx.fillStyle = '#fff'
  ctx.fillRect(0, 0, magnifierSize, magnifierSize)
  
  ctx.strokeStyle = '#333'
  ctx.lineWidth = 0.5
  
  for (let py = -3; py <= 3; py++) {
    for (let px = -3; px <= 3; px++) {
      const sampleX = Math.max(0, Math.min(imageNaturalWidth - 1, x + px))
      const sampleY = Math.max(0, Math.min(imageNaturalHeight - 1, y + py))
      
      if (pickerCanvas.value && pickerCanvas.value.getContext) {
        try {
          const imgCtx = pickerCanvas.value.getContext('2d')
          if (imgCtx) {
            const pixel = imgCtx.getImageData(sampleX, sampleY, 1, 1).data
            ctx.fillStyle = `rgb(${pixel[0]}, ${pixel[1]}, ${pixel[2]})`
            ctx.fillRect(
              magnifierSize / 2 + px * pixelRadius - pixelRadius / 2,
              magnifierSize / 2 + py * pixelRadius - pixelRadius / 2,
              pixelRadius,
              pixelRadius
            )
            ctx.strokeRect(
              magnifierSize / 2 + px * pixelRadius - pixelRadius / 2,
              magnifierSize / 2 + py * pixelRadius - pixelRadius / 2,
              pixelRadius,
              pixelRadius
            )
          }
        } catch (e) {
          // 忽略错误
        }
      }
    }
  }
  
  ctx.strokeStyle = '#f00'
  ctx.lineWidth = 1
  ctx.beginPath()
  ctx.moveTo(magnifierSize / 2 - pixelRadius * 1.5, magnifierSize / 2)
  ctx.lineTo(magnifierSize / 2 + pixelRadius * 1.5, magnifierSize / 2)
  ctx.moveTo(magnifierSize / 2, magnifierSize / 2 - pixelRadius * 1.5)
  ctx.lineTo(magnifierSize / 2, magnifierSize / 2 + pixelRadius * 1.5)
  ctx.stroke()
}

function handleImageMouseMove(e) {
  if (props.colorPickerMode === null) return
  
  const color = getImagePixelColor(e)
  if (color) {
    currentPreviewColor.value = color
    
    if (previewContainer.value) {
      const containerRect = previewContainer.value.getBoundingClientRect()
      const infoWidth = 160
      const infoHeight = 120
      const margin = 20
      
      let left = e.clientX - containerRect.left + 20
      let top = e.clientY - containerRect.top - infoHeight - 10
      
      if (left + infoWidth > containerRect.width - margin) {
        left = e.clientX - containerRect.left - infoWidth - 20
      }
      if (top < margin) {
        top = e.clientY - containerRect.top + 20
      }
      if (left < margin) left = margin
      if (top < margin) top = margin
      
      pickerInfoLeft.value = left
      pickerInfoTop.value = top
      
      pickerCrosshairX.value = e.clientX - containerRect.left
      pickerCrosshairY.value = e.clientY - containerRect.top
    }
    
    updateMagnifier(e)
  }
}

function handleImageClick(e) {
  if (props.colorPickerMode === null) return
  
  const color = getImagePixelColor(e)
  if (color) {
    emit('pick-color', {
      mode: props.colorPickerMode,
      color: color
    })
  }
}

function cancelPicker() {
  emit('pick-color', {
    mode: props.colorPickerMode,
    color: null
  })
}

function rgbToHex(r, g, b) {
  return '#' + [r, g, b].map(x => {
    const hex = x.toString(16)
    return hex.length === 1 ? '0' + hex : hex
  }).join('').toUpperCase()
}
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.preview-controls {
  display: flex;
  gap: 15px;
  align-items: center;
}

.preview-container {
  position: relative;
  min-height: 400px;
  background: linear-gradient(135deg, #f5f7fa 0%, #e4e7ed 100%);
  border-radius: 8px;
  padding: 20px;
  overflow: auto;
  display: flex;
  justify-content: center;
  align-items: center;
  transition: all 0.3s;
}

.preview-container.picker-mode {
  cursor: none;
  background: linear-gradient(135deg, #ecf5ff 0%, #d9ecff 100%);
}

.preview-wrapper {
  transform-origin: center center;
  transition: transform 0.2s ease;
}

.preview-single {
  text-align: center;
}

.preview-single img {
  cursor: crosshair;
}

.preview-label {
  font-size: 14px;
  color: #606266;
  margin-bottom: 10px;
  font-weight: 500;
}

.preview-image {
  max-width: 100%;
  max-height: 350px;
  border-radius: 8px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
  background: repeating-conic-gradient(#e4e7ed 0% 25%, white 0% 50%) 50% / 20px 20px;
}

.preview-compare {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
}

.compare-item {
  text-align: center;
  flex: 1;
  max-width: 45%;
}

.compare-item img {
  cursor: crosshair;
}

.compare-item .preview-image {
  max-height: 300px;
}

.compare-divider {
  display: flex;
  align-items: center;
  justify-content: center;
}

.zoom-info {
  position: absolute;
  bottom: 15px;
  right: 15px;
  background: rgba(0, 0, 0, 0.6);
  color: white;
  padding: 5px 12px;
  border-radius: 15px;
  font-size: 13px;
  font-weight: 500;
  z-index: 10;
}

.picker-info {
  position: absolute;
  background: white;
  border-radius: 12px;
  padding: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.2);
  z-index: 100;
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 140px;
}

.picker-color-preview {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  border: 3px solid white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
  margin-bottom: 8px;
}

.picker-color-text {
  font-family: monospace;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 6px;
}

.picker-hint {
  font-size: 12px;
  color: #409EFF;
  text-align: center;
  margin-bottom: 8px;
}

.picker-cancel {
  margin-top: 4px;
}

.picker-crosshair {
  position: absolute;
  pointer-events: none;
  z-index: 99;
}

.crosshair-v {
  position: absolute;
  width: 1px;
  height: 30px;
  background: rgba(0, 0, 0, 0.8);
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
}

.crosshair-h {
  position: absolute;
  width: 30px;
  height: 1px;
  background: rgba(0, 0, 0, 0.8);
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
}

.crosshair-magnifier {
  position: absolute;
  width: 84px;
  height: 84px;
  border: 2px solid #fff;
  border-radius: 50%;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.3);
  overflow: hidden;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -150%);
}

.crosshair-magnifier canvas {
  display: block;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.empty-card {
  .el-card__body {
    padding: 60px 20px;
  }
}
</style>
