import React, { useEffect, useState } from 'react';
import {
  BellRing,
  CheckCircle2,
  ClipboardList,
  LogOut,
  Play,
  PlusCircle,
  Power,
  RotateCcw,
  SkipForward,
  UserPlus,
  XCircle,
} from 'lucide-react';
import { api } from '../api/client';
import { getDoctorAvatar } from '../utils/doctorAvatars';
import StaffAuthCard from './StaffAuthCard';

const STATUS_BADGE = {
  WAITING: 'badge-amber',
  CALLED: 'badge-blue',
  IN_CONSULTATION: 'badge-teal',
  COMPLETED: 'badge-green',
  SKIPPED: 'badge-slate',
  CANCELLED: 'badge-red',
};

export default function ReceptionDashboard({ overview, auth, onAuthChange }) {
  const [tokens, setTokens] = useState([]);
  const [stats, setStats] = useState(null);
  const [filterDoctorId, setFilterDoctorId] = useState('');
  const [filterStatus, setFilterStatus] = useState('');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [walkIn, setWalkIn] = useState({
    doctorId: '',
    patientName: '',
    patientPhone: '',
    patientAge: '',
    patientGender: 'Male',
    symptoms: '',
    priority: 'NORMAL',
  });
  const [submittingWalkIn, setSubmittingWalkIn] = useState(false);

  const doctors = overview?.doctors || [];

  useEffect(() => {
    if (!walkIn.doctorId && doctors.length > 0) {
      setWalkIn((prev) => ({ ...prev, doctorId: String(doctors[0].id) }));
    }
  }, [doctors, walkIn.doctorId]);

  const loadReceptionData = async () => {
    if (!auth?.token) return;
    try {
      const [tokenList, statsData] = await Promise.all([
        api.getStaffTokens({
          doctorId: filterDoctorId || undefined,
          status: filterStatus || undefined,
        }),
        api.getStaffStats(),
      ]);
      setTokens(tokenList);
      setStats(statsData);
    } catch (err) {
      setError(err.message);
    }
  };

  useEffect(() => {
    loadReceptionData();
  }, [auth?.token, filterDoctorId, filterStatus, overview]);

  if (!auth?.token) {
    return <StaffAuthCard roleLabel="Reception Desk" onSuccess={onAuthChange} />;
  }

  const handleWalkInSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setNotice('');
    setSubmittingWalkIn(true);
    try {
      const created = await api.registerWalkIn({
        doctorId: Number(walkIn.doctorId),
        patientName: walkIn.patientName,
        patientPhone: walkIn.patientPhone,
        patientAge: walkIn.patientAge ? Number(walkIn.patientAge) : null,
        patientGender: walkIn.patientGender,
        symptoms: walkIn.symptoms,
        priority: walkIn.priority,
      });
      setNotice(`Walk-in token ${created.tokenNumber} issued for ${created.patientName}.`);
      setWalkIn((prev) => ({
        ...prev,
        patientName: '',
        patientPhone: '',
        patientAge: '',
        symptoms: '',
        priority: 'NORMAL',
      }));
      await loadReceptionData();
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmittingWalkIn(false);
    }
  };

  const handleStatusChange = async (tokenId, status) => {
    setError('');
    setNotice('');
    try {
      await api.updateTokenStatus(tokenId, status);
      await loadReceptionData();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleCallNext = async (doctorId) => {
    setError('');
    setNotice('');
    try {
      const called = await api.callNextToken(doctorId);
      setNotice(`Called token ${called.tokenNumber} (${called.patientName}) to ${called.roomNumber}.`);
      await loadReceptionData();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleToggleDoctor = async (doc) => {
    setError('');
    try {
      await api.updateDoctorAvailability(doc.id, { available: !doc.available });
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div className="card" style={{ padding: '14px 20px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
          <div>
            <strong style={{ fontSize: '1.05rem' }}>Reception & Front-Desk Queue Control</strong>
            <div className="muted">
              Signed in as {auth.fullName} ({auth.role})
            </div>
          </div>
          <button
            className="btn btn-secondary btn-sm"
            onClick={() => onAuthChange(null)}
          >
            <LogOut size={15} /> Sign Out
          </button>
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {notice && <div className="alert alert-success">{notice}</div>}

      {/* Daily Stats */}
      {stats && (
        <div className="grid-4">
          <div className="stat-card">
            <span className="muted">Total Today</span>
            <span className="stat-value">{stats.totalTokens}</span>
            <span style={{ fontSize: '0.78rem', color: 'var(--teal)' }}>
              {stats.onlineTokens} Online • {stats.walkInTokens} Walk-In
            </span>
          </div>
          <div className="stat-card">
            <span className="muted">Currently Waiting</span>
            <span className="stat-value" style={{ color: 'var(--amber)' }}>
              {stats.waitingTokens}
            </span>
            <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
              {stats.inProgressTokens} active at desk/room
            </span>
          </div>
          <div className="stat-card">
            <span className="muted">Completed Visits</span>
            <span className="stat-value" style={{ color: 'var(--green)' }}>
              {stats.completedTokens}
            </span>
            <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
              {stats.skippedOrCancelledTokens} skipped/cancelled
            </span>
          </div>
          <div className="stat-card">
            <span className="muted">Avg Clinic Wait</span>
            <span className="stat-value">~{stats.estimatedAvgWaitMinutes}m</span>
            <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
              Live across {doctors.length} OPD rooms
            </span>
          </div>
        </div>
      )}

      {/* Doctor Queue Quick Actions */}
      <div className="grid-3">
        {doctors.map((doc) => (
          <div key={doc.id} className="card">
            <div className="card-header" style={{ marginBottom: 10 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <img src={getDoctorAvatar(doc)} alt={doc.name} className="doc-avatar-sm" />
                <div>
                  <div style={{ fontWeight: 700 }}>{doc.name}</div>
                  <div className="muted" style={{ fontSize: '0.8rem' }}>
                    {doc.roomNumber} • {doc.specialization}
                  </div>
                </div>
              </div>
              <button
                className={`btn btn-sm ${doc.available ? 'btn-secondary' : 'btn-danger'}`}
                onClick={() => handleToggleDoctor(doc)}
                title="Toggle Doctor Availability"
              >
                <Power size={14} /> {doc.available ? 'Available' : 'On Break'}
              </button>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
              <div>
                <div className="muted" style={{ fontSize: '0.75rem' }}>Now Serving</div>
                <div style={{ fontSize: '1.25rem', fontWeight: 800, color: 'var(--teal)' }}>
                  {doc.currentTokenNumber || 'Idle'}
                </div>
              </div>
              <div style={{ textAlign: 'right' }}>
                <div className="muted" style={{ fontSize: '0.75rem' }}>Waiting</div>
                <div style={{ fontSize: '1.25rem', fontWeight: 800 }}>{doc.waitingCount}</div>
              </div>
            </div>
            <button
              className="btn btn-primary"
              style={{ width: '100%' }}
              disabled={doc.waitingCount === 0}
              onClick={() => handleCallNext(doc.id)}
            >
              <BellRing size={16} /> Call Next Patient
            </button>
          </div>
        ))}
      </div>

      {/* Register Walk-In + Unified Queue Table */}
      <div className="grid-split">
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">
              <UserPlus size={18} color="#0f766e" /> Register Walk-In Patient
            </h2>
          </div>
          <form onSubmit={handleWalkInSubmit} className="form-grid">
            <div className="form-group full">
              <label>Doctor *</label>
              <select
                className="select"
                value={walkIn.doctorId}
                onChange={(e) => setWalkIn({ ...walkIn, doctorId: e.target.value })}
                required
              >
                {doctors.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name} ({d.roomNumber})
                  </option>
                ))}
              </select>
            </div>
            <div className="form-group">
              <label>Patient Name *</label>
              <input
                className="input"
                value={walkIn.patientName}
                onChange={(e) => setWalkIn({ ...walkIn, patientName: e.target.value })}
                placeholder="Full name"
                required
              />
            </div>
            <div className="form-group">
              <label>Phone *</label>
              <input
                className="input"
                value={walkIn.patientPhone}
                onChange={(e) => setWalkIn({ ...walkIn, patientPhone: e.target.value })}
                placeholder="Mobile number"
                required
              />
            </div>
            <div className="form-group">
              <label>Age</label>
              <input
                className="input"
                type="number"
                min="0"
                max="120"
                value={walkIn.patientAge}
                onChange={(e) => setWalkIn({ ...walkIn, patientAge: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label>Priority</label>
              <select
                className="select"
                value={walkIn.priority}
                onChange={(e) => setWalkIn({ ...walkIn, priority: e.target.value })}
              >
                <option value="NORMAL">Normal Queue</option>
                <option value="URGENT">Urgent / Emergency</option>
              </select>
            </div>
            <div className="form-group full">
              <label>Complaints / Notes</label>
              <input
                className="input"
                value={walkIn.symptoms}
                onChange={(e) => setWalkIn({ ...walkIn, symptoms: e.target.value })}
                placeholder="e.g. High fever, injury"
              />
            </div>
            <div className="form-group full">
              <button className="btn btn-primary" type="submit" disabled={submittingWalkIn}>
                <PlusCircle size={17} /> {submittingWalkIn ? 'Issuing...' : 'Issue Walk-In Token'}
              </button>
            </div>
          </form>
        </section>

        <section className="card">
          <div className="card-header" style={{ flexWrap: 'wrap' }}>
            <h2 className="card-title">
              <ClipboardList size={18} color="#0f766e" /> Unified Queue (Online + Walk-In)
            </h2>
            <div style={{ display: 'flex', gap: 8 }}>
              <select
                className="select"
                style={{ width: 'auto', padding: '6px 10px', fontSize: '0.84rem' }}
                value={filterDoctorId}
                onChange={(e) => setFilterDoctorId(e.target.value)}
              >
                <option value="">All Doctors</option>
                {doctors.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name}
                  </option>
                ))}
              </select>
              <select
                className="select"
                style={{ width: 'auto', padding: '6px 10px', fontSize: '0.84rem' }}
                value={filterStatus}
                onChange={(e) => setFilterStatus(e.target.value)}
              >
                <option value="">All Statuses</option>
                <option value="WAITING">Waiting</option>
                <option value="CALLED">Called</option>
                <option value="IN_CONSULTATION">In Consultation</option>
                <option value="COMPLETED">Completed</option>
                <option value="SKIPPED">Skipped</option>
              </select>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Token</th>
                  <th>Patient</th>
                  <th>Doctor</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {tokens.map((t) => (
                  <tr key={t.id}>
                    <td>
                      <strong>{t.tokenNumber}</strong>
                      {t.priority === 'URGENT' && (
                        <div>
                          <span className="badge badge-red">URGENT</span>
                        </div>
                      )}
                    </td>
                    <td>
                      <div style={{ fontWeight: 600 }}>{t.patientName}</div>
                      <div className="muted" style={{ fontSize: '0.78rem' }}>
                        {t.patientPhone}
                      </div>
                    </td>
                    <td>
                      <div>{t.doctorName}</div>
                      <div className="muted" style={{ fontSize: '0.76rem' }}>
                        {t.roomNumber}
                      </div>
                    </td>
                    <td>
                      <span className={`badge ${t.bookingType === 'ONLINE' ? 'badge-blue' : 'badge-slate'}`}>
                        {t.bookingType === 'ONLINE' ? 'Online' : 'Walk-In'}
                      </span>
                    </td>
                    <td>
                      <span className={`badge ${STATUS_BADGE[t.status] || 'badge-slate'}`}>
                        {t.status.replace('_', ' ')}
                      </span>
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {t.status === 'WAITING' && (
                          <button
                            className="btn btn-secondary btn-sm"
                            onClick={() => handleStatusChange(t.id, 'CALLED')}
                            title="Call Patient"
                          >
                            <BellRing size={13} /> Call
                          </button>
                        )}
                        {(t.status === 'WAITING' || t.status === 'CALLED') && (
                          <button
                            className="btn btn-primary btn-sm"
                            onClick={() => handleStatusChange(t.id, 'IN_CONSULTATION')}
                            title="Start Consultation"
                          >
                            <Play size={13} /> Start
                          </button>
                        )}
                        {(t.status === 'CALLED' || t.status === 'IN_CONSULTATION') && (
                          <button
                            className="btn btn-secondary btn-sm"
                            onClick={() => handleStatusChange(t.id, 'COMPLETED')}
                            title="Mark Completed"
                          >
                            <CheckCircle2 size={13} /> Done
                          </button>
                        )}
                        {(t.status === 'WAITING' || t.status === 'CALLED') && (
                          <button
                            className="btn btn-secondary btn-sm"
                            onClick={() => handleStatusChange(t.id, 'SKIPPED')}
                            title="Skip No-Show"
                          >
                            <SkipForward size={13} />
                          </button>
                        )}
                        {t.status === 'SKIPPED' && (
                          <button
                            className="btn btn-secondary btn-sm"
                            onClick={() => handleStatusChange(t.id, 'WAITING')}
                            title="Re-queue Patient"
                          >
                            <RotateCcw size={13} /> Requeue
                          </button>
                        )}
                        {t.status === 'WAITING' && (
                          <button
                            className="btn btn-danger btn-sm"
                            onClick={() => handleStatusChange(t.id, 'CANCELLED')}
                            title="Cancel"
                          >
                            <XCircle size={13} />
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
                {tokens.length === 0 && (
                  <tr>
                    <td colSpan={6} style={{ textAlign: 'center', color: 'var(--text-muted)', padding: 24 }}>
                      No tokens match the current filter.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>
      </div>
    </div>
  );
}
