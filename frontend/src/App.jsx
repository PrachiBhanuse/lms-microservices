import React, { useState } from 'react';
import { clearStoredSession, getStoredUser, setStoredSession } from './api/client';
import LoginPortal from './components/LoginPortal';
import AdminPortal from './components/AdminPortal';
import LmsCourses from './components/LmsCourses';

export default function App() {
  const [user, setUser] = useState(() => getStoredUser());
  const [activeTab, setActiveTab] = useState('courses');

  const handleLoginSuccess = (token, loggedInUser) => {
    setStoredSession(token, loggedInUser);
    setUser(loggedInUser);
    setActiveTab(loggedInUser.role === 'ADMIN' ? 'admin' : 'courses');
  };

  const handleLogout = () => {
    clearStoredSession();
    setUser(null);
  };

  if (!user) {
    return <LoginPortal onLoginSuccess={handleLoginSuccess} />;
  }

  const canViewAdminPortal = user.role === 'ADMIN' || user.permissions?.includes('AUDIT_READ');

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="brand">
          <span>LMS Microservices</span>
          <span className="badge badge-role">{user.role}</span>
        </div>

        <nav className="nav-tabs">
          <button
            className={`tab-btn ${activeTab === 'courses' ? 'active' : ''}`}
            onClick={() => setActiveTab('courses')}
          >
            LMS Courses
          </button>
          {canViewAdminPortal && (
            <button
              className={`tab-btn ${activeTab === 'admin' ? 'active' : ''}`}
              onClick={() => setActiveTab('admin')}
            >
              {user.role === 'ADMIN' ? 'Admin Portal' : 'Audit Directory'}
            </button>
          )}
        </nav>

        <div className="row">
          <div style={{ textAlign: 'right' }}>
            <div style={{ fontSize: '0.85rem', fontWeight: 600 }}>{user.fullName}</div>
            <div className="muted" style={{ fontSize: '0.75rem' }}>{user.email}</div>
          </div>
          <button className="btn btn-secondary btn-sm" onClick={handleLogout}>Sign Out</button>
        </div>
      </header>

      <main className="main-content">
        {activeTab === 'admin' && canViewAdminPortal ? (
          <AdminPortal currentUser={user} />
        ) : (
          <LmsCourses currentUser={user} />
        )}
      </main>
    </div>
  );
}
