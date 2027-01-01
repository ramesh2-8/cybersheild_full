import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const { loginUser } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!email.trim() || !password) {
      showToast('Email and password are required');
      return;
    }
    setLoading(true);
    try {
      const res = await api.login(email.trim(), password);
      showToast(res.message || 'Login response received');
      if (res.success && res.user) {
        loginUser({
          id: res.user.id,
          full_name: res.user.full_name || res.user.name || '',
          email: res.user.email || email.trim(),
        });
        navigate('/dashboard', { replace: true });
      }
    } catch (err) {
      showToast('Network error: ' + err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="cs-auth-wrapper">
      <div className="cs-auth-card">
        <div style={{ textAlign: 'center', marginBottom: 22 }}>
          <img src="/cyber-shield-logo.svg" alt="Cyber Shield" style={{ width: 58, height: 58 }} />
          <h1 style={{ fontSize: 22, fontWeight: 700, marginTop: 10 }}>Cyber Shield</h1>
          <p style={{ fontSize: 13, color: 'var(--cs-text-muted)' }}>Investigation Platform Sign In</p>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="cs-field">
            <label className="cs-label">Email Address</label>
            <input
              type="email"
              className="cs-input"
              placeholder="officer@cybershield.gov"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </div>

          <div className="cs-field">
            <label className="cs-label">Password</label>
            <input
              type="password"
              className="cs-input"
              placeholder="Enter your password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>

          <div style={{ textAlign: 'right', marginBottom: 16 }}>
            <Link to="/forgot-password" style={{ fontSize: 13, color: 'var(--cs-primary)', textDecoration: 'none' }}>
              Forgot Password?
            </Link>
          </div>

          <button type="submit" className="cs-btn cs-btn-primary" style={{ width: '100%' }} disabled={loading}>
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <p style={{ textAlign: 'center', fontSize: 13, marginTop: 18, color: 'var(--cs-text-muted)' }}>
          Don&apos;t have an account?{' '}
          <Link to="/signup" style={{ color: 'var(--cs-primary)', fontWeight: 600, textDecoration: 'none' }}>
            Create Account
          </Link>
        </p>
      </div>
    </div>
  );
}
