import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor, cleanup } from "@testing-library/react";
import Welcome from "./Welcome";

vi.mock("../services/TaskContext", () => ({
    useTasks: () => ({
        selectFolder: vi.fn().mockResolvedValue("C:\\TestFolder"),
        addToast: vi.fn(),
        wsConnected: true,
    }),
}));

vi.mock("../services/I18nContext", () => ({
    useI18n: () => ({
        t: (key) => key,
    }),
}));

vi.mock("../services/apiClient", () => ({
    default: {
        get: vi.fn().mockResolvedValue({ data: { status: "UP", defaultPath: "C:\\Users\\Test" } }),
        post: vi.fn().mockResolvedValue({ data: {} }),
    },
}));

describe("Welcome view", () => {
    beforeEach(() => {
        localStorage.clear();
    });

    afterEach(() => {
        cleanup();
    });

    it("renders welcome hero, quick workflows, and Open Dashboard action", async () => {
        const setActiveTab = vi.fn();
        render(<Welcome setActiveTab={setActiveTab} />);

        await waitFor(() => {
            expect(screen.getByDisplayValue("C:\\Users\\Test")).toBeInTheDocument();
        });

        expect(screen.getByText(/Welcome to File Organizer/i)).toBeInTheDocument();
        expect(screen.getByText(/Default Workspace Directory/i)).toBeInTheDocument();
        expect(screen.getByRole("button", { name: /Open Dashboard/i })).toBeInTheDocument();

        fireEvent.click(screen.getByRole("button", { name: /Open Dashboard/i }));
        expect(setActiveTab).toHaveBeenCalledWith("overview");
        expect(localStorage.getItem("file_organizer_welcome_seen")).toBe("true");
    });

    it("persists startup preference checkbox in localStorage", async () => {
        render(<Welcome setActiveTab={vi.fn()} />);

        await waitFor(() => {
            expect(screen.getByDisplayValue("C:\\Users\\Test")).toBeInTheDocument();
        });

        const checkbox = screen.getByRole("checkbox");
        expect(checkbox).toBeChecked();

        fireEvent.click(checkbox);
        expect(checkbox).not.toBeChecked();
        expect(localStorage.getItem("file_organizer_show_welcome")).toBe("false");
    });
});
