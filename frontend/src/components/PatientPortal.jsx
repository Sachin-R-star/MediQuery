import React, { useEffect, useState } from 'react';
import {
  CalendarCheck,
  CheckCircle2,
  Clock,
  FileDown,
  Search,
  Sparkles,
  Stethoscope,
  Ticket,
  UserCheck,
  XCircle,
} from 'lucide-react';
import { api } from '../api/client';
import { getDoctorAvatar } from '../utils/doctorAvatars';

const STATUS_BADGE = {
  WAITING: 'badge-amber',
  CALLED: 'badge-blue',
  IN_CONSULTATION: 'badge-teal',
  COMPLETED: 'badge-green',
  SKIPPED: 'badge-slate',
  CANCELLED: 'badge-red',
};

export default function PatientPortal({ overview }) {
  const doctors = overview?.doctors || [];

  const [form, setForm] = useState({
    doctorId: '',
    patientName: '',
    patientPhone: '',
    patientAge: '',
    patientGender: 'Male',
    patientEmail: '',
    slotWindow: 'Next Available Slot',
    symptoms: '',
  });
  const [bookingLoading, setBookingLoading] = useState(false);
  const [bookingError, setBookingError] = useState('');
  const [bookedToken, setBookedToken] = useState(null);

  const [trackQuery, setTrackQuery] = useState('');
  const [trackPhone, setTrackPhone] = useState('');
  const [trackedToken, setTrackedToken] = useState(null);
  const [trackError, setTrackError] = useState('');
  const [trackLoading, setTrackLoading] = useState(false);

  useEffect(() => {
    if (!form.doctorId && doctors.length > 0) {
      const firstAvail = doctors.find((d) => d.available) || doctors[0];
      setForm((prev) => ({ ...prev, doctorId: String(firstAvail.id) }));
    }
  }, [doctors, form.doctorId]);

  // Refresh tracked token automatically whenever SSE clinic overview updates
  useEffect(() => {
    if (!trackedToken?.tokenNumber) return;
    api
      .trackToken(trackedToken.tokenNumber, trackPhone || trackedToken.patientPhone)
      .then((fresh) => setTrackedToken(fresh))
      .catch(() => {});
  }, [overview]);

  const handleBook = async (e) => {
    e.preventDefault();
    setBookingError('');
    setBookingLoading(true);
    try {
      const res = await api.bookOnlineToken({
        doctorId: Number(form.doctorId),
        patientName: form.patientName,
        patientPhone: form.patientPhone,
        patientAge: form.patientAge ? Number(form.patientAge) : null,
        patientGender: form.patientGender,
        patientEmail: form.patientEmail || null,
        slotWindow: form.slotWindow,
        symptoms: form.symptoms,
      });
      setBookedToken(res);
      setTrackedToken(res);
      setTrackQuery(res.tokenNumber);
      setTrackPhone(res.patientPhone);
      setForm((prev) => ({
        ...prev,
        patientName: '',
        patientPhone: '',
        patientAge: '',
        patientEmail: '',
        symptoms: '',
      }));
    } catch (err) {
      setBookingError(err.message);
    } finally {
      setBookingLoading(false);
    }
  };

  const handleTrack = async (e) => {
    e.preventDefault();
    if (!trackQuery.trim()) return;
    setTrackError('');
    setTrackLoading(true);
    try {
      const input = trackQuery.trim();
      if (/^[A-Za-z]-\d+/.test(input)) {
        const res = await api.trackToken(input.toUpperCase(), trackPhone);
        setTrackedToken(res);
      } else {
        const list = await api.trackByPhone(input);
        if (!list.length) {
          setTrackError('No token found for this phone number today.');
          setTrackedToken(null);
        } else {
          setTrackedToken(list[0]);
        }
      }
    } catch (err) {
      setTrackError(err.message);
      setTrackedToken(null);
    } finally {
      setTrackLoading(false);
    }
  };

  const handleCancel = async () => {
    if (!trackedToken) return;
    try {
      const updated = await api.cancelPatientToken(
        trackedToken.id,
        trackPhone || trackedToken.patientPhone
      );
      setTrackedToken(updated);
    } catch (err) {
      setTrackError(err.message);
    }
  };

  const handleDownloadRx = async () => {
    if (!trackedToken) return;
    try {
      await api.downloadPrescriptionPdf(
        `/public/prescriptions/token/${encodeURIComponent(trackedToken.tokenNumber)}/pdf?phone=${encodeURIComponent(
          trackedToken.patientPhone
        )}`,
        `prescription-${trackedToken.tokenNumber}.pdf`
      );
    } catch (err) {
      setTrackError(err.message);
    }
  };

  const availableDoctorsCount = doctors.filter((d) => d.available).length;
  const totalWaitingCount = doctors.reduce((acc, d) => acc + (d.waitingCount || 0), 0);
  const avgClinicWait = doctors.length
    ? Math.round(doctors.reduce((acc, d) => acc + (d.estimatedNewWaitMinutes || 0), 0) / doctors.length)
    : 0;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
      {/* Hero Banner */}
      <section className="hero-card">
        <div>
          <div className="hero-eyebrow">
            <Sparkles size={14} /> Smart Local Clinic Queue • Zero Waiting Hassle
          </div>
          <h2 className="hero-title">
            Book Your OPD Token from Home &amp; Track Your Turn Live
          </h2>
          <p className="hero-subtitle">
            See real-time doctor availability, exact patients ahead, and estimated wait time — and download your digital prescription PDF right after consultation.
          </p>

          <div className="hero-metrics">
            <div className="hero-metric-pill">
              <strong>{availableDoctorsCount} / {doctors.length || 3}</strong>
              <span>Doctors Available</span>
            </div>
            <div className="hero-metric-pill">
              <strong>{totalWaitingCount}</strong>
              <span>Patients in Queue</span>
            </div>
            <div className="hero-metric-pill">
              <strong>~{avgClinicWait} min</strong>
              <span>Avg. Est. Wait</span>
            </div>
          </div>

          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
            <a href="#book-section" className="btn btn-primary" style={{ textDecoration: 'none' }}>
              <Ticket size={17} /> Book Online Token
            </a>
            <a href="#track-section" className="btn btn-secondary" style={{ textDecoration: 'none' }}>
              <Search size={17} /> Track Live Position
            </a>
          </div>
        </div>

        <div className="hero-img-wrap">
          <img
            src="/images/hero-clinic.svg"
            alt="MediQueue live digital clinic token and prescription flow"
            className="hero-img"
          />
        </div>
      </section>

      {/* Live Doctors Snapshot */}
      <section>
        <div className="card-header" style={{ marginBottom: 12 }}>
          <div>
            <h2 className="card-title">
              <Stethoscope size={19} color="#0f766e" /> Available Doctors & Live Wait Times
            </h2>
            <p className="muted" style={{ margin: '2px 0 0' }}>
              Click any doctor card to pre-select them for instant online booking.
            </p>
          </div>
        </div>
        <div className="grid-3">
          {doctors.map((doc) => {
            const isSelected = String(doc.id) === String(form.doctorId);
            return (
              <div
                key={doc.id}
                className={`card doc-card ${isSelected ? 'selected' : ''}`}
                style={{ cursor: 'pointer' }}
                onClick={() => setForm((prev) => ({ ...prev, doctorId: String(doc.id) }))}
              >
                <div className="card-header" style={{ marginBottom: 12 }}>
                  <span className="badge badge-teal">{doc.roomNumber}</span>
                  <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                    {isSelected && (
                      <span className="badge badge-teal">
                        <CheckCircle2 size={12} /> Selected
                      </span>
                    )}
                    <span className={`badge ${doc.available ? 'badge-green' : 'badge-red'}`}>
                      {doc.available ? 'Available' : 'On Break'}
                    </span>
                  </div>
                </div>

                <div className="doc-profile-row">
                  <img
                    src={getDoctorAvatar(doc)}
                    alt={doc.name}
                    className="doc-avatar"
                  />
                  <div>
                    <h3 style={{ margin: '0 0 2px', fontSize: '1.04rem' }}>{doc.name}</h3>
                    <p className="muted" style={{ margin: 0, fontSize: '0.82rem' }}>
                      {doc.specialization}
                    </p>
                    <p className="muted" style={{ margin: 0, fontSize: '0.75rem' }}>
                      {doc.qualification}
                    </p>
                  </div>
                </div>

                <div
                  style={{
                    display: 'grid',
                    gridTemplateColumns: 'repeat(3, 1fr)',
                    gap: 8,
                    padding: '10px 12px',
                    background: 'var(--surface-muted)',
                    borderRadius: 10,
                    textAlign: 'center',
                  }}
                >
                  <div>
                    <div style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>Serving</div>
                    <div style={{ fontWeight: 800, color: 'var(--teal)' }}>
                      {doc.currentTokenNumber || '—'}
                    </div>
                  </div>
                  <div>
                    <div style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>In Queue</div>
                    <div style={{ fontWeight: 800 }}>{doc.waitingCount}</div>
                  </div>
                  <div>
                    <div style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>Est. Wait</div>
                    <div style={{ fontWeight: 800 }}>~{doc.estimatedNewWaitMinutes}m</div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </section>

      <div className="grid-2">
        {/* Book Online Token */}
        <section id="book-section" className="card">
          <div className="card-header">
            <h2 className="card-title">
              <Ticket size={19} color="#0f766e" /> Book Online Token
            </h2>
            <span className="badge badge-blue">From Home</span>
          </div>

          {bookingError && <div className="alert alert-error">{bookingError}</div>}
          {bookedToken && (
            <div className="alert alert-success">
              Token <strong>{bookedToken.tokenNumber}</strong> booked! Live tracker updated on the right.
            </div>
          )}

          <form onSubmit={handleBook} className="form-grid">
            <div className="form-group full">
              <label>Select Doctor</label>
              <select
                className="select"
                value={form.doctorId}
                onChange={(e) => setForm({ ...form, doctorId: e.target.value })}
                required
              >
                {doctors.map((d) => (
                  <option key={d.id} value={d.id} disabled={!d.available}>
                    {d.name} ({d.specialization}) — ~{d.estimatedNewWaitMinutes} min wait
                    {!d.available ? ' [Unavailable]' : ''}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label>Patient Full Name *</label>
              <input
                className="input"
                placeholder="e.g. Rahul Sharma"
                value={form.patientName}
                onChange={(e) => setForm({ ...form, patientName: e.target.value })}
                required
              />
            </div>

            <div className="form-group">
              <label>Mobile Number *</label>
              <input
                className="input"
                placeholder="10-digit mobile number"
                value={form.patientPhone}
                onChange={(e) => setForm({ ...form, patientPhone: e.target.value })}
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
                placeholder="Years"
                value={form.patientAge}
                onChange={(e) => setForm({ ...form, patientAge: e.target.value })}
              />
            </div>

            <div className="form-group">
              <label>Gender</label>
              <select
                className="select"
                value={form.patientGender}
                onChange={(e) => setForm({ ...form, patientGender: e.target.value })}
              >
                <option value="Male">Male</option>
                <option value="Female">Female</option>
                <option value="Other">Other</option>
              </select>
            </div>

            <div className="form-group">
              <label>Preferred Slot Window</label>
              <select
                className="select"
                value={form.slotWindow}
                onChange={(e) => setForm({ ...form, slotWindow: e.target.value })}
              >
                <option value="Next Available Slot">Next Available Slot</option>
                <option value="Morning OPD (09:00 - 12:00)">Morning OPD (09:00 - 12:00)</option>
                <option value="Afternoon OPD (12:00 - 14:00)">Afternoon OPD (12:00 - 14:00)</option>
                <option value="Evening OPD (17:00 - 20:30)">Evening OPD (17:00 - 20:30)</option>
              </select>
            </div>

            <div className="form-group">
              <label>Email (Optional for Rx Alerts)</label>
              <input
                className="input"
                type="email"
                placeholder="you@example.com"
                value={form.patientEmail}
                onChange={(e) => setForm({ ...form, patientEmail: e.target.value })}
              />
            </div>

            <div className="form-group full">
              <label>Symptoms / Reason for Visit</label>
              <textarea
                className="textarea"
                rows={2}
                placeholder="Briefly describe symptoms (e.g. fever since 2 days, throat pain)"
                value={form.symptoms}
                onChange={(e) => setForm({ ...form, symptoms: e.target.value })}
              />
            </div>

            <div className="form-group full">
              <button className="btn btn-primary" type="submit" disabled={bookingLoading}>
                <CalendarCheck size={18} />
                {bookingLoading ? 'Generating Token...' : 'Book Live Queue Token'}
              </button>
            </div>
          </form>
        </section>

        {/* Live Token Tracker */}
        <section id="track-section" className="card">
          <div className="card-header">
            <h2 className="card-title">
              <Clock size={19} color="#0f766e" /> Live Token Position & Rx Download
            </h2>
            <span className="badge badge-green">Real-Time SSE</span>
          </div>

          <form onSubmit={handleTrack} style={{ display: 'flex', gap: 8, marginBottom: 14, flexWrap: 'wrap' }}>
            <input
              className="input"
              style={{ flex: '1 1 160px' }}
              placeholder="Token (e.g. A-002) or Phone"
              value={trackQuery}
              onChange={(e) => setTrackQuery(e.target.value)}
            />
            <input
              className="input"
              style={{ flex: '1 1 140px' }}
              placeholder="Phone (optional)"
              value={trackPhone}
              onChange={(e) => setTrackPhone(e.target.value)}
            />
            <button className="btn btn-secondary" type="submit" disabled={trackLoading}>
              <Search size={16} /> Track
            </button>
          </form>

          {(() => {
            const liveTokens = Array.from(
              new Set(
                doctors.flatMap((d) => [
                  ...(d.currentTokenNumber ? [d.currentTokenNumber] : []),
                  ...(d.nextTokens || []).map((t) => t.tokenNumber),
                ])
              )
            ).slice(0, 6);

            if (!liveTokens.length) {
              return (
                <div className="muted" style={{ fontSize: '0.8rem', marginBottom: 14 }}>
                  No active tokens in today&apos;s queue yet — book one on the left to test live tracking!
                </div>
              );
            }

            return (
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 14, alignItems: 'center' }}>
                <span className="muted" style={{ fontSize: '0.78rem' }}>Live tokens today:</span>
                {liveTokens.map((sample) => (
                  <button
                    key={sample}
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={async () => {
                      setTrackQuery(sample);
                      setTrackError('');
                      try {
                        const res = await api.trackToken(sample);
                        setTrackedToken(res);
                      } catch (err) {
                        setTrackError(err.message);
                      }
                    }}
                  >
                    {sample}
                  </button>
                ))}
              </div>
            );
          })()}

          {trackError && <div className="alert alert-error">{trackError}</div>}

          {trackedToken ? (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              <div className="token-slip">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                  <div>
                    <div style={{ fontSize: '0.78rem', opacity: 0.85 }}>YOUR QUEUE TOKEN</div>
                    <div className="token-big">{trackedToken.tokenNumber}</div>
                    <div style={{ fontSize: '0.92rem', marginTop: 4 }}>
                      {trackedToken.patientName} • {trackedToken.doctorName} ({trackedToken.roomNumber})
                    </div>
                  </div>
                  <span className={`badge ${STATUS_BADGE[trackedToken.status] || 'badge-slate'}`}>
                    {trackedToken.status.replace('_', ' ')}
                  </span>
                </div>

                <div
                  style={{
                    display: 'grid',
                    gridTemplateColumns: 'repeat(3, 1fr)',
                    gap: 10,
                    marginTop: 18,
                    paddingTop: 14,
                    borderTop: '1px solid rgba(255,255,255,0.2)',
                  }}
                >
                  <div>
                    <div style={{ fontSize: '0.74rem', opacity: 0.8 }}>Now Serving</div>
                    <div style={{ fontSize: '1.25rem', fontWeight: 800 }}>
                      {trackedToken.currentServingToken || '—'}
                    </div>
                  </div>
                  <div>
                    <div style={{ fontSize: '0.74rem', opacity: 0.8 }}>Patients Ahead</div>
                    <div style={{ fontSize: '1.25rem', fontWeight: 800 }}>
                      {trackedToken.patientsAhead}
                    </div>
                  </div>
                  <div>
                    <div style={{ fontSize: '0.74rem', opacity: 0.8 }}>Est. Wait</div>
                    <div style={{ fontSize: '1.25rem', fontWeight: 800 }}>
                      {trackedToken.status === 'CALLED'
                        ? 'Your Turn!'
                        : trackedToken.status === 'WAITING'
                        ? `~${trackedToken.estimatedWaitMinutes} min`
                        : '0 min'}
                    </div>
                  </div>
                </div>
              </div>

              {trackedToken.status === 'CALLED' && (
                <div className="alert alert-success">
                  <UserCheck size={18} />
                  <strong>Your token is CALLED!</strong> Please proceed to {trackedToken.roomNumber} now.
                </div>
              )}

              <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                {trackedToken.hasPrescription && (
                  <button className="btn btn-primary" type="button" onClick={handleDownloadRx}>
                    <FileDown size={17} /> Download Digital Prescription PDF
                  </button>
                )}
                {(trackedToken.status === 'WAITING' || trackedToken.status === 'CALLED') && (
                  <button className="btn btn-danger" type="button" onClick={handleCancel}>
                    <XCircle size={17} /> Cancel Token
                  </button>
                )}
              </div>
            </div>
          ) : (
            <div className="tracker-empty-box">
              <img
                src="/images/rx-illustration.svg"
                alt="Digital prescription and live token tracker"
                style={{ width: 170, height: 'auto', marginBottom: 10 }}
              />
              <div style={{ fontWeight: 700, color: 'var(--text)', marginBottom: 4 }}>
                Track Your Live Queue Turn &amp; Rx PDF
              </div>
              <div style={{ fontSize: '0.86rem' }}>
                Enter your token number (like <strong>A-001</strong>) or mobile number to see live queue position,
                estimated wait time, and download your digital prescription PDF after consultation.
              </div>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
