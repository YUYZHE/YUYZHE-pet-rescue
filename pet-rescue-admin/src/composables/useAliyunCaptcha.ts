import { ref } from 'vue';

export interface AliyunCaptchaResult {
  ok: boolean;
  captchaVerifyParam: string | null;
  errorMessage?: string;
}

declare global {
  interface Window {
    initAliyunCaptcha?: (options: Record<string, unknown>) => void;
    AliyunCaptchaConfig?: Record<string, unknown>;
  }
}

const loaded = ref<boolean | null>(null);
let captchaInstance: { refresh?: () => void; show: () => void } | null = null;
let pendingResolve: ((res: AliyunCaptchaResult) => void) | null = null;
let initPromise: Promise<{ refresh?: () => void; show: () => void }> | null = null;

const loadScript = async () => {
  if (loaded.value === true) return;
  if (typeof window.initAliyunCaptcha === 'function') {
    loaded.value = true;
    return;
  }

  const existing = document.getElementById('__aliyun_captcha_script__') as HTMLScriptElement | null;
  if (existing) {
    await new Promise<void>((resolve, reject) => {
      existing.addEventListener('load', () => resolve(), { once: true });
      existing.addEventListener('error', () => reject(new Error('jsload_error')), { once: true });
    });
    loaded.value = true;
    return;
  }

  await new Promise<void>((resolve, reject) => {
    const script = document.createElement('script');
    script.id = '__aliyun_captcha_script__';
    script.src = 'https://o.alicdn.com/captcha-frontend/aliyunCaptcha/AliyunCaptcha.js';
    script.async = true;
    script.onload = () => {
      loaded.value = true;
      resolve();
    };
    script.onerror = () => {
      loaded.value = false;
      reject(new Error('jsload_error'));
    };
    document.head.appendChild(script);
  });
};

const ensureHiddenElement = <T extends HTMLElement>(id: string, tagName: keyof HTMLElementTagNameMap): T => {
  let element = document.getElementById(id) as T | null;
  if (!element) {
    element = document.createElement(tagName) as T;
    element.id = id;
    element.style.display = 'none';
    document.body.appendChild(element);
  }
  return element;
};

const initOnce = (sceneId: string, prefix: string) => {
  if (initPromise) return initPromise;

  window.AliyunCaptchaConfig = window.AliyunCaptchaConfig || { region: 'cn', prefix };
  ensureHiddenElement<HTMLDivElement>('__aliyun_captcha_element__', 'div');
  ensureHiddenElement<HTMLButtonElement>('__aliyun_captcha_button__', 'button');

  initPromise = new Promise((resolve) => {
    window.initAliyunCaptcha?.({
      SceneId: sceneId,
      mode: 'popup',
      element: '#__aliyun_captcha_element__',
      button: '#__aliyun_captcha_button__',
      language: 'cn',
      slideStyle: { width: 360, height: 40 },
      captchaVerifyCallback: (captchaVerifyParam: string) => {
        pendingResolve?.({ ok: true, captchaVerifyParam });
        pendingResolve = null;
        return { captchaResult: true, bizResult: true };
      },
      onBizResultCallback: () => undefined,
      getInstance: (instance: { refresh?: () => void; show: () => void }) => {
        captchaInstance = instance;
        resolve(instance);
      }
    });
  });

  return initPromise;
};

export const showAliyunCaptcha = async (sceneId: string, prefix: string): Promise<AliyunCaptchaResult> => {
  try {
    await loadScript();
  } catch {
    return { ok: false, captchaVerifyParam: null, errorMessage: '验证码脚本加载失败' };
  }

  if (typeof window.initAliyunCaptcha !== 'function') {
    return { ok: false, captchaVerifyParam: null, errorMessage: '验证码组件不可用' };
  }

  const instance = captchaInstance || await initOnce(sceneId, prefix);

  return new Promise<AliyunCaptchaResult>((resolve) => {
    pendingResolve = resolve;
    instance.refresh?.();
    instance.show();
  });
};
