import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../services/api';
import { useToast } from '../context/ToastContext';

export default function SignUpPage() {
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const { showToast } = useToast();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!fullName.trim() || !email.trim() || !password) {
      showToast('All fields are required');
      return;
    }
    setLoading(true);
    try {
      const res = await api.signup(fullName.trim(), email.trim(), password);
      showToast(res.message || 'Signup complete');
      if (res.success) {
        localStorage.setItem('cs_signup_name', fullName.trim());
        localStorage.setItem('cs_signup_email', email.trim());
        navigate('/login', { replace: true });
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
          <h1 style={{ fontSize: 22, fontWeight: 700, marginTop: 10 }}>Create Account</h1>
          <p style={{ fontSize: 13, color: 'var(--cs-text-muted)' }}>Join Cyber Shield Investigation Platform</p>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="cs-field">
            <label className="cs-label">Full Name</label>
            <input
              type="text"
              className="cs-input"
              placeholder="Enter full name"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
            />
          </div>

          <div className="cs-field">
            <label className="cs-label">Email Address</label>
            <input
              type="email"
              className="cs-input"
              placeholder="Enter email address"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </div>

          <div className="cs-field">
            <label className="cs-label">Password</label>
            <input
              type="password"
              className="cs-input"
              placeholder="Create password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>

          <button type="submit" className="cs-btn cs-btn-primary" style={{ width: '100%' }} disabled={loading}>
            {loading ? 'Creating Account...' : 'Sign Up'}
          </button>
        </form>

        <p style={{ textAlign: 'center', fontSize: 13, marginTop: 18, color: 'var(--cs-text-muted)' }}>
          Already have an account?{' '}
          <Link to="/login" style={{ color: 'var(--cs-primary)', fontWeight: 600, textDecoration: 'none' }}>
            Sign In
          </Link>
        </p>
      </div>
    </div>
  );
}
