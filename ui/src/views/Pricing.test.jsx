import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, waitFor, fireEvent, cleanup } from "@testing-library/react";
import Pricing, { DEFAULT_TIERS } from "./Pricing";
import apiClient from "../services/apiClient";

vi.mock("../services/TaskContext", () => ({
    useTasks: () => ({
        addToast: vi.fn(),
    }),
}));

vi.mock("../services/apiClient", () => ({
    default: {
        get: vi.fn(),
        post: vi.fn(),
    },
}));

describe("Pricing view", () => {
    beforeEach(() => {
        localStorage.clear();
        apiClient.get.mockResolvedValue({
            data: {
                activeTier: "FREEMIUM",
                billingCycle: "MONTHLY",
                tiers: DEFAULT_TIERS,
            },
        });
        apiClient.post.mockResolvedValue({
            data: {
                activeTier: "MAX",
                billingCycle: "ANNUAL",
            },
        });
    });

    afterEach(() => {
        cleanup();
        vi.clearAllMocks();
    });

    it("renders Freemium, Basic, Pro, and Max tiers and toggles annual pricing", async () => {
        render(<Pricing onTierChange={vi.fn()} />);

        await waitFor(() => {
            expect(screen.getByText("Freemium")).toBeInTheDocument();
        });

        expect(screen.getByText("Basic")).toBeInTheDocument();
        expect(screen.getByText("Pro")).toBeInTheDocument();
        expect(screen.getByText("Max")).toBeInTheDocument();
        expect(screen.getByText("$0")).toBeInTheDocument();
        expect(screen.getByText("$9")).toBeInTheDocument();
        expect(screen.getByText("$24")).toBeInTheDocument();
        expect(screen.getByText("$59")).toBeInTheDocument();

        const billingSwitch = screen.getByRole("switch", { name: /Toggle annual billing/i });
        fireEvent.click(billingSwitch);
        expect(screen.getByText("Billed $240 yearly")).toBeInTheDocument();
        expect(screen.getByText("Billed $590 yearly")).toBeInTheDocument();
    });

    it("selects Max tier and updates local storage and callback", async () => {
        const onTierChange = vi.fn();
        render(<Pricing onTierChange={onTierChange} />);

        await waitFor(() => {
            expect(screen.getByRole("button", { name: "Select Max" })).toBeInTheDocument();
        });

        fireEvent.click(screen.getByRole("switch", { name: /Toggle annual billing/i }));
        fireEvent.click(screen.getByRole("button", { name: "Select Max" }));

        await waitFor(() => {
            expect(apiClient.post).toHaveBeenCalledWith("/pricing/select", {
                tier: "MAX",
                billingCycle: "ANNUAL",
            });
        });

        expect(localStorage.getItem("file_organizer_plan_tier")).toBe("MAX");
        expect(onTierChange).toHaveBeenCalledWith("MAX");
    });
});
