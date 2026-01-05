import { useState } from "react";
import Editor from "@monaco-editor/react";
import axios from "../api/axios";

export default function AnalyzerDashboard() {
    const [input, setInput] = useState("");
    const [result, setResult] = useState(null);
    const [loading, setLoading] = useState(false);
    const [language, setLanguage] = useState("java");

    const analyze = async () => {
        if (!input.trim()) {
            return;
        }

        setLoading(true);
        setResult(null);

        try {
            const res = await axios.post("/api/analyze", {
                content: input,
                type: "log_or_code",
                language: language,
            });
            setResult(res.data);
        } catch (err) {
            console.error(err.response?.data || err.message);
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="h-full flex flex-col gap-6">
            <header className="flex items-center justify-between">
                <div>
                    <h2 className="text-2xl font-bold text-white mb-1">Code Analyzer</h2>
                    <p className="text-slate-400 text-sm">Detect anomalies and root causes instantly.</p>
                </div>
                <button
                    onClick={analyze}
                    disabled={loading || !input.trim()}
                    className="btn-primary flex items-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed"
                >
                    {loading ? (
                        <>
                            <svg className="animate-spin h-4 w-4 text-white" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24">
                                <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4"></circle>
                                <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
                            </svg>
                            Analyzing...
                        </>
                    ) : (
                        "Run Analysis"
                    )}
                </button>
            </header>

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 h-[600px]">
                {/* Editor Section */}
                <div className="glass-card overflow-hidden flex flex-col">
                    <div className="bg-slate-900/50 px-4 py-2 border-b border-slate-700/50 flex justify-between items-center">
                        <div className="flex items-center gap-3">
                            <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider">Input</span>
                            <select
                                value={language}
                                onChange={(e) => setLanguage(e.target.value)}
                                className="bg-slate-800 text-slate-300 text-xs rounded border border-slate-700 px-2 py-1 focus:outline-none focus:border-blue-500"
                            >
                                <option value="java">Java</option>
                                <option value="python">Python</option>
                            </select>
                        </div>
                        <span className="text-xs text-slate-500">Monaco Editor</span>
                    </div>
                    <div className="flex-1">
                        <Editor
                            height="100%"
                            theme="vs-dark"
                            language={language}
                            value={input}
                            onChange={(v) => setInput(v || "")}
                            options={{
                                minimap: { enabled: false },
                                fontSize: 13,
                                padding: { top: 16 },
                                scrollBeyondLastLine: false,
                                fontFamily: "'JetBrains Mono', 'Fira Code', monospace",
                            }}
                        />
                    </div>
                </div>

                {/* Results Section */}
                <div className="glass-card p-6 overflow-y-auto">
                    {!result && !loading && (
                        <div className="h-full flex flex-col items-center justify-center text-slate-500">
                            <svg className="w-16 h-16 mb-4 opacity-20" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z"></path>
                            </svg>
                            <p>Enter logs or code and click Analyze to see results.</p>
                        </div>
                    )}

                    {result && (
                        <div className="space-y-6 animate-fade-in">
                            {/* Compilation Errors */}
                            {result.compilationErrors && result.compilationErrors.length > 0 && (
                                <div className="bg-red-500/10 border border-red-500/20 rounded-xl p-4">
                                    <h3 className="text-red-400 text-sm font-bold uppercase tracking-wider mb-3 flex items-center gap-2">
                                        <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
                                        </svg>
                                        Compilation Errors
                                    </h3>
                                    <ul className="space-y-2">
                                        {result.compilationErrors.map((msg, i) => (
                                            <li key={i} className="text-red-300 text-sm font-mono bg-red-500/10 px-3 py-2 rounded">
                                                {msg}
                                            </li>
                                        ))}
                                    </ul>
                                </div>
                            )}

                            {/* Execution Output (Fast Path) */}
                            {result.executionOutput !== undefined && result.executionOutput !== "" && (
                                <div className="bg-green-500/10 border border-green-500/20 rounded-xl p-4 animate-fade-in">
                                    <h3 className="text-green-400 text-sm font-bold uppercase tracking-wider mb-2 flex items-center gap-2">
                                        <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M14.752 11.168l-3.197-2.132A1 1 0 0010 9.87v4.263a1 1 0 001.555.832l3.197-2.132a1 1 0 000-1.664z"></path>
                                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M21 12a9 9 0 11-18 0 9 9 0 0118 0z"></path>
                                        </svg>
                                        Output
                                    </h3>
                                    <pre className="text-green-300 font-mono text-sm whitespace-pre-wrap">
                                        {result.executionOutput}
                                    </pre>
                                </div>
                            )}

                            {/* AI Analysis */}
                            {result.aiAnalysis && (
                                <div>
                                    <div className="flex items-center gap-3 mb-6">
                                        <h3 className="text-lg font-bold text-white">Analysis Report</h3>
                                        <span className={`px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wide ${result.aiAnalysis.severity === 'HIGH' ? 'bg-red-500/20 text-red-400 border border-red-500/30' :
                                            result.aiAnalysis.severity === 'MEDIUM' ? 'bg-yellow-500/20 text-yellow-400 border border-yellow-500/30' :
                                                'bg-green-500/20 text-green-400 border border-green-500/30'
                                            }`}>
                                            {result.aiAnalysis.severity || 'UNKNOWN'} Severity
                                        </span>
                                    </div>

                                    <div className="space-y-4">
                                        <div className="group">
                                            <h4 className="text-xs font-semibold text-slate-500 uppercase tracking-wider mb-1">Root Cause</h4>
                                            <p className="text-slate-200 bg-slate-900/50 p-3 rounded-lg border border-slate-700/50">
                                                {result.aiAnalysis.rootCause || "N/A"}
                                            </p>
                                        </div>

                                        {/* Suggestion Section */}
                                        {result.aiAnalysis.suggestion && (
                                            <div>
                                                <h4 className="text-xs font-semibold text-slate-500 uppercase tracking-wider mb-1">Suggestion</h4>
                                                <p className="text-blue-300 bg-blue-500/10 border border-blue-500/20 p-3 rounded-lg text-sm">
                                                    {result.aiAnalysis.suggestion}
                                                </p>
                                            </div>
                                        )}

                                        <div>
                                            <h4 className="text-xs font-semibold text-slate-500 uppercase tracking-wider mb-1">Explanation</h4>
                                            <p className="text-slate-300 leading-relaxed">
                                                {result.aiAnalysis.explanation || "No explanation provided."}
                                            </p>
                                        </div>

                                        {/* Corrected Code Section */}
                                        {result.aiAnalysis.correctedCode && (
                                            <div className="bg-blue-500/10 border border-blue-500/20 rounded-xl p-4 animate-fade-in">
                                                <h3 className="text-blue-400 text-sm font-bold uppercase tracking-wider mb-2 flex items-center gap-2">
                                                    <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M10 20l4-16m4 4l4 4-4 4M6 16l-4-4 4-4" />
                                                    </svg>
                                                    Suggested Fix
                                                </h3>
                                                <pre className="text-blue-300 font-mono text-sm whitespace-pre-wrap bg-slate-900/50 p-3 rounded-lg border border-slate-700/50 overflow-x-auto">
                                                    {result.aiAnalysis.correctedCode}
                                                </pre>
                                            </div>
                                        )}
                                    </div>
                                </div>
                            )}
                        </div>
                    )}
                </div>
            </div>
        </div>
    );
}