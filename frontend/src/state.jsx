import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api, basic, problem } from './api';

const UserContext = createContext(null);
const ToastContext = createContext(null);
export const useUser = () => useContext(UserContext);
export const useToast = () => useContext(ToastContext);

export function Providers({ children }) {
  const [user, setUser] = useState(null);
  const [toast, setToast] = useState(null);
  const announce = useCallback((message, error = false) => setToast({ message, error }), []);
  useEffect(() => {
    if (!toast) return;
    const timer = setTimeout(() => setToast(null), 4200);
    return () => clearTimeout(timer);
  }, [toast]);

  async function login(email, password) {
    const authorization = basic(email.trim(), password);
    const { data } = await api.get('/auth/me', { headers: { Authorization: authorization } });
    api.defaults.headers.common.Authorization = authorization;
    setUser(data);
    return data;
  }
  async function logout() {
    try { await api.post('/auth/logout'); }
    finally { delete api.defaults.headers.common.Authorization; setUser(null); }
  }

  return <UserContext.Provider value={{ user, login, logout, setUser }}>
    <ToastContext.Provider value={announce}>
      {children}
      {toast && <div className={toast.error ? 'toast danger' : 'toast'} role="status">{toast.message}</div>}
    </ToastContext.Provider>
  </UserContext.Provider>;
}

export function useLoad(load, keys) {
  const [state, setState] = useState({ loading: true, data: null, error: '' });
  const [version, setVersion] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    setState({ loading: true, data: null, error: '' });
    Promise.resolve().then(() => load(controller.signal)).then(data => {
      if (!controller.signal.aborted) setState({ loading: false, data, error: '' });
    }).catch(error => {
      if (!controller.signal.aborted) setState({ loading: false, data: null, error: problem(error) });
    });
    return () => controller.abort();
  }, [...keys, version]);
  return { ...state, reload: () => setVersion(value => value + 1) };
}
