import React, { useEffect, useState } from 'react';
import { api } from '../api/client';

export default function AdminPortal({ currentUser }) {
  const [subTab, setSubTab] = useState('users'); // users | roles | tokens
  const [users, setUsers] = useState([]);
  const [roles, setRoles] = useState([]);
  const [tokens, setTokens] = useState([]);
  const [query, setQuery] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  // Modals
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [editingUser, setEditingUser] = useState(null);
  const [viewingUser, setViewingUser] = useState(null);
  const [newRawToken, setNewRawToken] = useState(null);

  const [userForm, setUserForm] = useState({
    fullName: '', email: '', password: '', role: 'VIEWER', department: ''
  });
  const [tokenForm, setTokenForm] = useState({
    name: '', description: '', expiresInDays: 90
  });

  const isAdmin = currentUser?.role === 'ADMIN';

  const loadUsers = async () => {
    try {
      const page = await api.searchUsers({ query, role: roleFilter, status: statusFilter });
      setUsers(page?.content || []);
    } catch (e) {
      setError(e.message);
    }
  };

  const loadRoles = async () => {
    try {
      const data = await api.getRoles();
      setRoles(data || []);
    } catch (e) {
      setError(e.message);
    }
  };

  const loadTokens = async () => {
    try {
      const data = await api.listTokens();
      setTokens(data || []);
    } catch (e) {
      setError(e.message);
    }
  };

  useEffect(() => {
    loadUsers();
    loadRoles();
    loadTokens();
  }, []);

  const flash = (msg) => {
    setError('');
    setMessage(msg);
    setTimeout(() => setMessage(''), 4000);
  };

  const handleCreateUser = async (e) => {
    e.preventDefault();
    try {
      await api.createUser(userForm);
      setShowCreateModal(false);
      setUserForm({ fullName: '', email: '', password: '', role: 'VIEWER', department: '' });
      flash('User provisioned successfully.');
      loadUsers();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleUpdateUser = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        fullName: editingUser.fullName,
        email: editingUser.email,
        role: editingUser.role,
        department: editingUser.department,
        ...(editingUser.password ? { password: editingUser.password } : {})
      };
      await api.updateUser(editingUser.id, payload);
      setEditingUser(null);
      flash('User updated successfully.');
      loadUsers();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleInspectSingle = async (id) => {
    try {
      const user = await api.getUser(id);
      setViewingUser(user);
    } catch (err) {
      setError(err.message);
    }
  };

  const handleSuspendToggle = async (u) => {
    try {
      if (u.status === 'ACTIVE') {
        const reason = window.prompt('Suspension reason (optional):', 'Policy review');
        if (reason === null) return;
        await api.suspendUser(u.id, reason);
        flash(`Suspended ${u.email}`);
      } else {
        await api.activateUser(u.id);
        flash(`Activated ${u.email}`);
      }
      loadUsers();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleDeleteUser = async (u) => {
    if (!window.confirm(`Delete provisioned user ${u.email}?`)) return;
    try {
      await api.deleteUser(u.id);
      flash(`Deleted ${u.email}`);
      loadUsers();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleAssignRole = async (id, role) => {
    try {
      await api.assignRole(id, role);
      flash(`Updated role to ${role}`);
      loadUsers();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleCreateToken = async (e) => {
    e.preventDefault();
    try {
      const created = await api.createToken({
        ...tokenForm,
        expiresInDays: Number(tokenForm.expiresInDays) || null
      });
      setNewRawToken(created);
      setTokenForm({ name: '', description: '', expiresInDays: 90 });
      flash('API token generated. Copy it now — it will not be shown again.');
      loadTokens();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleRevokeToken = async (id) => {
    try {
      await api.revokeToken(id);
      flash('API token revoked.');
      loadTokens();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleDeleteToken = async (id) => {
    try {
      await api.deleteToken(id);
      flash('API token deleted.');
      loadTokens();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div>
      <div className="row" style={{ justifyContent: 'space-between', marginBottom: '1rem' }}>
        <div>
          <h2 style={{ margin: 0 }}>Admin Portal</h2>
          <div className="muted">
            {isAdmin
              ? 'Provision users, assign roles, suspend accounts, and manage API tokens.'
              : 'Read-only Auditor view of provisioned users, roles, and API token metadata.'}
          </div>
        </div>
        <div className="nav-tabs">
          <button className={`tab-btn ${subTab === 'users' ? 'active' : ''}`} onClick={() => setSubTab('users')}>
            Users ({users.length})
          </button>
          <button className={`tab-btn ${subTab === 'roles' ? 'active' : ''}`} onClick={() => setSubTab('roles')}>
            Roles & Permissions ({roles.length})
          </button>
          <button className={`tab-btn ${subTab === 'tokens' ? 'active' : ''}`} onClick={() => setSubTab('tokens')}>
            API Tokens ({tokens.length})
          </button>
        </div>
      </div>

      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      {subTab === 'users' && (
        <div className="card">
          <div className="row" style={{ justifyContent: 'space-between', marginBottom: '1rem' }}>
            <div className="row" style={{ flex: 1 }}>
              <input
                style={{ maxWidth: 260 }}
                placeholder="Search name, email, or department..."
                value={query}
                onChange={(e) => setQuery(e.target.value)}
              />
              <select style={{ maxWidth: 160 }} value={roleFilter} onChange={(e) => setRoleFilter(e.target.value)}>
                <option value="">All Roles</option>
                {roles.map((r) => <option key={r.name} value={r.name}>{r.name}</option>)}
              </select>
              <select style={{ maxWidth: 150 }} value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
                <option value="">All Status</option>
                <option value="ACTIVE">ACTIVE</option>
                <option value="SUSPENDED">SUSPENDED</option>
              </select>
              <button className="btn btn-secondary" onClick={loadUsers}>Search</button>
            </div>
            {isAdmin && (
              <button className="btn" onClick={() => setShowCreateModal(true)}>+ Provision User</button>
            )}
          </div>

          <div style={{ overflowX: 'auto' }}>
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>User</th>
                  <th>Department</th>
                  <th>Role</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {users.map((u) => (
                  <tr key={u.id}>
                    <td>#{u.id}</td>
                    <td>
                      <div style={{ fontWeight: 600 }}>{u.fullName}</div>
                      <div className="muted">{u.email}</div>
                    </td>
                    <td>{u.department || '—'}</td>
                    <td>
                      {isAdmin ? (
                        <select
                          style={{ width: 'auto', padding: '0.25rem 0.5rem' }}
                          value={u.role}
                          onChange={(e) => handleAssignRole(u.id, e.target.value)}
                        >
                          {roles.map((r) => <option key={r.name} value={r.name}>{r.name}</option>)}
                        </select>
                      ) : (
                        <span className="badge badge-role">{u.role}</span>
                      )}
                    </td>
                    <td>
                      <span className={`badge ${u.status === 'ACTIVE' ? 'badge-active' : 'badge-suspended'}`}>
                        {u.status}
                      </span>
                    </td>
                    <td>
                      <div className="row">
                        <button className="btn btn-secondary btn-sm" onClick={() => handleInspectSingle(u.id)}>View</button>
                        {isAdmin && (
                          <>
                            <button className="btn btn-secondary btn-sm" onClick={() => setEditingUser({ ...u, password: '' })}>Edit</button>
                            <button
                              className={`btn btn-sm ${u.status === 'ACTIVE' ? 'btn-warning' : 'btn-success'}`}
                              onClick={() => handleSuspendToggle(u)}
                            >
                              {u.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
                            </button>
                            <button className="btn btn-danger btn-sm" onClick={() => handleDeleteUser(u)}>Delete</button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
                {users.length === 0 && (
                  <tr><td colSpan="6" className="muted">No users found.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {subTab === 'roles' && (
        <div className="grid-2">
          {roles.map((r) => (
            <div className="card" key={r.name}>
              <div className="row" style={{ justifyContent: 'space-between', marginBottom: '0.5rem' }}>
                <h3 style={{ margin: 0 }}>{r.name}</h3>
                <span className="badge badge-role">{r.permissions.length} permissions</span>
              </div>
              <p className="muted" style={{ marginTop: 0 }}>{r.description}</p>
              <div className="row">
                {r.permissions.map((p) => (
                  <span key={p} className="badge" style={{ background: 'var(--bg)', border: '1px solid var(--border)', color: 'var(--text)' }}>
                    {p}
                  </span>
                ))}
              </div>
            </div>
          ))}
        </div>
      )}

      {subTab === 'tokens' && (
        <div className="grid-2">
          {isAdmin && (
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Generate API Token</h3>
              <p className="muted">
                API tokens allow external CI/CD or HR provisioning scripts to call user/role APIs via <code>X-API-TOKEN</code>.
              </p>
              <form onSubmit={handleCreateToken} style={{ display: 'grid', gap: '0.75rem' }}>
                <div>
                  <label>Token Name</label>
                  <input
                    required
                    placeholder="e.g. HR Provisioning Sync"
                    value={tokenForm.name}
                    onChange={(e) => setTokenForm({ ...tokenForm, name: e.target.value })}
                  />
                </div>
                <div>
                  <label>Description</label>
                  <input
                    placeholder="Used to provision new hires"
                    value={tokenForm.description}
                    onChange={(e) => setTokenForm({ ...tokenForm, description: e.target.value })}
                  />
                </div>
                <div>
                  <label>Expires In (Days)</label>
                  <input
                    type="number"
                    min="1"
                    value={tokenForm.expiresInDays}
                    onChange={(e) => setTokenForm({ ...tokenForm, expiresInDays: e.target.value })}
                  />
                </div>
                <button className="btn" type="submit">Generate API Token</button>
              </form>

              {newRawToken && (
                <div style={{ marginTop: '1rem' }}>
                  <div className="alert alert-success">
                    <strong>Copy your API token now:</strong><br />
                    <code style={{ wordBreak: 'break-all' }}>{newRawToken.rawToken}</code>
                  </div>
                  <div className="muted">Example cURL to provision a user via API Token:</div>
                  <pre className="code-box">{`curl -X POST http://localhost:8080/api/users \\
  -H "Content-Type: application/json" \\
  -H "X-API-TOKEN: ${newRawToken.rawToken}" \\
  -d '{"fullName":"Jane Doe","email":"jane@lms.local","password":"Password@123","role":"EDITOR","department":"Content"}'`}</pre>
                </div>
              )}
            </div>
          )}

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Issued API Tokens</h3>
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Prefix</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {tokens.map((t) => (
                  <tr key={t.id}>
                    <td>
                      <div style={{ fontWeight: 600 }}>{t.name}</div>
                      <div className="muted">{t.description || '—'}</div>
                    </td>
                    <td><code>{t.tokenPrefix}</code></td>
                    <td>
                      <span className={`badge ${t.revoked ? 'badge-suspended' : 'badge-active'}`}>
                        {t.revoked ? 'REVOKED' : 'ACTIVE'}
                      </span>
                    </td>
                    <td>
                      {isAdmin && (
                        <div className="row">
                          {!t.revoked && (
                            <button className="btn btn-warning btn-sm" onClick={() => handleRevokeToken(t.id)}>Revoke</button>
                          )}
                          <button className="btn btn-danger btn-sm" onClick={() => handleDeleteToken(t.id)}>Delete</button>
                        </div>
                      )}
                    </td>
                  </tr>
                ))}
                {tokens.length === 0 && (
                  <tr><td colSpan="4" className="muted">No API tokens generated yet.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {showCreateModal && (
        <div className="modal-backdrop" onClick={() => setShowCreateModal(false)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginTop: 0 }}>Provision New User</h3>
            <form onSubmit={handleCreateUser} style={{ display: 'grid', gap: '0.75rem' }}>
              <div>
                <label>Full Name</label>
                <input required value={userForm.fullName} onChange={(e) => setUserForm({ ...userForm, fullName: e.target.value })} />
              </div>
              <div>
                <label>Email</label>
                <input type="email" required value={userForm.email} onChange={(e) => setUserForm({ ...userForm, email: e.target.value })} />
              </div>
              <div>
                <label>Initial Password</label>
                <input type="password" required minLength={6} value={userForm.password} onChange={(e) => setUserForm({ ...userForm, password: e.target.value })} />
              </div>
              <div>
                <label>Role</label>
                <select value={userForm.role} onChange={(e) => setUserForm({ ...userForm, role: e.target.value })}>
                  {roles.map((r) => <option key={r.name} value={r.name}>{r.name}</option>)}
                </select>
              </div>
              <div>
                <label>Department</label>
                <input value={userForm.department} onChange={(e) => setUserForm({ ...userForm, department: e.target.value })} />
              </div>
              <div className="row" style={{ justifyContent: 'flex-end', marginTop: '0.5rem' }}>
                <button type="button" className="btn btn-secondary" onClick={() => setShowCreateModal(false)}>Cancel</button>
                <button type="submit" className="btn">Create User</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {editingUser && (
        <div className="modal-backdrop" onClick={() => setEditingUser(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginTop: 0 }}>Modify User #{editingUser.id}</h3>
            <form onSubmit={handleUpdateUser} style={{ display: 'grid', gap: '0.75rem' }}>
              <div>
                <label>Full Name</label>
                <input required value={editingUser.fullName} onChange={(e) => setEditingUser({ ...editingUser, fullName: e.target.value })} />
              </div>
              <div>
                <label>Email</label>
                <input type="email" required value={editingUser.email} onChange={(e) => setEditingUser({ ...editingUser, email: e.target.value })} />
              </div>
              <div>
                <label>New Password (leave blank to keep current)</label>
                <input type="password" minLength={6} value={editingUser.password} onChange={(e) => setEditingUser({ ...editingUser, password: e.target.value })} />
              </div>
              <div>
                <label>Role</label>
                <select value={editingUser.role} onChange={(e) => setEditingUser({ ...editingUser, role: e.target.value })}>
                  {roles.map((r) => <option key={r.name} value={r.name}>{r.name}</option>)}
                </select>
              </div>
              <div>
                <label>Department</label>
                <input value={editingUser.department || ''} onChange={(e) => setEditingUser({ ...editingUser, department: e.target.value })} />
              </div>
              <div className="row" style={{ justifyContent: 'flex-end', marginTop: '0.5rem' }}>
                <button type="button" className="btn btn-secondary" onClick={() => setEditingUser(null)}>Cancel</button>
                <button type="submit" className="btn">Save Changes</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {viewingUser && (
        <div className="modal-backdrop" onClick={() => setViewingUser(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginTop: 0 }}>User Details #{viewingUser.id}</h3>
            <p><strong>Name:</strong> {viewingUser.fullName}</p>
            <p><strong>Email:</strong> {viewingUser.email}</p>
            <p><strong>Role:</strong> {viewingUser.role}</p>
            <p><strong>Status:</strong> {viewingUser.status}</p>
            <p><strong>Department:</strong> {viewingUser.department || '—'}</p>
            <p><strong>Provisioned By:</strong> {viewingUser.provisionedBy}</p>
            {viewingUser.suspensionReason && <p><strong>Suspension Reason:</strong> {viewingUser.suspensionReason}</p>}
            <div>
              <strong>Provisioned Permissions:</strong>
              <div className="row" style={{ marginTop: '0.5rem' }}>
                {viewingUser.permissions?.map((p) => (
                  <span key={p} className="badge badge-role">{p}</span>
                ))}
              </div>
            </div>
            <div className="row" style={{ justifyContent: 'flex-end', marginTop: '1rem' }}>
              <button className="btn btn-secondary" onClick={() => setViewingUser(null)}>Close</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
