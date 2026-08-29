import request from '@/utils/request';
import type { ApiResponse } from '@/types/api';

/** 模块名称 — 对齐后端 BusinessModuleEnum */
export type FileModule =
  | 'ANIMAL_IMAGE'
  | 'ANIMAL_VIDEO'
  | 'USER_AVATAR'
  | 'AVATAR'
  | 'CONTRACT_FILE'
  | 'CHAT_IMAGE'
  | 'CHAT_FILE'
  | 'CHAT_VIDEO'
  | 'EVENT_COVER_IMAGE'
  | 'EVENT_CONTENT_IMAGE'
  | 'DONATION_COVER_IMAGE'
  | 'DONATION_CONTENT_IMAGE';

/** 上传结果 */
export interface FileUploadResult {
  objectName: string;
  previewUrl: string;
}

/** 上传文件到指定模块 */
export const uploadFileApi = (file: File, module: FileModule) => {
  const formData = new FormData();
  formData.append('file', file);
  formData.append('module', module);
  return request.post<unknown, ApiResponse<FileUploadResult>>('/file/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
};
