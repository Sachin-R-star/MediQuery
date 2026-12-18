import React, { useState } from 'react';
import { KeyRound, ShieldCheck } from 'lucide-react';
import { api, setStoredAuth } from '../api/client';

export default function StaffAuthCard({ roleLabel, onSuccess }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const submitLogin = async (u, p) => {
    setError('');
    setLoading(true);
    try {
      const auth = await api.login(u, p);
      setStoredAuth(auth);
      onSuccess(auth);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    submitLogin(username, password);
  };

  return (
    <div className="card" style={{ maxWidth: 460, margin: '24px auto' }}>
      <div className="card-header">
        <h2 className="card-title">
          <ShieldCheck size={20} color="#0f766e" /> {roleLabel} Sign In
        </h2>
      </div>
      <p className="muted" style={{ marginTop: 0 }}>
        Sign in with your clinic staff credentials to access live queue management.
      </p>

      {error && <div className="alert alert-error">{error}</div>}

      <form onSubmit={handleSubmit} className="form-grid">
        <div className="form-group full">
          <label>Username</label>
          <input
            className="input"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            placeholder="e.g. reception or dr.aarav"
            required
          />
        </div>
        <div className="form-group full">
          <label>Password</label>
          <input
            className="input"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="Enter password"
            required
          />
        </div>
        <div className="form-group full">
          <button className="btn btn-primary" type="submit" disabled={loading}>
            <KeyRound size={17} /> {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </div>
      </form>

      <div style={{ marginTop: 18, paddingTop: 14, borderTop: '1px solid var(--border)' }}>
        <div className="muted" style={{ fontSize: '0.78rem', marginBottom: 8 }}>
          Quick Demo Logins (for testing):
        </div>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => submitLogin('reception', 'MediQueue@123')}
          >
            Receptionist
          </button>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => submitLogin('dr.aarav', 'Doctor@123')}
          >
            Dr. Aarav
          </button>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => submitLogin('dr.priya', 'Doctor@123')}
          >
            Dr. Priya
          </button>
        </div>
      </div>
    </div>
  );
}
