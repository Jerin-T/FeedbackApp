import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { describe, it, expect, vi, beforeEach } from "vitest";
import AnalyzerDashboard from "../pages/AnalyzerDashboard";
import axios from "../api/axios";

// Mock axios
vi.mock("../api/axios", () => ({
    default: {
        post: vi.fn(),
    },
}));

// Mock Monaco Editor
vi.mock("@monaco-editor/react", () => ({
    default: ({ value, onChange }) => (
        <textarea
            data-testid="monaco-editor"
            value={value}
            onChange={(e) => onChange(e.target.value)}
        />
    ),
}));

describe("AnalyzerDashboard Component", () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it("renders initial state correctly", () => {
        render(<AnalyzerDashboard />);

        expect(screen.getByText(/Code Analyzer/i)).toBeInTheDocument();
        expect(screen.getByText(/Enter logs or code and click Analyze to see results./i)).toBeInTheDocument();
        expect(screen.getByRole("button", { name: /Run Analysis/i })).toBeDisabled();
    });

    it("enables button when input is provided", () => {
        render(<AnalyzerDashboard />);
        const editor = screen.getByTestId("monaco-editor");

        fireEvent.change(editor, { target: { value: "public class Main {}" } });

        expect(screen.getByRole("button", { name: /Run Analysis/i })).not.toBeDisabled();
    });

    it("handles successful analysis and displays results", async () => {
        const mockData = {
            executionOutput: "Hello World",
            aiAnalysis: {
                severity: "LOW",
                rootCause: "Success",
                explanation: "Code ran perfectly.",
            },
        };

        axios.post.mockResolvedValueOnce({ data: mockData });

        render(<AnalyzerDashboard />);
        const editor = screen.getByTestId("monaco-editor");
        fireEvent.change(editor, { target: { value: "System.out.println(\"Hello World\");" } });

        fireEvent.click(screen.getByRole("button", { name: /Run Analysis/i }));

        await waitFor(() => {
            expect(axios.post).toHaveBeenCalledWith("/api/analyze", {
                content: "System.out.println(\"Hello World\");",
                type: "log_or_code",
            });
            expect(screen.getByText(/Hello World/i)).toBeInTheDocument();
            expect(screen.getByText(/Success/i)).toBeInTheDocument();
            expect(screen.getByText(/Code ran perfectly./i)).toBeInTheDocument();
        });
    });

    it("displays compilation errors when present", async () => {
        const mockData = {
            compilationErrors: ["Line 1: ';' expected"],
            aiAnalysis: {
                severity: "MEDIUM",
                rootCause: "Syntax Error",
                explanation: "Missing semicolon.",
                correctedCode: "System.out.println(\"Fixed\");"
            },
        };

        axios.post.mockResolvedValueOnce({ data: mockData });

        render(<AnalyzerDashboard />);
        const editor = screen.getByTestId("monaco-editor");
        fireEvent.change(editor, { target: { value: "invalid code" } });

        fireEvent.click(screen.getByRole("button", { name: /Run Analysis/i }));

        await waitFor(() => {
            expect(screen.getByText(/Compilation Errors/i)).toBeInTheDocument();
            expect(screen.getByText(/Line 1: ';' expected/i)).toBeInTheDocument();
            expect(screen.getByText(/Suggested Fix/i)).toBeInTheDocument();
            expect(screen.getByText(/System.out.println\("Fixed"\);/i)).toBeInTheDocument();
        });
    });

    it("shows loading state during analysis", async () => {
        axios.post.mockImplementationOnce(() => new Promise((resolve) => setTimeout(resolve, 100)));

        render(<AnalyzerDashboard />);
        const editor = screen.getByTestId("monaco-editor");
        fireEvent.change(editor, { target: { value: "code" } });

        fireEvent.click(screen.getByRole("button", { name: /Run Analysis/i }));

        expect(screen.getByText(/Analyzing.../i)).toBeInTheDocument();
        expect(screen.getByRole("button", { name: /Analyzing.../i })).toBeDisabled();
    });
});
