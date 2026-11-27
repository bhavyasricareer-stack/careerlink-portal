import React, { useEffect, useState } from 'react';
import { Briefcase, PlusCircle, Trash2, Users, ExternalLink } from 'lucide-react';
import { applicationsApi, jobsApi } from '../api/client';

const EMPTY_JOB = {
  title: '',
  company: '',
  location: '',
  employmentType: 'FULL_TIME',
  salaryRange: '',
  experienceLevel: 'MID',
  skills: '',
  description: '',
};

const APP_STATUSES = ['SUBMITTED', 'UNDER_REVIEW', 'SHORTLISTED', 'REJECTED', 'HIRED'];

export default function RecruiterDashboard() {
  const [tab, setTab] = useState('jobs');
  const [jobs, setJobs] = useState([]);
  const [applications, setApplications] = useState([]);
  const [form, setForm] = useState(EMPTY_JOB);
  const [notesDraft, setNotesDraft] = useState({});
  const [banner, setBanner] = useState({ type: '', text: '' });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadRecruiterData();
  }, []);

  async function loadRecruiterData() {
    setLoading(true);
    try {
      const [myJobs, myApps] = await Promise.all([jobsApi.mine(), applicationsApi.recruiter()]);
      setJobs(myJobs || []);
      setApplications(myApps || []);
    } catch (err) {
      setBanner({ type: 'error', text: err.message });
    } finally {
      setLoading(false);
    }
  }

  async function handlePublishJob(e) {
    e.preventDefault();
    setBanner({ type: '', text: '' });
    try {
      const created = await jobsApi.create(form);
      setJobs((prev) => [created, ...prev]);
      setForm(EMPTY_JOB);
      setBanner({ type: 'success', text: `Published job "${created.title}".` });
    } catch (err) {
      setBanner({ type: 'error', text: err.message });
    }
  }

  async function handleToggleJobStatus(job) {
    const nextStatus = job.status === 'OPEN' ? 'CLOSED' : 'OPEN';
    try {
      const updated = await jobsApi.updateStatus(job.id, nextStatus);
      setJobs((prev) => prev.map((j) => (j.id === job.id ? updated : j)));
    } catch (err) {
      setBanner({ type: 'error', text: err.message });
    }
  }

  async function handleDeleteJob(jobId) {
    try {
      await jobsApi.remove(jobId);
      setJobs((prev) => prev.filter((j) => j.id !== jobId));
      setBanner({ type: 'success', text: 'Job posting removed.' });
    } catch (err) {
      setBanner({ type: 'error', text: err.message });
    }
  }

  async function handleStatusChange(appId, status) {
    setBanner({ type: '', text: '' });
    try {
      const updated = await applicationsApi.updateStatus(appId, {
        status,
        recruiterNotes: notesDraft[appId] ?? '',
      });
      setApplications((prev) => prev.map((a) => (a.id === appId ? updated : a)));
      setBanner({ type: 'success', text: `Application #${appId} moved to ${status}.` });
    } catch (err) {
      setBanner({ type: 'error', text: err.message });
    }
  }

  const openJobsCount = jobs.filter((j) => j.status === 'OPEN').length;
  const shortlistedCount = applications.filter((a) => a.status === 'SHORTLISTED' || a.status === 'HIRED').length;

  return (
    <div>
      <div className="grid-3" style={{ marginBottom: 20 }}>
        <div className="stat-card">
          <div className="stat-label">Active Job Postings</div>
          <div className="stat-value">{openJobsCount}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Total Applicants</div>
          <div className="stat-value">{applications.length}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Shortlisted / Hired</div>
          <div className="stat-value">{shortlistedCount}</div>
        </div>
      </div>

      <div className="tabs">
        <button className={`tab-btn ${tab === 'jobs' ? 'active' : ''}`} onClick={() => setTab('jobs')}>
          <Briefcase size={16} /> Post &amp; Manage Jobs ({jobs.length})
        </button>
        <button className={`tab-btn ${tab === 'applicants' ? 'active' : ''}`} onClick={() => setTab('applicants')}>
          <Users size={16} /> Review Applicants ({applications.length})
        </button>
      </div>

      {banner.text && (
        <div className={`alert ${banner.type === 'error' ? 'alert-error' : 'alert-success'}`}>
          {banner.text}
        </div>
      )}

      {tab === 'jobs' && (
        <div className="grid-2" style={{ alignItems: 'start' }}>
          <form className="card" onSubmit={handlePublishJob}>
            <h2 style={{ marginTop: 0, fontSize: '1.12rem', display: 'flex', alignItems: 'center', gap: 8 }}>
              <PlusCircle size={18} /> Publish New Job
            </h2>

            <div className="form-group">
              <label className="form-label">Job Title</label>
              <input
                className="input"
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                placeholder="e.g. Backend Microservices Engineer"
                required
              />
            </div>

            <div className="grid-2">
              <div className="form-group">
                <label className="form-label">Company</label>
                <input
                  className="input"
                  value={form.company}
                  onChange={(e) => setForm({ ...form, company: e.target.value })}
                  required
                />
              </div>
              <div className="form-group">
                <label className="form-label">Location</label>
                <input
                  className="input"
                  value={form.location}
                  onChange={(e) => setForm({ ...form, location: e.target.value })}
                  required
                />
              </div>
            </div>

            <div className="grid-3">
              <div className="form-group">
                <label className="form-label">Type</label>
                <select
                  className="select"
                  value={form.employmentType}
                  onChange={(e) => setForm({ ...form, employmentType: e.target.value })}
                >
                  <option value="FULL_TIME">Full Time</option>
                  <option value="REMOTE">Remote</option>
                  <option value="PART_TIME">Part Time</option>
                  <option value="CONTRACT">Contract</option>
                  <option value="INTERNSHIP">Internship</option>
                </select>
              </div>
              <div className="form-group">
                <label className="form-label">Level</label>
                <select
                  className="select"
                  value={form.experienceLevel}
                  onChange={(e) => setForm({ ...form, experienceLevel: e.target.value })}
                >
                  <option value="ENTRY">Entry</option>
                  <option value="MID">Mid</option>
                  <option value="SENIOR">Senior</option>
                  <option value="LEAD">Lead</option>
                </select>
              </div>
              <div className="form-group">
                <label className="form-label">Salary Range</label>
                <input
                  className="input"
                  value={form.salaryRange}
                  onChange={(e) => setForm({ ...form, salaryRange: e.target.value })}
                  placeholder="$80k - $110k"
                />
              </div>
            </div>

            <div className="form-group">
              <label className="form-label">Required Skills (comma-separated)</label>
              <input
                className="input"
                value={form.skills}
                onChange={(e) => setForm({ ...form, skills: e.target.value })}
                placeholder="Java 17, Spring Boot, Eureka, Docker"
              />
            </div>

            <div className="form-group">
              <label className="form-label">Description</label>
              <textarea
                className="textarea"
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                required
              />
            </div>

            <button className="btn btn-primary" type="submit" style={{ width: '100%' }}>
              Publish Job Posting
            </button>
          </form>

          <div style={{ display: 'grid', gap: 14 }}>
            {loading ? (
              <div className="card">Loading your postings...</div>
            ) : jobs.length === 0 ? (
              <div className="card muted">You have not posted any jobs yet.</div>
            ) : (
              jobs.map((job) => (
                <div className="card" key={job.id}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10 }}>
                    <div>
                      <h3 style={{ margin: 0, fontSize: '1.05rem' }}>{job.title}</h3>
                      <div className="muted" style={{ fontSize: '0.88rem' }}>
                        {job.company} &bull; {job.location}
                      </div>
                    </div>
                    <span className={`badge ${job.status === 'OPEN' ? 'badge-green' : 'badge-slate'}`}>
                      {job.status}
                    </span>
                  </div>
                  <p style={{ fontSize: '0.88rem', margin: '10px 0' }}>{job.description}</p>
                  <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
                    <button
                      type="button"
                      className="btn btn-secondary"
                      onClick={() => handleToggleJobStatus(job)}
                    >
                      {job.status === 'OPEN' ? 'Close Posting' : 'Reopen Posting'}
                    </button>
                    <button
                      type="button"
                      className="btn btn-danger"
                      onClick={() => handleDeleteJob(job.id)}
                    >
                      <Trash2 size={14} /> Delete
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      )}

      {tab === 'applicants' && (
        <div className="card">
          <h2 style={{ marginTop: 0, fontSize: '1.15rem' }}>Candidate Applications</h2>
          {applications.length === 0 ? (
            <p className="muted">No candidates have applied to your job postings yet.</p>
          ) : (
            <div style={{ display: 'grid', gap: 14 }}>
              {applications.map((app) => (
                <div
                  key={app.id}
                  style={{
                    border: '1px solid var(--border)',
                    borderRadius: 12,
                    padding: 16,
                    display: 'grid',
                    gap: 10,
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
                    <div>
                      <div style={{ fontWeight: 700, fontSize: '1rem' }}>
                        {app.candidateName || app.candidateEmail}
                      </div>
                      <div className="muted" style={{ fontSize: '0.85rem' }}>
                        {app.candidateEmail}
                        {app.candidateHeadline ? ` • ${app.candidateHeadline}` : ''}
                      </div>
                      <div style={{ fontSize: '0.88rem', marginTop: 4 }}>
                        Applied for: <strong>{app.jobTitle}</strong> ({app.company})
                      </div>
                    </div>
                    <span className="badge badge-blue">{app.status}</span>
                  </div>

                  {app.candidateSkills && (
                    <div className="skill-tags" style={{ marginTop: 0 }}>
                      {app.candidateSkills.split(',').map((s) => s.trim()).filter(Boolean).map((skill) => (
                        <span className="skill-tag" key={skill}>{skill}</span>
                      ))}
                    </div>
                  )}

                  {app.coverNote && (
                    <div style={{ fontSize: '0.88rem', background: '#f8fafc', padding: 10, borderRadius: 8 }}>
                      <strong>Cover Note:</strong> {app.coverNote}
                    </div>
                  )}

                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10, alignItems: 'center', justifyContent: 'space-between' }}>
                    <div style={{ display: 'flex', gap: 8, flex: '1 1 260px' }}>
                      <input
                        className="input"
                        placeholder="Add recruiter review notes..."
                        value={notesDraft[app.id] ?? app.recruiterNotes ?? ''}
                        onChange={(e) => setNotesDraft({ ...notesDraft, [app.id]: e.target.value })}
                      />
                    </div>
                    <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                      {app.resumeUrl && (
                        <a
                          href={app.resumeUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="btn btn-secondary"
                          style={{ textDecoration: 'none' }}
                        >
                          <ExternalLink size={14} /> Resume
                        </a>
                      )}
                      <select
                        className="select"
                        style={{ width: 'auto' }}
                        value={app.status}
                        onChange={(e) => handleStatusChange(app.id, e.target.value)}
                      >
                        {APP_STATUSES.map((st) => (
                          <option key={st} value={st}>{st}</option>
                        ))}
                      </select>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
