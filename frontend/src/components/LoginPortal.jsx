import React, { useState } from 'react';
import { api } from '../api/client';

const DEMO_ACCOUNTS = [
  { label: 'Admin', email: 'admin@lms.local', pass: 'Admin@123' },
  { label: 'Editor', email: 'editor@lms.local', pass: 'Editor@123' },
  { label: 'Viewer', email: 'viewer@lms.local', pass: 'Viewer@123' },
  { label: 'Instructor', email: 'instructor@lms.local', pass: 'Instructor@123' },
  { label: 'Moderator', email: 'moderator@lms.local', pass: 'Moderator@123' },
  { label: 'Learner', email: 'learner@lms.local', pass: 'Learner@123' },
  { label: 'Auditor', email: 'auditor@lms.local', pass: 'Auditor@123' }
];

export default function LoginPortal({ onLoginSuccess }) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const data = await api.login(email, password);
      onLoginSuccess(data.token, data.user);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', padding: '1.5rem' }}>
      <div className="card" style={{ maxWidth: 460, width: '100%' }}>
        <h2 style={{ marginTop: 0, marginBottom: '0.25rem' }}>LMS Login Portal</h2>
        <p className="muted" style={{ marginTop: 0, marginBottom: '1.25rem' }}>
          Access is restricted to administrator-provisioned users only. Self-registration is disabled.
        </p>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit} style={{ display: 'grid', gap: '0.9rem' }}>
          <div>
            <label>Provisioned Email</label>
            <input
              type="email"
              required
              placeholder="user@lms.local"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </div>
          <div>
            <label>Password</label>
            <input
              type="password"
              required
              placeholder="Enter your password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>
          <button className="btn" type="submit" disabled={loading}>
            {loading ? 'Signing in...' : 'Sign In to LMS'}
          </button>
        </form>

        <div style={{ marginTop: '1.5rem', borderTop: '1px solid var(--border)', paddingTop: '1rem' }}>
          <div className="muted" style={{ marginBottom: '0.5rem' }}>Quick-fill seeded provisioned accounts:</div>
          <div className="row">
            {DEMO_ACCOUNTS.map((acc) => (
              <button
                key={acc.label}
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => {
                  setEmail(acc.email);
                  setPassword(acc.pass);
                }}
              >
                {acc.label}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
