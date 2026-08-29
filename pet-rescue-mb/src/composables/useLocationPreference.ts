import { computed, ref } from 'vue';

export type LocationPreferenceMode = 'national' | 'city' | 'geo';

export interface LocationPreference {
  mode: LocationPreferenceMode;
  city?: string;
  latitude?: number;
  longitude?: number;
  updatedAt?: string;
}

const STORAGE_KEY = 'pet-rescue-location-preference';

const loadPreference = (): LocationPreference => {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return { mode: 'national' };
    const parsed = JSON.parse(raw) as LocationPreference;
    if (!['national', 'city', 'geo'].includes(parsed.mode)) return { mode: 'national' };
    return parsed;
  } catch {
    return { mode: 'national' };
  }
};

const preference = ref<LocationPreference>(loadPreference());

const savePreference = (value: LocationPreference) => {
  preference.value = { ...value, updatedAt: new Date().toISOString() };
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(preference.value));
};

export const useLocationPreference = () => {
  const locationLabel = computed(() => {
    if (preference.value.mode === 'city') return preference.value.city || '选择城市';
    if (preference.value.mode === 'geo') return '当前位置';
    return '全国';
  });

  const locationParams = computed(() => {
    if (preference.value.mode === 'city' && preference.value.city) {
      return { city: preference.value.city };
    }
    if (
      preference.value.mode === 'geo' &&
      typeof preference.value.latitude === 'number' &&
      typeof preference.value.longitude === 'number'
    ) {
      return {
        latitude: preference.value.latitude,
        longitude: preference.value.longitude
      };
    }
    return {};
  });

  const setNationalLocation = () => savePreference({ mode: 'national' });

  const setCityLocation = (city: string) => {
    const normalizedCity = city.trim();
    if (!normalizedCity) {
      setNationalLocation();
      return;
    }
    savePreference({ mode: 'city', city: normalizedCity });
  };

  const setGeoLocation = (latitude: number, longitude: number) => {
    savePreference({
      mode: 'geo',
      latitude: Number(latitude.toFixed(6)),
      longitude: Number(longitude.toFixed(6))
    });
  };

  const requestBrowserLocation = () => {
    return new Promise<{ latitude: number; longitude: number }>((resolve, reject) => {
      if (!navigator.geolocation) {
        reject(new Error('当前浏览器不支持定位'));
        return;
      }
      navigator.geolocation.getCurrentPosition(
        (position) => {
          const latitude = position.coords.latitude;
          const longitude = position.coords.longitude;
          setGeoLocation(latitude, longitude);
          resolve({ latitude, longitude });
        },
        () => reject(new Error('定位失败，请检查浏览器权限')),
        { enableHighAccuracy: true, timeout: 8000, maximumAge: 5 * 60 * 1000 }
      );
    });
  };

  return {
    preference,
    locationLabel,
    locationParams,
    setNationalLocation,
    setCityLocation,
    setGeoLocation,
    requestBrowserLocation
  };
};
