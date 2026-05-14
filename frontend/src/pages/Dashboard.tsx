import { useEffect, useState } from "react";
import { api } from "../api/client";
import { useAuthStore } from "../store/auth";

interface Streak { currentStreak: number; daysSinceQuit: number; }
interface Me {
    id: number;
    email: string;
    displayName: string;
    quitDate: string | null;
    dailyVapeCost: number | null;
    cartridgesPerDay: number | null;
    role: "USER" | "ADMIN";
}

export function Dashboard() {
    const [streak, setStreak] = useState<Streak | null>(null);
    const [me, setMe] = useState<Me | null>(null);
    const [note, setNote] = useState("");
    const [busy, setBusy] = useState<string | null>(null);
    const [flash, setFlash] = useState<string | null>(null);
    const setUser = useAuthStore((s) => s.setUser);

    useEffect(() => {
        let cancelled = false;
        Promise.all([
            api.get<Streak>("/check-ins/streak"),
            api.get<Me>("/users/me")
        ]).then(([s, m]) => {
            if (cancelled) return;
            setStreak(s.data);
            setMe(m.data);
            setUser({ id: m.data.id, email: m.data.email,
                displayName: m.data.displayName, role: m.data.role });
        }).catch(() => {});
        return () => { cancelled = true; };
    }, [setUser]);

    const submit = async (status: "CLEAN" | "SLIPPED" | "RELAPSED") => {
        setBusy(status);
        setFlash(null);
        try {
            const now = new Date();
            const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`;
            await api.post("/check-ins", { date: today, status, note: note || null });
            const r = await api.get<Streak>("/check-ins/streak");
            setStreak(r.data);
            setNote("");
            setFlash(status === "CLEAN"
                ? "Чек-ін збережено. Так тримати!"
                : "Чек-ін збережено.");
        } finally {
            setBusy(null);
        }
    };

    const daysSince = streak?.daysSinceQuit ?? 0;
    const moneySaved = me?.dailyVapeCost ? Number(me.dailyVapeCost) * daysSince : null;
    const cartridgesAvoided = me?.cartridgesPerDay
        ? Number(me.cartridgesPerDay) * daysSince
        : null;

    return (
        <>
            <header className="page-header">
                <h1>Привіт, {me?.displayName ?? "друже"}</h1>
            </header>

            {flash && <div className="alert alert-success">{flash}</div>}

            <section className="metrics">
                <div className="metric">
                    <span className="metric-label">Поточна серія</span>
                    <span className="metric-value">{streak?.currentStreak ?? "—"}</span>
                    <span className="metric-hint">днів поспіль без вейпу</span>
                </div>
                <div className="metric">
                    <span className="metric-label">Днів з моменту відмови</span>
                    <span className="metric-value">{streak?.daysSinceQuit ?? "—"}</span>
                    <span className="metric-hint">
                        {me?.quitDate
                            ? `від ${me.quitDate}`
                            : "Встановіть дату відмови у профілі"}
                    </span>
                </div>
                <div className="metric">
                    <span className="metric-label">Зекономлено</span>
                    <span className="metric-value">
                        {moneySaved !== null ? `${moneySaved.toFixed(0)} ₴` : "—"}
                    </span>
                    <span className="metric-hint">
                        {me?.dailyVapeCost
                            ? `${me.dailyVapeCost} ₴/день`
                            : "Вкажіть вартість у профілі"}
                    </span>
                </div>
                <div className="metric">
                    <span className="metric-label">Уникнуті картриджі</span>
                    <span className="metric-value">
                        {cartridgesAvoided !== null
                            ? cartridgesAvoided.toFixed(cartridgesAvoided >= 10 ? 0 : 1)
                            : "—"}
                    </span>
                    <span className="metric-hint">
                        {me?.cartridgesPerDay
                            ? `${me.cartridgesPerDay} шт./день`
                            : "Вкажіть споживання у профілі"}
                    </span>
                </div>
            </section>

            <section className="card">
                <h2>Чек-ін на сьогодні</h2>
                <p className="metric-hint">Як минув день? Це формує вашу серію.</p>

                <div className="field">
                    <label className="field-label" htmlFor="checkin-note">Коментар (необов'язково)</label>
                    <textarea id="checkin-note" className="textarea" value={note}
                              onChange={(e) => setNote(e.target.value)}
                              placeholder="Що було сьогодні?" />
                </div>

                <div className="status-row">
                    <button className="status-btn clean" disabled={busy !== null}
                            onClick={() => submit("CLEAN")}>
                        <span className="status-label">✓ Чистий день</span>
                        <span className="status-hint">Жодних затяжок</span>
                    </button>
                    <button className="status-btn slipped" disabled={busy !== null}
                            onClick={() => submit("SLIPPED")}>
                        <span className="status-label">⚠ Зірвався</span>
                        <span className="status-hint">Одиничний випадок</span>
                    </button>
                    <button className="status-btn relapse" disabled={busy !== null}
                            onClick={() => submit("RELAPSED")}>
                        <span className="status-label">↺ Повернувся</span>
                        <span className="status-hint">Знову вейпю</span>
                    </button>
                </div>
            </section>
        </>
    );
}
