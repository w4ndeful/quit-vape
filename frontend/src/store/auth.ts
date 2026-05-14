import { create } from "zustand";
import { persist } from "zustand/middleware";

export interface AuthUser {
    id: number;
    email: string;
    displayName: string;
    role: "USER" | "ADMIN";
}

interface AuthState {
    token: string | null;
    user: AuthUser | null;
    setSession: (token: string, user: AuthUser) => void;
    setUser: (user: AuthUser) => void;
    logout: () => void;
}

export const useAuthStore = create<AuthState>()(
    persist(
        (set) => ({
            token: null,
            user: null,
            setSession: (token, user) => set({ token, user }),
            setUser: (user) => set({ user }),
            logout: () => set({ token: null, user: null })
        }),
        { name: "quitvape-auth" }
    )
);
