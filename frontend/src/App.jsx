
import { Routes, Route, Navigate } from "react-router-dom";
import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/AnalyzerDashboard";
import AnalyzerDashboard from "./pages/AnalyzerDashboard";
import Layout from "./components/Layout";

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/dashboard" element={<AnalyzerDashboard />} />
        <Route path="*" element={<Navigate to="/login" />} />
      </Route>
    </Routes>
  );
}
