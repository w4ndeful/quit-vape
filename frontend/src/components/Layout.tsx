import { ReactNode } from "react";
import { NavLink } from "react-router-dom";
import { useAuthStore } from "../store/auth";

export function Layout({ children }: { children: ReactNode }) {
    const user = useAuthStore((s) => s.user);
    const logout = useAuthStore((s) => s.logout);

    return (
        <div className="app-shell">
            <nav className="nav">
                <div className="nav-inner">
                    <span className="nav-brand">Quit Vape</span>
                    <ul className="nav-links">
                        <li><NavLink to="/" end>Огляд</NavLink></li>
                        <li><NavLink to="/cravings">Тяга</NavLink></li>
                        <li><NavLink to="/stats">Статистика</NavLink></li>
                        <li><NavLink to="/achievements">Досягнення</NavLink></li>
                        <li><NavLink to="/profile">Профіль</NavLink></li>
                    </ul>
                    <div className="nav-user">
                        {user && <span>{user.displayName}</span>}
                        <button className="btn btn-ghost" onClick={logout}>Вийти</button>
                    </div>
                </div>
            </nav>
            <main className="page">{children}</main>
        </div>
    );
}
