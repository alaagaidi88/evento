import { useState } from 'react';
import { Link, Navigate, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';
import { api, problem } from './api';
import { useUser } from './state';

export function RequireUser() {
  const { user } = useUser();
  const location = useLocation();
  return user ? <Outlet /> : <Navigate to="/login" state={{ returnTo: location.pathname }} replace />;
}

export function Auth({ register = false }) {
  const { user, login } = useUser();
  const location = useLocation();
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const returnTo = location.state?.returnTo?.startsWith('/') ? location.state.returnTo : '/dashboard';
  if (user) return <Navigate to={returnTo} replace />;

  async function submit(event) {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(event.currentTarget));
    setBusy(true);
    setError('');
    try {
      if (register) await api.post('/auth/register', values);
      await login(values.email, values.password);
      navigate(returnTo, { replace: true });
    } catch (error) { setError(problem(error)); }
    finally { setBusy(false); }
  }

  return <main className="authPage"><div className="authImage" aria-hidden="true" /><section className="authPanel">
    <div className="eyebrow">EVENTO ACCOUNT</div><h1>{register ? 'Create an account' : 'Welcome back'}</h1>
    <p>{register ? 'Find your next performance and keep your tickets in one place.' : 'Sign in to access your reservations and tickets.'}</p>
    <form onSubmit={submit}>
      {register && <label>Full name<input name="name" required maxLength={120} autoComplete="name" /></label>}
      <label>Email<input name="email" type="email" required maxLength={254} autoComplete="email" /></label>
      <label>Password<input name="password" type="password" required minLength={register ? 8 : undefined} maxLength={72} autoComplete={register ? 'new-password' : 'current-password'} /></label>
      {error && <p className="formError" role="alert">{error}</p>}
      <button className="button burgundy" disabled={busy}>{busy ? 'Please wait…' : register ? 'Create account' : 'Sign in'} <ArrowRight size={17} /></button>
    </form>
    <p>{register ? 'Already have an account? ' : 'New to EVENTO? '}<Link className="textLink" to={register ? '/login' : '/register'} state={location.state}>{register ? 'Sign in' : 'Create an account'}</Link></p>
  </section></main>;
}
