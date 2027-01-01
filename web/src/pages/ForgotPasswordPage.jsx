import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../services/api';
import { useToast } from '../context/ToastContext';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const { showToast } = useToast();

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!email.trim()) {
      showToast('Please enter your email');
      return;
    }
    setLoading(true);
    try {
      const res = await api.forgotPassword(email.trim());
      showToast(res.message || 'Password reset request processed');
    } catch (err) {
      showToast('Network error: ' + err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="cs-auth-wrapper">
      <div className="cs-auth-card">
        <h1 style={{ fontSize: 22, fontWeight: 700, marginBottom: 6 }}>Forgot Password</h1>
        <p style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginBottom: 18 }}>
          Enter your registered email address to reset your password.
        </p>

        <form onSubmit={handleSubmit}>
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

          <button type="submit" className="cs-btn cs-btn-primary" style={{ width: '100%' }} disabled={loading}>
            {loading ? 'Sending...' : 'Reset Password'}
          </button>
        </form>

        <p style={{ textAlign: 'center', fontSize: 13, marginTop: 18 }}>
          <Link to="/login" style={{ color: 'var(--cs-primary)', fontWeight: 600, textDecoration: 'none' }}>
            Back to Sign In
          </Link>
        </p>
      </div>
    </div>
  );
}
