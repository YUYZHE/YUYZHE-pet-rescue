import request from '@/utils/request';

export type UploadModule =
  | 'USER_AVATAR'
  | 'ANIMAL_IMAGE'
  | 'BANNER_IMAGE'
  | 'ADOPTION_CHECKIN_IMAGE'
  | 'CHAT_IMAGE'
  | 'ORG_PROOF_FILE'
  | 'CONTRACT_FILE'
  | 'INVOICE_FILE'
  | 'CHAT_FILE'
  | 'ANIMAL_VIDEO'
  | 'ADOPTION_CHECKIN_VIDEO'
  | 'CHAT_VIDEO'
  | 'VIDEO_FILE'
  | 'AUDIO_FILE';

export interface FileUploadResult {
  objectName: string;
  previewUrl: string;
}

export const uploadFileApi = (file: File | Blob, module: UploadModule, filename = 'upload.jpg') => {
  const formData = new FormData();
  const uploadFile = file instanceof File ? file : new File([file], filename, { type: file.type || 'image/jpeg' });
  formData.append('file', uploadFile);
  formData.append('module', module);

  return request.post<any, any>('/file/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  });
};
