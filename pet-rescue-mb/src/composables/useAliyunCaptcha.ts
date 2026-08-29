import { ref } from "vue";

export interface AliyunCaptchaResult {
  ok: boolean;
  captchaVerifyParam: string | null;
  errorCode?: number;
  errorMessage?: string;
}

declare global {
  interface Window {
    initAliyunCaptcha: any;
    AliyunCaptchaConfig?: any;
  }
}

const loaded = ref<boolean | null>(null);
let captchaInstance: any = null;
let pendingResolve: ((res: AliyunCaptchaResult) => void) | null = null;

// 【关键修改】把初始化变成一个 Promise，保证拿到实例后才继续
let initPromise: Promise<any> | null = null;

async function loadScript() {
  if (loaded.value === true) return;
  const script = document.createElement("script");
  script.src =
    "https://o.alicdn.com/captcha-frontend/aliyunCaptcha/AliyunCaptcha.js";
  return new Promise<void>((resolve, reject) => {
    script.onload = () => {
      loaded.value = true;
      resolve();
    };
    script.onerror = () => {
      loaded.value = false;
      reject(new Error("JS加载失败"));
    };
    document.head.appendChild(script);
  });
}

/**
 * 初始化一次，返回 Promise<instance>
 */
function initOnce(sceneId: string, prefix: string): Promise<any> {
  if (initPromise) return initPromise;

  if (!window.AliyunCaptchaConfig) {
    window.AliyunCaptchaConfig = { region: "cn", prefix };
  }

  let element = document.getElementById(
    "__aliyun_captcha_element__",
  ) as HTMLDivElement | null;
  if (!element) {
    element = document.createElement("div");
    element.id = "__aliyun_captcha_element__";
    element.style.display = "none";
    document.body.appendChild(element);
  }

  let button = document.getElementById(
    "__aliyun_captcha_button__",
  ) as HTMLButtonElement | null;
  if (!button) {
    button = document.createElement("button");
    button.id = "__aliyun_captcha_button__";
    button.style.display = "none";
    document.body.appendChild(button);
  }

  // 将初始化过程包裹在 Promise 中
  initPromise = new Promise((resolve) => {
    window.initAliyunCaptcha({
      SceneId: sceneId,
      mode: "popup",
      element: "#__aliyun_captcha_element__",
      button: "#__aliyun_captcha_button__",
      language: "cn",

      captchaVerifyCallback: (captchaVerifyParam: string) => {
        if (pendingResolve) {
          pendingResolve({ ok: true, captchaVerifyParam });
          pendingResolve = null;
        }
        return { captchaResult: true, bizResult: true };
      },

      onBizResultCallback: () => { },

      // 【关键修改】在回调里 resolve，彻底解决 instance_not_ready
      getInstance: (instance: any) => {
        captchaInstance = instance;
        resolve(instance); // 告诉外部：实例准备好了
      },

      slideStyle: { width: 360, height: 40 },
    });
  });

  return initPromise;
}

/**
 * 手动唤起验证码并等待结果
 */
export async function showAliyunCaptcha(
  sceneId: string,
  prefix: string,
): Promise<AliyunCaptchaResult> {
  try {
    await loadScript();
  } catch {
    return {
      ok: false,
      captchaVerifyParam: null,
      errorCode: 1001,
      errorMessage: "jsload_error",
    };
  }

  if (typeof window.initAliyunCaptcha !== "function") {
    return {
      ok: false,
      captchaVerifyParam: null,
      errorCode: 1002,
      errorMessage: "global_missing",
    };
  }

  // 【关键修改】await initOnce，保证 100% 拿到实例再往下走
  const instance = await initOnce(sceneId, prefix);

  return new Promise<AliyunCaptchaResult>((resolve) => {
    pendingResolve = resolve;
    try {
      instance.refresh?.();
    } catch { }
    instance.show();
  });
}
