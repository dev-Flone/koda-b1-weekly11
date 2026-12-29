import { createContext, useContext, useEffect, useMemo, useState } from "react";
import api, { accessToken, setAccessToken } from "../services/api";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);
  const [sessionExpired, setSessionExpired] = useState(false);
  const [authError, setAuthError] = useState("");

  useEffect(() => {
    let active = true;
    const onUnauthorized = () => {
      const hadSession = Boolean(accessToken);
      setAccessToken(null);
      setUser(null);
      setSessionExpired(hadSession);
    };
    window.addEventListener("kodadesk:unauthorized", onUnauthorized);
    if (!accessToken) {
      setLoading(false);
    } else {
      api
        .get("/auth/me")
        .then(({ data }) => {
          if (active) {
            setUser(data);
            setAuthError("");
          }
        })
        .catch((err) => {
          if (!active) return;
          if (err.response?.status === 401) {
            setSessionExpired(true);
          } else {
            setAuthError(
              "Could not load your workspace. Check your connection and try again.",
            );
          }
        })
        .finally(() => {
          if (active) setLoading(false);
        });
    }
    return () => {
      active = false;
      window.removeEventListener("kodadesk:unauthorized", onUnauthorized);
    };
  }, []);

  async function retryCurrentUser() {
    setLoading(true);
    setAuthError("");
    try {
      const { data } = await api.get("/auth/me");
      setUser(data);
    } catch (err) {
      if (err.response?.status !== 401)
        setAuthError(
          "Could not load your workspace. Check your connection and try again.",
        );
    } finally {
      setLoading(false);
    }
  }

  async function login(username, password) {
    const { data } = await api.post("/auth/login", { username, password });
    setAccessToken(data.accessToken);
    const { data: currentUser } = await api.get("/auth/me");
    setUser(currentUser);
    setSessionExpired(false);
    setAuthError("");
    return currentUser;
  }

  async function register(payload) {
    const { data } = await api.post("/auth/register", payload);
    return data;
  }

  function logout() {
    setAccessToken(null);
    setUser(null);
    setSessionExpired(false);
    setAuthError("");
  }

  const value = useMemo(
    () => ({
      user,
      loading,
      sessionExpired,
      authError,
      retryCurrentUser,
      login,
      register,
      logout,
    }),
    [user, loading, sessionExpired, authError],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
