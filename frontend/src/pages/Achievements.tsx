import { useEffect, useState } from "react";
import { api } from "../api/client";

interface AchievementView {
    id: number;
    code: string;
    title: string;
    description: string;
    daysClean: number;
    awarded: boolean;
}

const ICONS: Record<string, string> = {
    DAY_1: "🌱", DAY_3: "💪", WEEK_1: "🏅", WEEK_2: "🌿",
    MONTH_1: "🥉", MONTH_3: "🥈", MONTH_6: "🥇", YEAR_1: "🏆"
};

export function Achievements() {
    const [items, setItems] = useState<AchievementView[]>([]);

    useEffect(() => {
        api.get<AchievementView[]>("/achievements")
            .then((r) => setItems(r.data))
            .catch(() => setItems([]));
    }, []);

    const awarded = items.filter((a) => a.awarded).length;

    return (
        <>
            <header className="page-header">
                <h1>Досягнення</h1>
                <span className="metric-hint">{awarded} / {items.length} здобуто</span>
            </header>

            {items.length === 0 ? (
                <p className="empty-state">Список досягнень порожній.</p>
            ) : (
                <div className="achievement-grid">
                    {items.map((a) => (
                        <article key={a.id}
                                 className={`achievement ${a.awarded ? "awarded" : "locked"}`}>
                            <div className="achievement-icon">{ICONS[a.code] ?? "★"}</div>
                            <div className="achievement-title">{a.title}</div>
                            <div className="achievement-desc">{a.description}</div>
                            <div className="achievement-meta">
                                {a.awarded ? "Здобуто" : `${a.daysClean} ${dayLabel(a.daysClean)}`}
                            </div>
                        </article>
                    ))}
                </div>
            )}
        </>
    );
}

function dayLabel(n: number): string {
    const mod10 = n % 10;
    const mod100 = n % 100;
    if (mod10 === 1 && mod100 !== 11) return "день";
    if (mod10 >= 2 && mod10 <= 4 && (mod100 < 10 || mod100 >= 20)) return "дні";
    return "днів";
}
