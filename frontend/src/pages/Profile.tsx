import { FormEvent, useEffect, useState } from "react";
import { api } from "../api/client";
import { useAuthStore } from "../store/auth";

interface Me {
    id: number;
    email: string;
    displayName: string;
    quitDate: string | null;
    dailyVapeCost: number | null;
    cartridgesPerDay: number | null;
    role: "USER" | "ADMIN";
}

export function Profile() {
    const [me, setMe] = useState<Me | null>(null);
    const [displayName, setDisplayName] = useState("");
    const [quitDate, setQuitDate] = useState("");
    const [dailyVapeCost, setDailyVapeCost] = useState("");
    const [cartridgesPerDay, setCartridgesPerDay] = useState("");
    const [saving, setSaving] = useState(false);
    const [deleting, setDeleting] = useState(false);
    const [flash, setFlash] = useState<string | null>(null);
    const setUser = useAuthStore((s) => s.setUser);
    const logout = useAuthStore((s) => s.logout);

    useEffect(() => {
        api.get<Me>("/users/me").then((r) => {
            setMe(r.data);
            setDisplayName(r.data.displayName);
            setQuitDate(r.data.quitDate ?? "");
            setDailyVapeCost(r.data.dailyVapeCost?.toString() ?? "");
            setCartridgesPerDay(r.data.cartridgesPerDay?.toString() ?? "");
        }).catch(() => {});
    }, []);

    const onSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setSaving(true);
        setFlash(null);
        try {
            const payload: Record<string, unknown> = { displayName };
            if (quitDate) payload.quitDate = quitDate;
            if (dailyVapeCost) payload.dailyVapeCost = Number(dailyVapeCost);
            if (cartridgesPerDay) payload.cartridgesPerDay = Number(cartridgesPerDay);
            const r = await api.put<Me>("/users/me", payload);
            setMe(r.data);
            setUser({ id: r.data.id, email: r.data.email,
                displayName: r.data.displayName, role: r.data.role });
            setFlash("Профіль збережено.");
        } finally {
            setSaving(false);
        }
    };

    const onDelete = async () => {
        const ok = window.confirm(
            "Видалити обліковий запис разом з усіма даними?\n\nЦю дію не можна скасувати."
        );
        if (!ok) return;
        setDeleting(true);
        try {
            await api.delete("/users/me");
            logout();
        } catch {
            setDeleting(false);
            setFlash(null);
            alert("Не вдалося видалити обліковий запис.");
        }
    };

    return (
        <>
            <header className="page-header"><h1>Профіль</h1></header>

            <form className="card form" onSubmit={onSubmit}>
                <div className="field">
                    <label className="field-label">Email</label>
                    <input className="input" type="email" value={me?.email ?? ""} disabled />
                </div>

                <div className="field">
                    <label className="field-label" htmlFor="displayName">Ім'я</label>
                    <input id="displayName" className="input" value={displayName}
                           onChange={(e) => setDisplayName(e.target.value)}
                           required maxLength={120} />
                </div>

                <div className="field">
                    <label className="field-label" htmlFor="quitDate">Дата відмови</label>
                    <input id="quitDate" className="input" type="date"
                           value={quitDate}
                           onChange={(e) => setQuitDate(e.target.value)} />
                    <span className="field-hint">Звідси рахуються дні без вейпу та зекономлені кошти.</span>
                </div>

                <div className="field">
                    <label className="field-label" htmlFor="dailyVapeCost">Витрати на вейп (₴/день)</label>
                    <input id="dailyVapeCost" className="input" type="number" min="0" step="0.01"
                           value={dailyVapeCost}
                           onChange={(e) => setDailyVapeCost(e.target.value)} />
                </div>

                <div className="field">
                    <label className="field-label" htmlFor="cartridgesPerDay">Картриджів на день</label>
                    <input id="cartridgesPerDay" className="input" type="number" min="0" step="0.1"
                           value={cartridgesPerDay}
                           onChange={(e) => setCartridgesPerDay(e.target.value)} />
                    <span className="field-hint">Скільки картриджів використовували до відмови.</span>
                </div>

                {flash && <div className="alert alert-success">{flash}</div>}

                <div className="btn-row">
                    <button type="submit" className="btn" disabled={saving}>
                        {saving ? "..." : "Зберегти"}
                    </button>
                </div>
            </form>

            <section className="card">
                <h2>Видалити обліковий запис</h2>
                <p className="metric-hint">
                    Усі ваші чек-іни, тяги та досягнення буде безповоротно видалено.
                </p>
                <div className="btn-row">
                    <button type="button" className="btn btn-danger"
                            disabled={deleting} onClick={onDelete}>
                        {deleting ? "..." : "Видалити мій акаунт"}
                    </button>
                </div>
            </section>
        </>
    );
}
