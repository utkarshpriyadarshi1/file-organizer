import { describe, it, expect } from "vitest";
import apiClient, { API_BASE_URL, WS_BASE_URL, resolveEndpoints } from "./apiClient";
import appConfig from "../app.config.json";

describe("apiClient service", () => {
    it("should resolve API_BASE_URL from app.config.json or default localhost fallback in test mode", () => {
        expect(API_BASE_URL).toBe(appConfig.apiBaseUrl || "http://localhost:8080/api");
    });

    it("should resolve WS_BASE_URL from app.config.json or default localhost fallback in test mode", () => {
        expect(WS_BASE_URL).toBe(appConfig.wsBaseUrl || "ws://localhost:8080/ws/progress");
    });

    it("should configure Axios instance with matching baseURL", () => {
        expect(apiClient.defaults.baseURL).toBe(API_BASE_URL);
    });

    it("should resolve same-origin /api and wss:// for HTTPS cloud/container hosting", () => {
        const result = resolveEndpoints({
            env: { MODE: "production" },
            win: {
                location: {
                    protocol: "https:",
                    host: "files.example.com",
                    origin: "https://files.example.com",
                    port: "",
                },
            },
        });
        expect(result.apiBaseUrl).toBe("https://files.example.com/api");
        expect(result.wsBaseUrl).toBe("wss://files.example.com/ws/progress");
    });

    it("should prefer runtime __APP_CONFIG__ when injected", () => {
        const result = resolveEndpoints({
            env: { MODE: "production" },
            win: {
                __APP_CONFIG__: {
                    apiBaseUrl: "https://runtime.example.com/api",
                    wsBaseUrl: "wss://runtime.example.com/ws/progress",
                },
            },
        });
        expect(result.apiBaseUrl).toBe("https://runtime.example.com/api");
        expect(result.wsBaseUrl).toBe("wss://runtime.example.com/ws/progress");
    });

    it("should prefer VITE_API_BASE_URL and VITE_WS_BASE_URL when explicitly set", () => {
        const result = resolveEndpoints({
            env: {
                MODE: "production",
                VITE_API_BASE_URL: "https://api.custom.dev/api",
                VITE_WS_BASE_URL: "wss://api.custom.dev/ws/progress",
            },
            win: {},
        });
        expect(result.apiBaseUrl).toBe("https://api.custom.dev/api");
        expect(result.wsBaseUrl).toBe("wss://api.custom.dev/ws/progress");
    });
});
