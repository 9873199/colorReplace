<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>
          <el-icon :size="18" color="#409EFF"><Upload /></el-icon>
          图片上传
        </span>
        <span class="upload-count">{{ uploadedImages.length }} / 20 张</span>
      </div>
    </template>

    <div class="upload-container">
      <el-upload
        class="drag-uploader"
        drag
        :auto-upload="false"
        :on-change="handleChange"
        :on-exceed="handleExceed"
        :limit="20 - uploadedImages.length"
        :multiple="true"
        accept=".jpg,.jpeg,.png,.webp"
        :disabled="uploadedImages.length >= 20"
      >
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">
          将文件拖到此处，或<em>点击上传</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">
            支持 JPG、PNG、WebP 格式，单张最大 20MB，最多同时上传 20 张
          </div>
        </template>
      </el-upload>

      <div v-if="uploadedImages.length > 0" class="image-list">
        <div class="list-header">
          <el-checkbox 
            v-model="isAllSelected" 
            @change="handleSelectAll"
            :indeterminate="isIndeterminate"
          >
            全选 ({{ selectedImageIds.length }}/{{ uploadedImages.length }})
          </el-checkbox>
          <el-button 
            type="danger" 
            link 
            :disabled="selectedImageIds.length === 0"
            @click="handleRemoveSelected"
          >
            删除选中
          </el-button>
        </div>

        <div class="image-grid">
          <div 
            v-for="image in uploadedImages" 
            :key="image.id" 
            class="image-item"
            :class="{ 
              'selected': selectedImageIds.includes(image.id),
              'processed': image.processed
            }"
            @click="handleClickImage(image)"
          >
            <el-checkbox
              :model-value="selectedImageIds.includes(image.id)"
              @click.stop
              @change="(val) => handleCheckboxChange(val, image.id)"
              class="image-checkbox"
            />
            
            <div class="image-thumbnail">
              <img :src="image.originalUrl" :alt="image.name" />
              <div v-if="image.processed" class="processed-badge">
                <el-icon :size="12"><Check /></el-icon>
                已处理
              </div>
            </div>
            
            <div class="image-info">
              <div class="image-name" :title="image.name">{{ truncateName(image.name) }}</div>
              <div class="image-size">{{ formatSize(image.size) }}</div>
            </div>

            <el-button 
              type="danger" 
              link 
              class="delete-btn"
              @click.stop="handleRemoveSingle(image.id)"
            >
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'

const props = defineProps({
  uploadedImages: {
    type: Array,
    required: true
  },
  selectedImageIds: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['upload', 'select-images', 'remove-image'])

const isAllSelected = computed({
  get: () => props.selectedImageIds.length === props.uploadedImages.length && props.uploadedImages.length > 0,
  set: () => {}
})

const isIndeterminate = computed(() => {
  return props.selectedImageIds.length > 0 && props.selectedImageIds.length < props.uploadedImages.length
})

function handleChange(file, fileList) {
  if (fileList.length > 0) {
    const files = fileList.map(f => f.raw)
    const validFiles = files.filter(f => {
      const maxSize = 20 * 1024 * 1024
      if (f.size > maxSize) {
        ElMessage.warning(`文件 ${f.name} 超过 20MB 限制，已跳过`)
        return false
      }
      return true
    })
    
    if (validFiles.length > 0) {
      emit('upload', validFiles)
    }
  }
}

function handleExceed(files, fileList) {
  ElMessage.warning(`最多只能上传 20 张图片，当前已上传 ${props.uploadedImages.length} 张`)
}

function handleSelectAll(val) {
  if (val) {
    emit('select-images', props.uploadedImages.map(img => img.id))
  } else {
    emit('select-images', [])
  }
}

function handleCheckboxChange(val, imageId) {
  if (val) {
    if (!props.selectedImageIds.includes(imageId)) {
      emit('select-images', [...props.selectedImageIds, imageId])
    }
  } else {
    emit('select-images', props.selectedImageIds.filter(id => id !== imageId))
  }
}

function handleClickImage(image) {
  emit('select-images', [image.id])
}

function handleRemoveSingle(imageId) {
  emit('remove-image', imageId)
}

function handleRemoveSelected() {
  props.selectedImageIds.forEach(id => {
    emit('remove-image', id)
  })
}

function truncateName(name) {
  if (name.length <= 15) return name
  const ext = name.slice(name.lastIndexOf('.'))
  const base = name.slice(0, name.lastIndexOf('.'))
  return base.slice(0, 10) + '...' + ext
}

function formatSize(bytes) {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.upload-count {
  font-size: 13px;
  color: #909399;
}

.drag-uploader {
  width: 100%;
  margin-bottom: 20px;
}

:deep(.el-upload-dragger) {
  background: linear-gradient(135deg, #fafbfc 0%, #f5f7fa 100%);
  border: 2px dashed #dcdfe6;
  border-radius: 12px;
  padding: 40px 20px;
  transition: all 0.3s;
}

:deep(.el-upload-dragger:hover) {
  border-color: #409EFF;
  background: linear-gradient(135deg, #ecf5ff 0%, #d9ecff 100%);
}

:deep(.el-icon--upload) {
  font-size: 60px;
  color: #c0c4cc;
  margin-bottom: 16px;
}

:deep(.el-upload__text em) {
  color: #409EFF;
  font-style: normal;
}

.image-list {
  width: 100%;
}

.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  padding: 10px 15px;
  background: #f5f7fa;
  border-radius: 8px;
}

.image-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 15px;
}

.image-item {
  position: relative;
  border: 2px solid #ebeef5;
  border-radius: 10px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s;
  background: white;
}

.image-item:hover {
  border-color: #409EFF;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2);
  transform: translateY(-2px);
}

.image-item.selected {
  border-color: #409EFF;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.3);
}

.image-item.processed {
  border-color: #67c23a;
}

.image-item.processed.selected {
  box-shadow: 0 0 0 2px rgba(103, 194, 58, 0.3);
}

.image-checkbox {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 10;
}

.image-thumbnail {
  position: relative;
  width: 100%;
  height: 100px;
  background: #f5f7fa;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.image-thumbnail img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.processed-badge {
  position: absolute;
  top: 5px;
  right: 5px;
  background: #67c23a;
  color: white;
  font-size: 11px;
  padding: 2px 6px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  gap: 3px;
}

.image-info {
  padding: 10px;
  background: #fafbfc;
  border-top: 1px solid #ebeef5;
}

.image-name {
  font-size: 12px;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-bottom: 4px;
}

.image-size {
  font-size: 11px;
  color: #909399;
}

.delete-btn {
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 4px;
  opacity: 0;
  transition: opacity 0.3s;
  z-index: 10;
  background: white;
  border-radius: 50%;
}

.image-item:hover .delete-btn {
  opacity: 1;
}
</style>
