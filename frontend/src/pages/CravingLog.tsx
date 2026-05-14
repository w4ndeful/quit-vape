import { FormEvent, useEffect, useState } from "react";
import { api } from "../api/client";

const TRIGGERS: Record<string, string> = {
    STRESS: "Стрес",
    BOREDOM: "Нудьга",
    SOCIAL: "Соц. ситуація",
    AFTER_MEAL: "Після їжі",
    ALCOHOL: "Алкоголь",
    COFFEE: "Кава",
    NEGATIVE_EMOTIONS: "Негативні емоції",
    OTHER: "Інше"
};

interface CravingDto {
    id: number;
    occurredAt: string;
    intensity: number;
    trigger: keyof typeof TRIGGERS | null;
    note: string | null;
    resisted: boolean;
}

export function CravingLog() {
    const [intensity, setIntensity] = useState(5);
    const [trigger, setTrigger] = useState<keyof typeof TRIGGERS>("STRESS");
    const [resisted, setResisted] = useState(true);
    const [note, setNote] = useState("");
    const [submitting, setSubmitting] = useState(false);
    const [flash, setFlash] = useState<string | null>(null);
    const [recent, setRecent] = useState<CravingDto[]>([]);
    const [days, setDays] = useState(14);

    const refresh = (range = days) =>
        api.get<CravingDto[]>(`/cravings?days=${range}`).then((r) => setRecent(r.data));

    useEffect(() => { refresh(days).catch(() => {}); }, [days]);

    const onSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setSubmitting(true);
        setFlash(null);
        try {
            await api.post("/cravings", {
                occurredAt: new Date().toISOString(),
                intensity, trigger, resisted,
                note: note || null
            });
            setNote("");
            setFlash(resisted ? "Чудово, ви протистояли тязі!" : "Збережено. Не здавайтеся.");
            await refresh();
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <>
            <header className="page-header"><h1>Журнал тяги</h1></header>

            <form className="card form" onSubmit={onSubmit}>
                <h2>Зафіксувати тягу</h2>

                <div className="field">
                    <label className="field-label">Інтенсивність</label>
                    <div className="range-row">
                        <input type="range" min={1} max={10} value={intensity}
                               onChange={(e) => setIntensity(Number(e.target.value))} />
                        <span className="range-value">{intensity}</span>
                    </div>
                    <span className="field-hint">1 — ледь помітна, 10 — нездоланна</span>
                </div>

                <div className="field">
                    <label className="field-label" htmlFor="trigger">Тригер</label>
                    <select id="trigger" className="select" value={trigger}
                            onChange={(e) => setTrigger(e.target.value as keyof typeof TRIGGERS)}>
                        {Object.entries(TRIGGERS).map(([k, v]) => (
                            <option key={k} value={k}>{v}</option>
                        ))}
                    </select>
                </div>

                <div className="field">
                    <label className="field-label" htmlFor="note">Нотатка (необов'язково)</label>
                    <textarea id="note" className="textarea" value={note}
                              onChange={(e) => setNote(e.target.value)}
                              placeholder="Що допомогло або заважало?" />
                </div>

                <label className="checkbox-row">
                    <input type="checkbox" checked={resisted}
                           onChange={(e) => setResisted(e.target.checked)} />
                    Я протистояв тязі
                </label>

                {flash && <div className="alert alert-success">{flash}</div>}

                <div className="btn-row">
                    <button type="submit" className="btn" disabled={submitting}>
                        {submitting ? "..." : "Зберегти"}
                    </button>
                </div>
            </form>

            <section className="card">
                <div className="page-header" style={{ marginBottom: 0 }}>
                    <h2>Журнал</h2>
                    <select className="select" style={{ width: "auto" }}
                            value={days} onChange={(e) => setDays(Number(e.target.value))}>
                        <option value={7}>7 днів</option>
                        <option value={14}>14 днів</option>
                        <option value={30}>30 днів</option>
                        <option value={90}>90 днів</option>
                    </select>
                </div>
                {recent.length === 0 && (
                    <p className="empty-state">Поки що немає записів.</p>
                )}
                {recent.length > 0 && (
                    <ul style={{ listStyle: "none", padding: 0, margin: 0, display: "flex", flexDirection: "column", gap: 8 }}>
                        {recent.map((c) => (
                            <li key={c.id} style={{
                                display: "flex",
                                justifyContent: "space-between",
                                padding: "10px 12px",
                                border: "1px solid var(--color-border)",
                                borderRadius: "var(--radius-md)",
                                gap: 12
                            }}>
                                <div>
                                    <div style={{ fontWeight: 600 }}>
                                        {c.trigger ? TRIGGERS[c.trigger] : "—"} · інт. {c.intensity}
                                    </div>
                                    <div style={{ fontSize: "0.8rem", color: "var(--color-text-muted)" }}>
                                        {new Date(c.occurredAt).toLocaleString("uk-UA")}
                                    </div>
                                </div>
                                <span style={{
                                    alignSelf: "center",
                                    fontSize: "0.8rem",
                                    fontWeight: 600,
                                    color: c.resisted ? "var(--color-success)" : "var(--color-danger)"
                                }}>
                                    {c.resisted ? "Протистояв" : "Не зміг"}
                                </span>
                            </li>
                        ))}
                    </ul>
                )}
            </section>
        </>
    );
}
