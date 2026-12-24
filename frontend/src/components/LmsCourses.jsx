import React, { useEffect, useState } from 'react';
import { api } from '../api/client';

export default function LmsCourses({ currentUser }) {
  const [courses, setCourses] = useState([]);
  const [enrollments, setEnrollments] = useState([]);
  const [query, setQuery] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [selectedCourse, setSelectedCourse] = useState(null);
  const [editingCourse, setEditingCourse] = useState(null);
  const [showCreate, setShowCreate] = useState(false);
  const [form, setForm] = useState({ title: '', description: '', content: '', category: 'Engineering' });

  const perms = new Set(currentUser?.permissions || []);
  const canCreate = perms.has('COURSE_CREATE');
  const canEdit = perms.has('COURSE_EDIT');
  const canPublish = perms.has('COURSE_PUBLISH');
  const canModerate = perms.has('COURSE_MODERATE');
  const canDelete = perms.has('COURSE_DELETE');
  const canEnroll = perms.has('COURSE_ENROLL');
  const canGrade = perms.has('LEARNER_GRADE');

  const loadData = async () => {
    try {
      const [cData, eData] = await Promise.all([
        api.listCourses(query),
        api.getEnrollments()
      ]);
      setCourses(cData || []);
      setEnrollments(eData || []);
    } catch (err) {
      setError(err.message);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const flash = (msg) => {
    setError('');
    setMessage(msg);
    setTimeout(() => setMessage(''), 3500);
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.createCourse(form);
      setShowCreate(false);
      setForm({ title: '', description: '', content: '', category: 'Engineering' });
      flash('Course created in DRAFT state.');
      loadData();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleUpdate = async (e) => {
    e.preventDefault();
    try {
      await api.updateCourse(editingCourse.id, editingCourse);
      setEditingCourse(null);
      flash('Course content updated.');
      loadData();
    } catch (err) {
      setError(err.message);
    }
  };

  const handlePublish = async (id) => {
    try {
      await api.publishCourse(id);
      flash('Course published!');
      loadData();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleArchive = async (id) => {
    try {
      await api.archiveCourse(id);
      flash('Course archived.');
      loadData();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Delete this course?')) return;
    try {
      await api.deleteCourse(id);
      flash('Course deleted.');
      loadData();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleEnroll = async (id) => {
    try {
      await api.enrollCourse(id);
      flash('Enrolled successfully!');
      loadData();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleGrade = async (enrollmentId) => {
    const grade = window.prompt('Enter grade (e.g., A, B+, Pass):', 'A');
    if (grade === null) return;
    try {
      await api.gradeEnrollment(enrollmentId, { progressPercent: 100, grade });
      flash('Learner graded.');
      loadData();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div>
      <div className="row" style={{ justifyContent: 'space-between', marginBottom: '1rem' }}>
        <div>
          <h2 style={{ margin: 0 }}>LMS Courses & Content</h2>
          <div className="muted">
            Signed in as <strong>{currentUser?.role}</strong> — UI actions reflect your provisioned permissions.
          </div>
        </div>
        <div className="row">
          <input
            style={{ width: 230 }}
            placeholder="Search courses..."
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
          <button className="btn btn-secondary" onClick={loadData}>Search</button>
          {canCreate && (
            <button className="btn" onClick={() => setShowCreate(true)}>+ Create Course</button>
          )}
        </div>
      </div>

      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      <div className="grid-3">
        {courses.map((c) => (
          <div className="card" key={c.id} style={{ display: 'flex', flexDirection: 'column', justifyContent: 'space-between' }}>
            <div>
              <div className="row" style={{ justifyContent: 'space-between', marginBottom: '0.5rem' }}>
                <span className="badge badge-role">{c.category}</span>
                <span className={`badge badge-${(c.status || 'draft').toLowerCase()}`}>{c.status}</span>
              </div>
              <h3 style={{ margin: '0.25rem 0' }}>{c.title}</h3>
              <p className="muted" style={{ marginTop: 0 }}>{c.description}</p>
              <div className="muted">Instructor: {c.instructorName}</div>
            </div>

            <div className="row" style={{ marginTop: '1rem' }}>
              <button className="btn btn-secondary btn-sm" onClick={() => setSelectedCourse(c)}>Read</button>
              {canEdit && (
                <button className="btn btn-secondary btn-sm" onClick={() => setEditingCourse({ ...c })}>Edit</button>
              )}
              {canPublish && c.status !== 'PUBLISHED' && (
                <button className="btn btn-success btn-sm" onClick={() => handlePublish(c.id)}>Publish</button>
              )}
              {canModerate && c.status !== 'ARCHIVED' && (
                <button className="btn btn-warning btn-sm" onClick={() => handleArchive(c.id)}>Archive</button>
              )}
              {canEnroll && c.status === 'PUBLISHED' && (
                <button className="btn btn-sm" onClick={() => handleEnroll(c.id)}>Enroll</button>
              )}
              {canDelete && (
                <button className="btn btn-danger btn-sm" onClick={() => handleDelete(c.id)}>Delete</button>
              )}
            </div>
          </div>
        ))}
      </div>

      {enrollments.length > 0 && (
        <div className="card" style={{ marginTop: '1.5rem' }}>
          <h3 style={{ marginTop: 0 }}>Enrollments & Progress</h3>
          <table>
            <thead>
              <tr>
                <th>Course ID</th>
                <th>Learner</th>
                <th>Progress</th>
                <th>Grade</th>
                {canGrade && <th>Action</th>}
              </tr>
            </thead>
            <tbody>
              {enrollments.map((e) => (
                <tr key={e.id}>
                  <td>#{e.courseId}</td>
                  <td>{e.userEmail}</td>
                  <td>{e.progressPercent}%</td>
                  <td>{e.grade || 'In Progress'}</td>
                  {canGrade && (
                    <td>
                      <button className="btn btn-sm" onClick={() => handleGrade(e.id)}>Grade</button>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {selectedCourse && (
        <div className="modal-backdrop" onClick={() => setSelectedCourse(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginTop: 0 }}>{selectedCourse.title}</h3>
            <p className="muted">{selectedCourse.category} • {selectedCourse.status}</p>
            <p>{selectedCourse.description}</p>
            <pre className="code-box" style={{ whiteSpace: 'pre-wrap' }}>{selectedCourse.content}</pre>
            <div className="row" style={{ justifyContent: 'flex-end', marginTop: '1rem' }}>
              <button className="btn btn-secondary" onClick={() => setSelectedCourse(null)}>Close</button>
            </div>
          </div>
        </div>
      )}

      {showCreate && (
        <div className="modal-backdrop" onClick={() => setShowCreate(false)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginTop: 0 }}>Create Course</h3>
            <form onSubmit={handleCreate} style={{ display: 'grid', gap: '0.75rem' }}>
              <div><label>Title</label><input required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} /></div>
              <div><label>Category</label><input value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} /></div>
              <div><label>Description</label><textarea rows={2} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></div>
              <div><label>Content / Modules</label><textarea rows={4} value={form.content} onChange={(e) => setForm({ ...form, content: e.target.value })} /></div>
              <div className="row" style={{ justifyContent: 'flex-end' }}>
                <button type="button" className="btn btn-secondary" onClick={() => setShowCreate(false)}>Cancel</button>
                <button type="submit" className="btn">Create</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {editingCourse && (
        <div className="modal-backdrop" onClick={() => setEditingCourse(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginTop: 0 }}>Edit Course</h3>
            <form onSubmit={handleUpdate} style={{ display: 'grid', gap: '0.75rem' }}>
              <div><label>Title</label><input required value={editingCourse.title} onChange={(e) => setEditingCourse({ ...editingCourse, title: e.target.value })} /></div>
              <div><label>Category</label><input value={editingCourse.category || ''} onChange={(e) => setEditingCourse({ ...editingCourse, category: e.target.value })} /></div>
              <div><label>Description</label><textarea rows={2} value={editingCourse.description || ''} onChange={(e) => setEditingCourse({ ...editingCourse, description: e.target.value })} /></div>
              <div><label>Content / Modules</label><textarea rows={4} value={editingCourse.content || ''} onChange={(e) => setEditingCourse({ ...editingCourse, content: e.target.value })} /></div>
              <div className="row" style={{ justifyContent: 'flex-end' }}>
                <button type="button" className="btn btn-secondary" onClick={() => setEditingCourse(null)}>Cancel</button>
                <button type="submit" className="btn">Save Changes</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
