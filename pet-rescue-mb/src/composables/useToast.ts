import { ref } from 'vue';

interface ToastOptions {
  message: string;
  type?: 'success' | 'error' | 'info' | 'warning';
  duration?: number;
}

const visible = ref(false);
const message = ref('');
const type = ref<'success' | 'error' | 'info' | 'warning'>('info');
let timer: number | null = null;

/**
 * 全局 Toast 控制逻辑
 */
export function useToast() {
  const showToast = (options: ToastOptions | string) => {
    if (timer) {
      clearTimeout(timer);
      timer = null;
    }

    if (typeof options === 'string') {
      message.value = options;
      type.value = 'info';
    } else {
      message.value = options.message;
      type.value = options.type || 'info';
    }

    visible.value = true;

    const duration = typeof options === 'object' ? options.duration || 3000 : 3000;
    
    timer = window.setTimeout(() => {
      visible.value = false;
    }, duration);
  };

  return {
    visible,
    message,
    type,
    showToast
  };
}
