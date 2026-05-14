import { useEffect, useState } from "react";
import {
    ResponsiveContainer, LineChart, Line, XAxis, YAxis,
    Tooltip, CartesianGrid, Legend, BarChart, Bar
} from "recharts";
import { api } from "../api/client";

interface DailyPoint { date: string; cravings: number; resisted: number; }
interface TriggerPoint { trigger: string; total: number; resisted: number; }

const TRIGGER_LABELS: Record<string, string> = {
    STRESS: "Стрес",
    BOREDOM: "Нудьга",
    SOCIAL: "Соц.",
    AFTER_MEAL: "Після їжі",
    ALCOHOL: "Алкоголь",
    COFFEE: "Кава",
    NEGATIVE_EMOTIONS: "Емоції",
    OTHER: "Інше"
};

export function Stats() {
    const [daily, setDaily] = useState<DailyPoint[]>([]);
    const [triggers, setTriggers] = useState<TriggerPoint[]>([]);
    const [days, setDays] = useState(14);

    useEffect(() => {
        api.get<DailyPoint[]>(`/cravings/daily?days=${days}`)
            .then((r) => setDaily(r.data))
            .catch(() => setDaily([]));
        api.get<TriggerPoint[]>(`/cravings/triggers?days=${days}`)
            .then((r) => setTriggers(r.data.map(t => ({
                ...t, trigger: TRIGGER_LABELS[t.trigger] ?? t.trigger
            }))))
            .catch(() => setTriggers([]));
    }, [days]);

    const totalCravings = daily.reduce((a, p) => a + p.cravings, 0);
    const totalResisted = daily.reduce((a, p) => a + p.resisted, 0);
    const successRate = totalCravings > 0
        ? Math.round((totalResisted / totalCravings) * 100)
        : null;

    return (
        <>
            <header className="page-header">
                <h1>Статистика</h1>
                <select className="select" style={{ width: "auto" }}
                        value={days} onChange={(e) => setDays(Number(e.target.value))}>
                    <option value={7}>7 днів</option>
                    <option value={14}>14 днів</option>
                    <option value={30}>30 днів</option>
                    <option value={90}>90 днів</option>
                </select>
            </header>

            <section className="metrics">
                <div className="metric">
                    <span className="metric-label">Потягів загалом</span>
                    <span className="metric-value">{totalCravings}</span>
                    <span className="metric-hint">за {days} днів</span>
                </div>
                <div className="metric">
                    <span className="metric-label">Протистояв</span>
                    <span className="metric-value">{totalResisted}</span>
                    <span className="metric-hint">успішних випадків</span>
                </div>
                <div className="metric">
                    <span className="metric-label">Успішність</span>
                    <span className="metric-value">{successRate !== null ? `${successRate}%` : "—"}</span>
                    <span className="metric-hint">резистентність</span>
                </div>
            </section>

            <section className="card">
                <h2>Динаміка тяги</h2>
                <div className="chart-wrapper" style={{ height: 320 }}>
                    {daily.length === 0 ? (
                        <p className="empty-state">Даних поки немає.</p>
                    ) : (
                        <ResponsiveContainer width="100%" height="100%">
                            <LineChart data={daily} margin={{ top: 8, right: 16, left: 0, bottom: 0 }}>
                                <CartesianGrid strokeDasharray="3 3" stroke="#e3eae8" />
                                <XAxis dataKey="date" stroke="#6b7a7d" fontSize={12} />
                                <YAxis stroke="#6b7a7d" fontSize={12} allowDecimals={false} />
                                <Tooltip />
                                <Legend />
                                <Line type="monotone" dataKey="cravings"
                                      name="Потяги" stroke="#c0392b" strokeWidth={2} dot={{ r: 3 }} />
                                <Line type="monotone" dataKey="resisted"
                                      name="Протистояв" stroke="#16a085" strokeWidth={2} dot={{ r: 3 }} />
                            </LineChart>
                        </ResponsiveContainer>
                    )}
                </div>
            </section>

            <section className="card">
                <h2>Розподіл за тригерами</h2>
                <div className="chart-wrapper" style={{ height: 320 }}>
                    {triggers.length === 0 ? (
                        <p className="empty-state">Потягу не зафіксовано.</p>
                    ) : (
                        <ResponsiveContainer width="100%" height="100%">
                            <BarChart data={triggers} margin={{ top: 8, right: 16, left: 0, bottom: 0 }}>
                                <CartesianGrid strokeDasharray="3 3" stroke="#e3eae8" />
                                <XAxis dataKey="trigger" stroke="#6b7a7d" fontSize={12} />
                                <YAxis stroke="#6b7a7d" fontSize={12} allowDecimals={false} />
                                <Tooltip />
                                <Legend />
                                <Bar dataKey="total" name="Усього" fill="#c0392b" radius={[4, 4, 0, 0]} />
                                <Bar dataKey="resisted" name="Протистояв" fill="#16a085" radius={[4, 4, 0, 0]} />
                            </BarChart>
                        </ResponsiveContainer>
                    )}
                </div>
            </section>
        </>
    );
}
