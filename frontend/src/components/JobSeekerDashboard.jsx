import React, { useEffect, useState } from 'react';
import { Briefcase, FileText, MapPin, Search, Send, UserCheck, CheckCircle2 } from 'lucide-react';
import { applicationsApi, jobsApi, profileApi } from '../api/client';

const STATUS_BADGE = {
  SUBMITTED: 'badge-blue',
  UNDER_REVIEW: 'badge-amber',
  SHORTLISTED: 'badge-green',
  HIRED: 'badge-green',
  REJECTED: 'badge-red',
};

export default function JobSeekerDashboard({ user }) {
  const [tab, setTab] = useState('jobs');
  const [jobs, setJobs] = useState([]);
  const [applications, setApplications] = useState([]);
  const [profile, setProfile] = useState({
    fullName: user.name || '',
    headline: '',
    phone: '',
    location: '',
    skills: '',
    experienceYears: 0,
    education: '',
    summary: '',
    resumeUrl: '',
  });
  const [searchQuery, setSearchQuery] = useState('');
  const [locationFilter, setLocationFilter] = useState('');
  const [typeFilter, setTypeFilter] = useState('');
  const [selectedJob, setSelectedJob] = useState(null);
  const [coverNote, setCoverNote] = useState('');
  const [banner, setBanner] = useState({ type: '', text: '' });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadInitialData();
  }, []);

  async function loadInitialData() {
    setLoading(true);
    try {
      const [jobsData, appsData, profileData] = await Promise.all([
        jobsApi.list({ status: 'OPEN' }),
        applicationsApi.mine(),
        profileApi.getMe(),
      ]);
      setJobs(jobsData || []);
      setApplications(appsData || []);
      if (profileData) {
        setProfile((prev) => ({
          ...prev,
          ...profileData,
          fullName: profileData.fullName || user.name || '',
        }));
      }
    } catch (err) {
      setBanner({ type: 'error', text: err.message });
    } finally {
      setLoading(false);
    }
  }

  async function handleSearch(e) {
    e.preventDefault();
    setBanner({ type: '', text: '' });
    try {
      const data = await jobsApi.list({
        q: searchQuery,
        location: locationFilter,
        employmentType: typeFilter,
        status: 'OPEN',
      });
      setJobs(data || []);
    } catch (err) {
      setBanner({ type: 'error', text: err.message });
    }
  }

  async function handleApply(e) {
    e.preventDefault();
    if (!selectedJob) return;
    setBanner({ type: '', text: '' });
    try {
      const created = await applicationsApi.apply({ jobId: selectedJob.id, coverNote });
      setApplications((prev) => [created, ...prev]);
      setSelectedJob(null);
      setCoverNote('');
      setBanner({ type: 'success', text: `Application submitted for ${created.jobTitle}!` });
    } catch (err) {
      setBanner({ type: 'error', text: err.message });
    }
  }

  async function handleSaveProfile(e) {
    e.preventDefault();
    setBanner({ type: '', text: '' });
    try {
      const saved = await profileApi.saveMe({
        ...profile,
        experienceYears: Number(profile.experienceYears || 0),
      });
      setProfile(saved);
      setBanner({ type: 'success', text: 'Candidate profile saved successfully.' });
    } catch (err) {
      setBanner({ type: 'error', text: err.message });
    }
  }

  const appliedJobIds = new Set(applications.map((a) => a.jobId));

  return (
    <div>
      <div className="grid-3" style={{ marginBottom: 20 }}>
        <div className="stat-card">
          <div className="stat-label">Open Opportunities</div>
          <div className="stat-value">{jobs.length}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">My Applications</div>
          <div className="stat-value">{applications.length}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Profile Status</div>
          <div className="stat-value" style={{ fontSize: '1.15rem', marginTop: 10 }}>
            {profile.profileComplete ? (
              <span className="badge badge-green">Complete</span>
            ) : (
              <span className="badge badge-amber">Needs Completion</span>
            )}
          </div>
        </div>
      </div>

      <div className="tabs">
        <button className={`tab-btn ${tab === 'jobs' ? 'active' : ''}`} onClick={() => setTab('jobs')}>
          <Briefcase size={16} /> Browse Jobs
        </button>
        <button className={`tab-btn ${tab === 'applications' ? 'active' : ''}`} onClick={() => setTab('applications')}>
          <FileText size={16} /> My Applications ({applications.length})
        </button>
        <button className={`tab-btn ${tab === 'profile' ? 'active' : ''}`} onClick={() => setTab('profile')}>
          <UserCheck size={16} /> Candidate Profile
        </button>
      </div>

      {banner.text && (
        <div className={`alert ${banner.type === 'error' ? 'alert-error' : 'alert-success'}`}>
          {banner.text}
        </div>
      )}

      {tab === 'jobs' && (
        <div>
          <form className="card" onSubmit={handleSearch} style={{ marginBottom: 18 }}>
            <div className="grid-3">
              <input
                className="input"
                placeholder="Search title, company, or skills..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
              />
              <input
                className="input"
                placeholder="Location (e.g. Bengaluru, Remote)"
                value={locationFilter}
                onChange={(e) => setLocationFilter(e.target.value)}
              />
              <div style={{ display: 'flex', gap: 10 }}>
                <select className="select" value={typeFilter} onChange={(e) => setTypeFilter(e.target.value)}>
                  <option value="">All Types</option>
                  <option value="FULL_TIME">Full Time</option>
                  <option value="REMOTE">Remote</option>
                  <option value="PART_TIME">Part Time</option>
                  <option value="CONTRACT">Contract</option>
                  <option value="INTERNSHIP">Internship</option>
                </select>
                <button className="btn btn-primary" type="submit">
                  <Search size={16} /> Filter
                </button>
              </div>
            </div>
          </form>

          {loading ? (
            <div className="card">Loading jobs...</div>
          ) : jobs.length === 0 ? (
            <div className="card muted">No matching open jobs found.</div>
          ) : (
            <div className="grid-2">
              {jobs.map((job) => {
                const alreadyApplied = appliedJobIds.has(job.id);
                return (
                  <div className="card" key={job.id} style={{ display: 'flex', flexDirection: 'column', justifyContent: 'space-between', gap: 12 }}>
                    <div>
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10 }}>
                        <div>
                          <h3 style={{ margin: 0, fontSize: '1.08rem' }}>{job.title}</h3>
                          <div className="muted" style={{ fontSize: '0.9rem', marginTop: 2 }}>
                            {job.company}
                          </div>
                        </div>
                        <span className="badge badge-blue">{job.employmentType}</span>
                      </div>

                      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 12, marginTop: 10, fontSize: '0.84rem' }} className="muted">
                        <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                          <MapPin size={14} /> {job.location}
                        </span>
                        <span>{job.salaryRange}</span>
                        <span>Level: {job.experienceLevel}</span>
                      </div>

                      <p style={{ fontSize: '0.9rem', margin: '10px 0' }}>{job.description}</p>

                      {job.skills && (
                        <div className="skill-tags">
                          {job.skills.split(',').map((s) => s.trim()).filter(Boolean).map((skill) => (
                            <span className="skill-tag" key={skill}>{skill}</span>
                          ))}
                        </div>
                      )}
                    </div>

                    <div style={{ display: 'flex', justifyContent: 'flex-end', paddingTop: 6 }}>
                      {alreadyApplied ? (
                        <span className="badge badge-green" style={{ padding: '6px 12px', gap: 6 }}>
                          <CheckCircle2 size={14} /> Applied
                        </span>
                      ) : (
                        <button className="btn btn-primary" onClick={() => setSelectedJob(job)}>
                          <Send size={15} /> Apply Now
                        </button>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {tab === 'applications' && (
        <div className="card">
          <h2 style={{ marginTop: 0, fontSize: '1.15rem' }}>Application Tracking</h2>
          {applications.length === 0 ? (
            <p className="muted">You have not submitted any applications yet.</p>
          ) : (
            <div style={{ display: 'grid', gap: 12 }}>
              {applications.map((app) => (
                <div
                  key={app.id}
                  style={{
                    border: '1px solid var(--border)',
                    borderRadius: 10,
                    padding: 14,
                    display: 'flex',
                    justifyContent: 'space-between',
                    flexWrap: 'wrap',
                    gap: 12,
                  }}
                >
                  <div>
                    <div style={{ fontWeight: 700 }}>{app.jobTitle}</div>
                    <div className="muted" style={{ fontSize: '0.88rem' }}>{app.company}</div>
                    {app.coverNote && (
                      <div style={{ fontSize: '0.86rem', marginTop: 6 }}>
                        <strong>Cover Note:</strong> {app.coverNote}
                      </div>
                    )}
                    {app.recruiterNotes && (
                      <div style={{ fontSize: '0.86rem', marginTop: 4, color: 'var(--primary)' }}>
                        <strong>Recruiter Feedback:</strong> {app.recruiterNotes}
                      </div>
                    )}
                  </div>
                  <div style={{ textAlign: 'right' }}>
                    <span className={`badge ${STATUS_BADGE[app.status] || 'badge-slate'}`}>{app.status}</span>
                    <div className="muted" style={{ fontSize: '0.78rem', marginTop: 6 }}>
                      Applied {new Date(app.createdAt).toLocaleDateString()}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {tab === 'profile' && (
        <form className="card" onSubmit={handleSaveProfile}>
          <h2 style={{ marginTop: 0, fontSize: '1.15rem' }}>Candidate Profile</h2>
          <div className="grid-2">
            <div className="form-group">
              <label className="form-label">Full Name</label>
              <input
                className="input"
                value={profile.fullName || ''}
                onChange={(e) => setProfile({ ...profile, fullName: e.target.value })}
                required
              />
            </div>
            <div className="form-group">
              <label className="form-label">Professional Headline</label>
              <input
                className="input"
                placeholder="e.g. Java Microservices Engineer"
                value={profile.headline || ''}
                onChange={(e) => setProfile({ ...profile, headline: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Phone</label>
              <input
                className="input"
                value={profile.phone || ''}
                onChange={(e) => setProfile({ ...profile, phone: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Location</label>
              <input
                className="input"
                value={profile.location || ''}
                onChange={(e) => setProfile({ ...profile, location: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Years of Experience</label>
              <input
                className="input"
                type="number"
                min={0}
                value={profile.experienceYears ?? 0}
                onChange={(e) => setProfile({ ...profile, experienceYears: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Education</label>
              <input
                className="input"
                value={profile.education || ''}
                onChange={(e) => setProfile({ ...profile, education: e.target.value })}
              />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Skills (comma-separated)</label>
            <input
              className="input"
              placeholder="Java, Spring Boot, Microservices, React, Docker"
              value={profile.skills || ''}
              onChange={(e) => setProfile({ ...profile, skills: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Resume Link (URL)</label>
            <input
              className="input"
              placeholder="https://..."
              value={profile.resumeUrl || ''}
              onChange={(e) => setProfile({ ...profile, resumeUrl: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Professional Summary</label>
            <textarea
              className="textarea"
              value={profile.summary || ''}
              onChange={(e) => setProfile({ ...profile, summary: e.target.value })}
            />
          </div>

          <button className="btn btn-primary" type="submit">Save Candidate Profile</button>
        </form>
      )}

      {selectedJob && (
        <div className="modal-backdrop">
          <div className="card modal-card">
            <h2 style={{ marginTop: 0 }}>Apply for {selectedJob.title}</h2>
            <p className="muted" style={{ marginTop: 0 }}>
              {selectedJob.company} &bull; {selectedJob.location}
            </p>
            <div className="alert" style={{ background: '#f8fafc', border: '1px solid var(--border)' }}>
              Your saved profile ({profile.fullName || user.email}) will be attached automatically via Profile Service.
            </div>
            <form onSubmit={handleApply}>
              <div className="form-group">
                <label className="form-label">Cover Note (optional)</label>
                <textarea
                  className="textarea"
                  placeholder="Highlight relevant experience or availability..."
                  value={coverNote}
                  onChange={(e) => setCoverNote(e.target.value)}
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="btn btn-secondary" onClick={() => setSelectedJob(null)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  <Send size={15} /> Submit Application
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
