import { onUnmounted, ref } from 'vue';

export function useCountdown(initialCount = 60) {
  const countdown = ref(0);
  const hasSentOnce = ref(false);
  let timer: number | null = null;

  const stopCountdown = () => {
    if (timer) {
      clearInterval(timer);
      timer = null;
    }
  };

  const startCountdown = () => {
    if (countdown.value > 0) return;

    countdown.value = initialCount;
    hasSentOnce.value = true;

    timer = window.setInterval(() => {
      if (countdown.value > 0) {
        countdown.value--;
      } else {
        stopCountdown();
      }
    }, 1000);
  };

  onUnmounted(() => {
    stopCountdown();
  });

  return {
    countdown,
    hasSentOnce,
    startCountdown
  };
}
