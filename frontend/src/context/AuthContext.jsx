import { createContext, useContext, useState } from "react";
import { api } from "@/lib/api";

const AuthContext = createContext(undefined);

function getInitialUser() {
  try {
    const storedUser = localStorage.getItem("user");
    const storedToken = localStorage.getItem("token");
    if (storedUser && storedToken) {
      return JSON.parse(storedUser);
    }
  } catch {
    // Fallback if parsing fails
  }
  return null;
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(getInitialUser);
  const [isLoading] = useState(false);

  function persistSession(data) {
    const loggedInUser = {
      userId: data.userId,
      name: data.name,
      email: data.email,
      phone: data.phone,
      role: data.role,
    };
    localStorage.setItem("token", data.token);
    localStorage.setItem("user", JSON.stringify(loggedInUser));
    setUser(loggedInUser);
  }

  async function login(credentials) {
    const response = await api.post("/api/auth/login", credentials);
    persistSession(response.data);
  }

  async function register(data) {
    const response = await api.post("/api/auth/register", data);
    persistSession(response.data);
  }

  function updateUser(updatedData) {
    setUser((prev) => {
      if (!prev) return prev;
      const updated = { ...prev, ...updatedData };
      localStorage.setItem("user", JSON.stringify(updated));
      return updated;
    });
  }

  function logout() {
    localStorage.removeItem("token");
    localStorage.removeItem("user");
    sessionStorage.clear();
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, isLoading, login, register, updateUser, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
}
