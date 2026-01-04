import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { describe, it, expect, vi, beforeEach } from "vitest";
import { BrowserRouter } from "react-router-dom";
import Register from "../pages/Register";
import * as authService from "../services/authService";

// Mock the authService
vi.mock("../services/authService", () => ({
    register: vi.fn(),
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

describe("Register Component", () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it("renders registration form correctly", () => {
        render(
            <BrowserRouter>
                <Register />
            </BrowserRouter>
        );

        expect(screen.getByText(/Create Account/i)).toBeInTheDocument();
        expect(screen.getByPlaceholderText(/Choose a username/i)).toBeInTheDocument();
        expect(screen.getAllByPlaceholderText(/••••••••/i)).toHaveLength(2); // Password and Confirm Password
        expect(screen.getByRole("button", { name: /Register/i })).toBeInTheDocument();
    });

    it("handles successful registration", async () => {
        authService.register.mockResolvedValueOnce({ message: "Success" });

        render(
            <BrowserRouter>
                <Register />
            </BrowserRouter>
        );

        fireEvent.change(screen.getByPlaceholderText(/Choose a username/i), {
            target: { value: "newuser" },
        });
        const passwordInputs = screen.getAllByPlaceholderText(/••••••••/i);
        fireEvent.change(passwordInputs[0], { target: { value: "password123" } });
        fireEvent.change(passwordInputs[1], { target: { value: "password123" } });

        fireEvent.click(screen.getByRole("button", { name: /Register/i }));

        await waitFor(() => {
            expect(authService.register).toHaveBeenCalledWith("newuser", "password123");
            expect(mockNavigate).toHaveBeenCalledWith("/login");
        });
    });

    it("displays error when passwords do not match", async () => {
        render(
            <BrowserRouter>
                <Register />
            </BrowserRouter>
        );

        const passwordInputs = screen.getAllByPlaceholderText(/••••••••/i);
        fireEvent.change(passwordInputs[0], { target: { value: "password123" } });
        fireEvent.change(passwordInputs[1], { target: { value: "password456" } });

        fireEvent.click(screen.getByRole("button", { name: /Register/i }));

        await waitFor(() => {
            expect(screen.getByText(/Passwords do not match/i)).toBeInTheDocument();
            expect(authService.register).not.toHaveBeenCalled();
        });
    });

    it("displays error on failed registration", async () => {
        authService.register.mockRejectedValueOnce(new Error("Username taken"));

        render(
            <BrowserRouter>
                <Register />
            </BrowserRouter>
        );

        fireEvent.change(screen.getByPlaceholderText(/Choose a username/i), {
            target: { value: "existinguser" },
        });
        const passwordInputs = screen.getAllByPlaceholderText(/••••••••/i);
        fireEvent.change(passwordInputs[0], { target: { value: "password123" } });
        fireEvent.change(passwordInputs[1], { target: { value: "password123" } });

        fireEvent.click(screen.getByRole("button", { name: /Register/i }));

        await waitFor(() => {
            expect(screen.getByText(/Registration failed/i)).toBeInTheDocument();
        });
    });
});
