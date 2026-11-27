import React, { useState } from 'react';
import { Briefcase, Lock, Mail, User, Sparkles } from 'lucide-react';
import { authApi } from '../api/client';

export default function AuthView({ onAuthenticated }) {
  const [mode, setMode] = useState('login');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState('JOB_SEEKER');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const result =
        mode === 'login'
          ? await authApi.login({ email, password })
          : await authApi.register({ name, email, password, role });
      onAuthenticated(result);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  async function quickDemoLogin(demoEmail) {
    setError('');
    setLoading(true);
    try {
      const result = await authApi.login({ email: demoEmail, password: 'Demo@123' });
      onAuthenticated(result);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="auth-wrapper">
      <div className="card auth-card">
        <div style={{ textAlign: 'center', marginBottom: 20 }}>
          <div className="brand-badge" style={{ margin: '0 auto 12px', width: 46, height: 46 }}>
            <Briefcase size={22} />
          </div>
          <h1 style={{ margin: 0, fontSize: '1.45rem' }}>CareerLink Talent Portal</h1>
          <p className="muted" style={{ margin: '6px 0 0', fontSize: '0.9rem' }}>
            Enterprise Microservices Recruiting &amp; Application Tracking
          </p>
        </div>

        <div className="tabs" style={{ justifyContent: 'center', marginBottom: 18 }}>
          <button
            type="button"
            className={`tab-btn ${mode === 'login' ? 'active' : ''}`}
            onClick={() => {
              setMode('login');
              setError('');
            }}
          >
            Sign In
          </button>
          <button
            type="button"
            className={`tab-btn ${mode === 'register' ? 'active' : ''}`}
            onClick={() => {
              setMode('register');
              setError('');
            }}
          >
            Create Account
          </button>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          {mode === 'register' && (
            <div className="form-group">
              <label className="form-label">Full Name</label>
              <div style={{ position: 'relative' }}>
                <input
                  className="input"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Enter your full name"
                  required
                />
              </div>
            </div>
          )}

          <div className="form-group">
            <label className="form-label">Email Address</label>
            <input
              className="input"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="name@company.com"
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label">Password</label>
            <input
              className="input"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Minimum 6 characters"
              minLength={6}
              required
            />
          </div>

          {mode === 'register' && (
            <div className="form-group">
              <label className="form-label">Account Role</label>
              <select className="select" value={role} onChange={(e) => setRole(e.target.value)}>
                <option value="JOB_SEEKER">Job Seeker (Candidate)</option>
                <option value="RECRUITER">Corporate Recruiter</option>
              </select>
            </div>
          )}

          <button className="btn btn-primary" type="submit" disabled={loading} style={{ width: '100%' }}>
            {mode === 'login' ? <Lock size={16} /> : <User size={16} />}
            {loading ? 'Authenticating...' : mode === 'login' ? 'Sign In' : 'Register & Continue'}
          </button>
        </form>

        <div style={{ borderTop: '1px solid var(--border)', marginTop: 20, paddingTop: 16 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.82rem', fontWeight: 600, color: 'var(--muted)', marginBottom: 10 }}>
            <Sparkles size={14} /> Instant Demo Access
          </div>
          <div className="grid-2" style={{ gap: 10 }}>
            <button
              type="button"
              className="btn btn-secondary"
              disabled={loading}
              onClick={() => quickDemoLogin('candidate@careerlink.io')}
            >
              <Mail size={14} /> Demo Job Seeker
            </button>
            <button
              type="button"
              className="btn btn-secondary"
              disabled={loading}
              onClick={() => quickDemoLogin('recruiter@careerlink.io')}
            >
              <Briefcase size={14} /> Demo Recruiter
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
