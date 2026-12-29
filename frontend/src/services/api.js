import axios from "axios";

export let accessToken = null;
if (typeof window !== "undefined") {
  try {
    window.sessionStorage.removeItem("kodadesk.access-token");
  } catch {
    // Browser storage may be unavailable; authentication remains in memory.
  }
}
export function setAccessToken(token) {
  accessToken = token;
}

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  headers: { "Content-Type": "application/json" },
});

api.interceptors.request.use((config) => {
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`;
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401)
      window.dispatchEvent(new Event("kodadesk:unauthorized"));
    return Promise.reject(error);
  },
);

export default api;
