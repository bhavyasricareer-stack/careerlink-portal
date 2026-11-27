import React, { useState } from 'react';
import { AlertTriangle, Flag, ShieldAlert, ShieldCheck, X } from 'lucide-react';
import { fraudApi } from '../api/client';

export function FraudBadge({ job }) {
  const score = job?.fraudRiskScore ?? 0;
  const level = job?.fraudRiskLevel || 'LOW';

  if (level === 'CRITICAL' || level === 'HIGH') {
    return (
      <span className="badge badge-red" style={{ gap: 5 }}>
        <ShieldAlert size={13} /> {level === 'CRITICAL' ? 'Likely Fraud' : 'Suspicious'} ({score}/100)
      </span>
    );
  }
  if (level === 'MEDIUM') {
    return (
      <span className="badge badge-amber" style={{ gap: 5 }}>
        <AlertTriangle size={13} /> Caution ({score}/100)
      </span>
    );
  }
  return (
    <span className="badge badge-green" style={{ gap: 5 }}>
      <ShieldCheck size={13} /> Verified Safe ({score}/100)
    </span>
  );
}

export function FraudReportModal({ job, allowReport = false, onClose, onReported }) {
  const [reason, setReason] = useState('PAYMENT_SCAM');
  const [details, setDetails] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState({ type: '', text: '' });

  if (!job) return null;

  const signals = job.fraudSignals || job.signals || [];
  const riskScore = job.fraudRiskScore ?? 0;
  const trustScore = job.recruiterTrustScore ?? 90;

  async function handleSubmitReport(e) {
    e.preventDefault();
    setSubmitting(true);
    setMessage({ type: '', text: '' });
    try {
      const res = await fraudApi.reportJob(job.id || job.jobId, { reason, details });
      setMessage({ type: 'success', text: 'Fraud report submitted and AI-RFDS risk score updated.' });
      setDetails('');
      if (onReported && res?.updatedJob) {
        onReported(res.updatedJob);
      }
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="modal-backdrop">
      <div className="card modal-card" style={{ maxWidth: 680 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 12 }}>
          <div>
            <h2 style={{ margin: 0, fontSize: '1.15rem' }}>AI-RFDS Authenticity &amp; Fraud Report</h2>
            <div className="muted" style={{ fontSize: '0.88rem', marginTop: 2 }}>
              {job.title} &bull; {job.company}
            </div>
          </div>
          <button type="button" className="btn btn-secondary" style={{ padding: '6px 10px' }} onClick={onClose}>
            <X size={16} />
          </button>
        </div>

        <div className="grid-3" style={{ marginTop: 14, marginBottom: 14 }}>
          <div className="xai-panel" style={{ marginTop: 0 }}>
            <div className="stat-label">Fraud Risk Score</div>
            <div style={{ fontSize: '1.35rem', fontWeight: 700, color: riskScore >= 50 ? 'var(--danger)' : riskScore >= 25 ? 'var(--warning)' : 'var(--success)' }}>
              {riskScore} / 100
            </div>
            <div className="muted" style={{ fontSize: '0.78rem' }}>Verdict: {job.fraudVerdict || 'AUTHENTIC'}</div>
          </div>
          <div className="xai-panel" style={{ marginTop: 0 }}>
            <div className="stat-label">Recruiter Trust</div>
            <div style={{ fontSize: '1.35rem', fontWeight: 700, color: trustScore >= 75 ? 'var(--success)' : 'var(--warning)' }}>
              {trustScore} / 100
            </div>
            <div className="muted" style={{ fontSize: '0.78rem' }}>{job.recruiterTrustBadge || 'STANDARD'}</div>
          </div>
          <div className="xai-panel" style={{ marginTop: 0 }}>
            <div className="stat-label">Community Reports</div>
            <div style={{ fontSize: '1.35rem', fontWeight: 700 }}>{job.reportCount ?? 0}</div>
            <div className="muted" style={{ fontSize: '0.78rem' }}>Recruiter: {job.recruiterEmail || 'N/A'}</div>
          </div>
        </div>

        {job.fraudSummary && (
          <div className={`alert ${riskScore >= 50 ? 'alert-error' : 'alert-success'}`} style={{ marginBottom: 12 }}>
            {job.fraudSummary}
          </div>
        )}

        <div style={{ marginBottom: 14 }}>
          <div style={{ fontWeight: 700, fontSize: '0.92rem', marginBottom: 8 }}>
            Explainable Risk Signals ({signals.length})
          </div>
          {signals.length === 0 ? (
            <div className="xai-panel" style={{ marginTop: 0, color: 'var(--success)' }}>
              No fraudulent keywords, fee solicitations, compensation anomalies, or off-platform phishing links detected.
            </div>
          ) : (
            <div style={{ display: 'grid', gap: 8 }}>
              {signals.map((sig, idx) => (
                <div className="signal-item" key={`${sig.category}-${idx}`}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                    <strong style={{ fontSize: '0.9rem' }}>{sig.title}</strong>
                    <span className={`badge ${sig.severity === 'CRITICAL' || sig.severity === 'HIGH' ? 'badge-red' : 'badge-amber'}`}>
                      {sig.severity} (+{sig.weightPoints} pts)
                    </span>
                  </div>
                  <div style={{ fontSize: '0.84rem', marginTop: 4 }}>{sig.evidence}</div>
                  <div className="muted" style={{ fontSize: '0.8rem', marginTop: 4 }}>
                    Recommendation: {sig.recommendation}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {allowReport && (
          <form onSubmit={handleSubmitReport} className="xai-panel" style={{ marginTop: 12 }}>
            <div style={{ fontWeight: 700, fontSize: '0.9rem', display: 'flex', alignItems: 'center', gap: 6, marginBottom: 10 }}>
              <Flag size={15} /> Report Suspicious Job Posting
            </div>
            {message.text && (
              <div className={`alert ${message.type === 'error' ? 'alert-error' : 'alert-success'}`}>
                {message.text}
              </div>
            )}
            <div className="grid-2">
              <div className="form-group">
                <label className="form-label">Fraud Category</label>
                <select className="select" value={reason} onChange={(e) => setReason(e.target.value)}>
                  <option value="PAYMENT_SCAM">Asked for Registration / Training Fee</option>
                  <option value="OFF_PLATFORM_PHISHING">WhatsApp / Telegram / Personal Info Phishing</option>
                  <option value="FAKE_COMPANY">Fake / Impersonated Company</option>
                  <option value="UNREALISTIC_SALARY">Misleading Compensation</option>
                  <option value="SPAM_OR_DUPLICATE">Spam or Duplicate Scam</option>
                </select>
              </div>
              <div className="form-group">
                <label className="form-label">Details / Evidence</label>
                <input
                  className="input"
                  placeholder="Describe what seemed suspicious..."
                  value={details}
                  onChange={(e) => setDetails(e.target.value)}
                  required
                />
              </div>
            </div>
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <button className="btn btn-danger" type="submit" disabled={submitting}>
                <Flag size={14} /> {submitting ? 'Submitting...' : 'Submit Fraud Report'}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
