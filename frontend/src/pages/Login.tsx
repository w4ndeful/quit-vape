import { FormEvent, useState } from "react";
import { api } from "../api/client";
import { AuthUser, useAuthStore } from "../store/auth";

type Mode = "login" | "register";

interface AuthResponse {
    token: string;
    userId: number;
    email: string;
    displayName: string;
    role: "USER" | "ADMIN";
}

export function Login() {
    const [mode, setMode] = useState<Mode>("login");
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [displayName, setDisplayName] = useState("");
    const [quitDate, setQuitDate] = useState(new Date().toISOString().slice(0, 10));
    const [dailyVapeCost, setDailyVapeCost] = useState("");
    const [cartridgesPerDay, setCartridgesPerDay] = useState("");
    const [error, setError] = useState<string | null>(null);
    const [submitting, setSubmitting] = useState(false);
    const setSession = useAuthStore((s) => s.setSession);

    const onSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setError(null);
        setSubmitting(true);
        try {
            const payload: Record<string, unknown> = mode === "register"
                ? {
                      email, password, displayName,
                      quitDate: quitDate || null,
                      dailyVapeCost: dailyVapeCost ? Number(dailyVapeCost) : null,
                      cartridgesPerDay: cartridgesPerDay ? Number(cartridgesPerDay) : null
                  }
                : { email, password };
            const r = await api.post<AuthResponse>(`/auth/${mode}`, payload);
            const user: AuthUser = {
                id: r.data.userId,
                email: r.data.email,
                displayName: r.data.displayName,
                role: r.data.role
            };
            setSession(r.data.token, user);
        } catch (err: any) {
            if (err.response?.status === 409) setError("Цей email вже зареєстровано");
            else if (err.response?.status === 401) setError("Невірний email або пароль");
            else if (err.response?.status === 400) setError("Перевірте поля форми");
            else setError("Помилка з'єднання з сервером");
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <div className="auth-page">
            <form className="auth-card form" onSubmit={onSubmit}>
                <div className="brand">Quit Vape</div>

                <div className="tabs">
                    <button type="button"
                            className={mode === "login" ? "active" : ""}
                            onClick={() => { setMode("login"); setError(null); }}>
                        Вхід
                    </button>
                    <button type="button"
                            className={mode === "register" ? "active" : ""}
                            onClick={() => { setMode("register"); setError(null); }}>
                        Реєстрація
                    </button>
                </div>

                {mode === "register" && (
                    <div className="field">
                        <label className="field-label" htmlFor="displayName">Ім'я</label>
                        <input id="displayName" className="input"
                               value={displayName}
                               onChange={(e) => setDisplayName(e.target.value)}
                               required minLength={1} maxLength={120} />
                    </div>
                )}

                <div className="field">
                    <label className="field-label" htmlFor="email">Email</label>
                    <input id="email" className="input" type="email" autoComplete="email"
                           value={email} onChange={(e) => setEmail(e.target.value)} required />
                </div>

                <div className="field">
                    <label className="field-label" htmlFor="password">Пароль</label>
                    <input id="password" className="input" type="password"
                           autoComplete={mode === "register" ? "new-password" : "current-password"}
                           value={password} onChange={(e) => setPassword(e.target.value)}
                           required minLength={mode === "register" ? 8 : 1} />
                    {mode === "register" && (
                        <span className="field-hint">Мінімум 8 символів</span>
                    )}
                </div>

                {mode === "register" && (
                    <>
                        <div className="field">
                            <label className="field-label" htmlFor="quitDate">Дата відмови</label>
                            <input id="quitDate" className="input" type="date"
                                   value={quitDate}
                                   onChange={(e) => setQuitDate(e.target.value)} />
                            <span className="field-hint">З якого дня ви рахуєте чистий період.</span>
                        </div>
                        <div className="field">
                            <label className="field-label" htmlFor="dailyVapeCost">Витрати на вейп (₴/день)</label>
                            <input id="dailyVapeCost" className="input" type="number" min="0" step="0.01"
                                   value={dailyVapeCost}
                                   onChange={(e) => setDailyVapeCost(e.target.value)}
                                   placeholder="напр. 80" />
                        </div>
                        <div className="field">
                            <label className="field-label" htmlFor="cartridgesPerDay">Картриджів на день</label>
                            <input id="cartridgesPerDay" className="input" type="number" min="0" step="0.1"
                                   value={cartridgesPerDay}
                                   onChange={(e) => setCartridgesPerDay(e.target.value)}
                                   placeholder="напр. 1" />
                        </div>
                    </>
                )}

                {error && <div className="alert alert-error" role="alert">{error}</div>}

                <button type="submit" className="btn" disabled={submitting}>
                    {submitting ? "..." : mode === "login" ? "Увійти" : "Створити акаунт"}
                </button>
            </form>
        </div>
    );
}
