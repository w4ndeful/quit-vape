import { Routes, Route, Navigate } from "react-router-dom";
import { Dashboard } from "./pages/Dashboard";
import { Login } from "./pages/Login";
import { CravingLog } from "./pages/CravingLog";
import { Stats } from "./pages/Stats";
import { Profile } from "./pages/Profile";
import { Achievements } from "./pages/Achievements";
import { Layout } from "./components/Layout";
import { useAuthStore } from "./store/auth";

export function App() {
    const token = useAuthStore((s) => s.token);
    if (!token) return <Login />;

    return (
        <Layout>
            <Routes>
                <Route path="/" element={<Dashboard />} />
                <Route path="/cravings" element={<CravingLog />} />
                <Route path="/stats" element={<Stats />} />
                <Route path="/achievements" element={<Achievements />} />
                <Route path="/profile" element={<Profile />} />
                <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
        </Layout>
    );
}
