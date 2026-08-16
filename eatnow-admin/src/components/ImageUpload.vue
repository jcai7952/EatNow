<template>
  <div class="image-upload">
    <el-upload
      class="uploader"
      :show-file-list="false"
      :http-request="doUpload"
      :before-upload="beforeUpload"
      accept="image/*"
    >
      <div v-if="modelValue" class="preview">
        <el-image :src="modelValue" fit="cover" class="preview-img" />
        <div class="mask">
          <el-icon :size="20"><Edit /></el-icon>
        </div>
      </div>
      <div v-else class="placeholder" v-loading="uploading">
        <el-icon :size="26"><Plus /></el-icon>
        <span>上传图片</span>
      </div>
    </el-upload>
    <el-button v-if="modelValue" link type="danger" size="small" class="remove-btn" @click="emit('update:modelValue', '')">
      移除
    </el-button>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { UploadRequestOptions } from 'element-plus'
import { Plus, Edit } from '@element-plus/icons-vue'
import { uploadApi } from '@/api/upload'

defineProps<{ modelValue?: string }>()
const emit = defineEmits<{ (e: 'update:modelValue', v: string): void }>()

const uploading = ref(false)
const MAX_SIZE = 10 * 1024 * 1024

function beforeUpload(file: File) {
  if (!file.type.startsWith('image/')) {
    ElMessage.error('仅支持图片文件')
    return false
  }
  if (file.size > MAX_SIZE) {
    ElMessage.error('图片大小不能超过 10MB')
    return false
  }
  return true
}

async function doUpload(options: UploadRequestOptions) {
  uploading.value = true
  try {
    const res = await uploadApi.upload(options.file as File)
    emit('update:modelValue', res.url)
    ElMessage.success('上传成功')
  } finally {
    uploading.value = false
  }
}
</script>

<style scoped lang="scss">
.image-upload {
  display: inline-flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;

  .uploader {
    :deep(.el-upload) {
      border: 1px dashed var(--el-border-color);
      border-radius: 6px;
      cursor: pointer;
      overflow: hidden;
      transition: border-color 0.2s;

      &:hover {
        border-color: var(--el-color-primary);
      }
    }
  }

  .placeholder {
    width: 120px;
    height: 120px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    color: #8c939d;
    font-size: 12px;
  }

  .preview {
    position: relative;
    width: 120px;
    height: 120px;

    .preview-img {
      width: 100%;
      height: 100%;
      display: block;
    }

    .mask {
      position: absolute;
      inset: 0;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      background: rgba(0, 0, 0, 0.4);
      opacity: 0;
      transition: opacity 0.2s;
    }

    &:hover .mask {
      opacity: 1;
    }
  }

  .remove-btn {
    padding: 0;
  }
}
</style>
