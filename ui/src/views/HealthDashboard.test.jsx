import { describe, it, expect, vi } from "vitest";
import { render, screen, waitFor, fireEvent } from "@testing-library/react";
import HealthDashboard from "./HealthDashboard";
import apiClient from "../services/apiClient";

vi.mock("../services/TaskContext", () => ({
    useTasks: () => ({
        addToast: vi.fn(),
        wsConnected: true,
    }),
}));

vi.mock("../services/apiClient", () => ({
    default: {
        get: vi.fn((url) => {
            if (url === "/telemetry/health-matrix") {
                return Promise.resolve({
                    data: {
                        overallStatus: "HEALTHY",
                        uptimeSeconds: 125,
                        generatedAt: "2026-12-05T12:30:00",
                        jvm: {
                            heapUsedMb: 256,
                            heapMaxMb: 1024,
                            heapUsagePercent: 25.0,
                            availableProcessors: 8,
                        },
                        storage: {
                            dataDir: "/data",
                            workspaceDir: "/workspace",
                            workspaceFreeMb: 20480,
                            workspaceFreePercent: 80.0,
                        },
                        matrix: [
                            {
                                id: "database",
                                name: "SQLite Persistence Engine",
                                category: "Storage",
                                status: "HEALTHY",
                                utilizationPercent: 15,
                                summary: "Connected (2 ms) | Mode: wal",
                            },
                            {
                                id: "writeQueue",
                                name: "Serialized Write Queue",
                                category: "Concurrency",
                                status: "HEALTHY",
                                utilizationPercent: 0,
                                summary: "Consumer active | 0 queued writes",
                            },
                        ],
                    },
                });
            }
            return Promise.resolve({
                data: {
                    total_tasks_run: 10,
                    tasks_completed_successfully: 9,
                    total_files_indexed: 500,
                    app_crashes: 0,
                },
            });
        }),
    },
}));

describe("HealthDashboard view", () => {
    it("renders overall system status, resource cards, and health matrix rows", async () => {
        render(<HealthDashboard />);

        await waitFor(() => {
            expect(screen.getByText(/System Diagnostics & Telemetry Dashboard/i)).toBeInTheDocument();
        });

        expect(screen.getByText("SQLite Persistence Engine")).toBeInTheDocument();
        expect(screen.getByText("Serialized Write Queue")).toBeInTheDocument();
        expect(screen.getByText(/256 \/ 1024 MB/i)).toBeInTheDocument();
        expect(screen.getByText("90%")).toBeInTheDocument();

        fireEvent.click(screen.getByRole("button", { name: /Refresh/i }));
        await waitFor(() => {
            expect(apiClient.get).toHaveBeenCalledWith("/telemetry/health-matrix");
        });
    });
});
