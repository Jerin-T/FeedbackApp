import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { describe, it, expect, vi, beforeEach } from "vitest";
import { BrowserRouter } from "react-router-dom";
import Login from "../pages/Login";
import * as authService from "../services/authService";

// Mock the authService
vi.mock("../services/authService", () => ({
    login: vi.fn(),
}));

// Mock useNavigate
const mockNavigate = vi.fn();
vi.mock("react-router-dom", async () => {
    const actual = await vi.importActual("react-router-dom");
    return {
        ...actual,
        useNavigate: () => mockNavigate,
    };
});

describe("Login Component", () => {
    beforeEach(() => {
        vi.clearAllMocks();
        localStorage.clear();
    });

    it("renders login form correctly", () => {
        render(
            <BrowserRouter>
                <Login />
            </BrowserRouter>
        );

        expect(screen.getByText(/Welcome Back/i)).toBeInTheDocument();
        expect(screen.getByPlaceholderText(/Enter your username/i)).toBeInTheDocument();
        expect(screen.getByPlaceholderText(/••••••••/i)).toBeInTheDocument();
        expect(screen.getByRole("button", { name: /Sign In/i })).toBeInTheDocument();
    });

    it("handles successful login", async () => {
        authService.login.mockResolvedValueOnce({ token: "fake-token" });

        render(
            <BrowserRouter>
                <Login />
            </BrowserRouter>
        );

        fireEvent.change(screen.getByPlaceholderText(/Enter your username/i), {
            target: { value: "testuser" },
        });
        fireEvent.change(screen.getByPlaceholderText(/••••••••/i), {
            target: { value: "password123" },
        });
        fireEvent.click(screen.getByRole("button", { name: /Sign In/i }));

        await waitFor(() => {
            expect(authService.login).toHaveBeenCalledWith("testuser", "password123");
            expect(localStorage.getItem("token")).toBe("fake-token");
            expect(mockNavigate).toHaveBeenCalledWith("/dashboard");
        });
    });

    it("displays error message on failed login", async () => {
        authService.login.mockRejectedValueOnce(new Error("Invalid credentials"));

        render(
            <BrowserRouter>
                <Login />
            </BrowserRouter>
        );

        fireEvent.change(screen.getByPlaceholderText(/Enter your username/i), {
            target: { value: "wronguser" },
        });
        fireEvent.change(screen.getByPlaceholderText(/••••••••/i), {
            target: { value: "wrongpass" },
        });
        fireEvent.click(screen.getByRole("button", { name: /Sign In/i }));

        await waitFor(() => {
            expect(screen.getByText(/Invalid username or password/i)).toBeInTheDocument();
        });
    });

    it("disables button when loading", async () => {
        // Mock a delayed response
        authService.login.mockImplementationOnce(() => new Promise((resolve) => setTimeout(resolve, 100)));

        render(
            <BrowserRouter>
                <Login />
            </BrowserRouter>
        );

        fireEvent.click(screen.getByRole("button", { name: /Sign In/i }));

        expect(screen.getByRole("button", { name: /Signing in.../i })).toBeDisabled();
    });
});
