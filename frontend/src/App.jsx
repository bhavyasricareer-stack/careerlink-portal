import React, { useState } from 'react';
import { Briefcase, LogOut } from 'lucide-react';
import { clearStoredAuth, getStoredAuth, setStoredAuth } from './api/client';
import AuthView from './components/AuthView';
import JobSeekerDashboard from './components/JobSeekerDashboard';
import RecruiterDashboard from './components/RecruiterDashboard';

export default function App() {
  const [auth, setAuth] = useState(() => getStoredAuth());

  function handleAuthenticated(nextAuth) {
    setStoredAuth(nextAuth);
    setAuth(nextAuth);
  }

  function handleLogout() {
    clearStoredAuth();
    setAuth(null);
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="brand">
          <div className="brand-badge">
            <Briefcase size={18} />
          </div>
          <span>CareerLink Portal</span>
        </div>

        {auth && (
          <div className="topbar-right">
            <div className="user-pill">
              <span>{auth.name || auth.email}</span>
              <span className="role-chip">{auth.role}</span>
            </div>
            <button className="btn btn-ghost" onClick={handleLogout}>
              <LogOut size={15} /> Sign Out
            </button>
          </div>
        )}
      </header>

      {!auth ? (
        <AuthView onAuthenticated={handleAuthenticated} />
      ) : (
        <main className="container">
          {auth.role === 'RECRUITER' ? (
            <RecruiterDashboard user={auth} />
          ) : (
            <JobSeekerDashboard user={auth} />
          )}
        </main>
      )}
    </div>
  );
}
