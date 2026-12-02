import { FormEvent, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api, ApiResponse } from '../api/client';

export function AuthPage() {
  const navigate = useNavigate();
  const [isRegister, setIsRegister] = useState(false);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [message, setMessage] = useState('');

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    try {
      const endpoint = isRegister ? '/auth/register' : '/auth/login';
      const body = isRegister ? { email, password, displayName } : { email, password };
      const res = await api.post<ApiResponse<{ accessToken: string }>>(endpoint, body);
      localStorage.setItem('super_emit_token', res.data.data.accessToken);
      navigate('/');
    } catch {
      setMessage('Authentication failed.');
    }
  };

  return (
    <form onSubmit={handleSubmit} style={{ maxWidth: 400, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 12 }}>
      <h2>{isRegister ? 'Register' : 'Sign In'}</h2>
      {isRegister && (
        <input
          placeholder="Display Name"
          value={displayName}
          onChange={(e) => setDisplayName(e.target.value)}
          required
          style={{ padding: 10, background: '#1a1a1a', color: '#fff', border: '1px solid #333', borderRadius: 6 }}
        />
      )}
      <input
        type="email"
        placeholder="Email"
        value={email}
        onChange={(e) => setEmail(e.target.value)}
        required
        style={{ padding: 10, background: '#1a1a1a', color: '#fff', border: '1px solid #333', borderRadius: 6 }}
      />
      <input
        type="password"
        placeholder="Password"
        value={password}
        onChange={(e) => setPassword(e.target.value)}
        required
        style={{ padding: 10, background: '#1a1a1a', color: '#fff', border: '1px solid #333', borderRadius: 6 }}
      />
      {message && <div style={{ color: '#f87171' }}>{message}</div>}
      <button type="submit" style={{ padding: '10px 16px', background: '#ef4444', color: '#fff', border: 'none', borderRadius: 6, cursor: 'pointer' }}>
        {isRegister ? 'Create Account' : 'Login'}
      </button>
      <button type="button" onClick={() => setIsRegister(!isRegister)} style={{ background: 'none', color: '#93c5fd', border: 'none', cursor: 'pointer' }}>
        {isRegister ? 'Already have an account? Sign in' : 'Need an account? Register'}
      </button>
    </form>
  );
}
