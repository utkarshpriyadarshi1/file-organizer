import axios from "axios";
import appConfig from "../app.config.json";

/**
 * Resolves REST and WebSocket endpoints across Electron desktop, local Vite dev,
 * and remote container/cloud/serverless browser deployments.
 */
export function resolveEndpoints(options = {}) {
    const env = options.env ?? (typeof import.meta !== "undefined" ? import.meta.env : undefined) ?? {};
    const win = options.win ?? (typeof window !== "undefined" ? window : undefined);

    const runtimeConfig = win?.__APP_CONFIG__;
    if (runtimeConfig?.apiBaseUrl || runtimeConfig?.wsBaseUrl) {
        return {
            apiBaseUrl: runtimeConfig.apiBaseUrl || appConfig.apiBaseUrl || "http://localhost:8080/api",
            wsBaseUrl: runtimeConfig.wsBaseUrl || appConfig.wsBaseUrl || "ws://localhost:8080/ws/progress",
        };
    }

    if (env.VITE_API_BASE_URL || env.VITE_WS_BASE_URL) {
        return {
            apiBaseUrl: env.VITE_API_BASE_URL || appConfig.apiBaseUrl || "http://localhost:8080/api",
            wsBaseUrl: env.VITE_WS_BASE_URL || appConfig.wsBaseUrl || "ws://localhost:8080/ws/progress",
        };
    }

    const isTestMode = env.MODE === "test";
    const isElectron = Boolean(win?.electron);
    const loc = win?.location;
    const isHttpHosted = Boolean(loc && (loc.protocol === "http:" || loc.protocol === "https:"));
    const isViteDev = Boolean(loc && loc.port === "3000");

    // In Docker, Kubernetes, Cloud VM, or Serverless HTTP hosting, use the serving origin
    // so /api and /ws/progress route automatically through Nginx or Spring Boot.
    if (!isTestMode && !isElectron && isHttpHosted && !isViteDev && loc.host) {
        const wsProtocol = loc.protocol === "https:" ? "wss:" : "ws:";
        return {
            apiBaseUrl: `${loc.origin}/api`,
            wsBaseUrl: `${wsProtocol}//${loc.host}/ws/progress`,
        };
    }

    return {
        apiBaseUrl: appConfig.apiBaseUrl || "http://localhost:8080/api",
        wsBaseUrl: appConfig.wsBaseUrl || "ws://localhost:8080/ws/progress",
    };
}

const resolved = resolveEndpoints();
export const API_BASE_URL = resolved.apiBaseUrl;
export const WS_BASE_URL = resolved.wsBaseUrl;

/**
 * Pre-configured Axios instance for all application REST API communication.
 */
const apiClient = axios.create({
    baseURL: API_BASE_URL,
    timeout: 15000,
    headers: {
        "Content-Type": "application/json",
    },
});

// Response interceptor for consistent network error logging
apiClient.interceptors.response.use(
    (response) => response,
    (error) => {
        if (!error.response) {
            console.warn(`[API] Network failure or server unreachable at ${API_BASE_URL}:`, error.message);
        } else {
            console.error(`[API] HTTP ${error.response.status} from ${error.config?.url}:`, error.response.data);
        }
        return Promise.reject(error);
    }
);

export default apiClient;
