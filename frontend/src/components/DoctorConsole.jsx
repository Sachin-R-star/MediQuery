import React, { useEffect, useState } from 'react';
import {
  BellRing,
  FileDown,
  FileText,
  LogOut,
  Plus,
  Stethoscope,
  Trash2,
} from 'lucide-react';
import { api } from '../api/client';
import StaffAuthCard from './StaffAuthCard';

const EMPTY_MED = {
  medicineName: '',
  dosage: '',
  frequency: '1-0-1',
  duration: '5 days',
  instructions: 'After food',
};

export default function DoctorConsole({ overview, auth, onAuthChange }) {
  const doctors = overview?.doctors || [];
  const isDoctorOrAdmin = auth?.role === 'DOCTOR' || auth?.role === 'ADMIN';

  const [selectedDoctorId, setSelectedDoctorId] = useState('');
  const [queue, setQueue] = useState([]);
  const [activeToken, setActiveToken] = useState(null);
  const [diagnosis, setDiagnosis] = useState('');
  const [vitals, setVitals] = useState('');
  const [advice, setAdvice] = useState('');
  const [followUpDate, setFollowUpDate] = useState('');
  const [medicines, setMedicines] = useState([{ ...EMPTY_MED }]);
  const [savedRx, setSavedRx] = useState(null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    if (auth?.doctorId) {
      setSelectedDoctorId(String(auth.doctorId));
    } else if (!selectedDoctorId && doctors.length > 0) {
      setSelectedDoctorId(String(doctors[0].id));
    }
  }, [auth?.doctorId, doctors, selectedDoctorId]);

  const loadDoctorQueue = async () => {
    if (!auth?.token || !isDoctorOrAdmin || !selectedDoctorId) return;
    try {
      const list = await api.getDoctorQueue(selectedDoctorId);
      setQueue(list);
      if (!activeToken) {
        const current =
          list.find((t) => t.status === 'IN_CONSULTATION') ||
          list.find((t) => t.status === 'CALLED') ||
          list.find((t) => t.status === 'WAITING') ||
          list[0];
        if (current) selectPatientToken(current);
      }
    } catch (err) {
      setError(err.message);
    }
  };

  useEffect(() => {
    loadDoctorQueue();
  }, [auth?.token, selectedDoctorId, overview]);

  if (!auth?.token || !isDoctorOrAdmin) {
    return (
      <div>
        {auth?.token && !isDoctorOrAdmin && (
          <div className="alert alert-error" style={{ maxWidth: 460, margin: '12px auto' }}>
            Signed in as Receptionist. Sign in with a Doctor account (e.g. <strong>dr.aarav</strong>) to write prescriptions.
            <button className="btn btn-secondary btn-sm" onClick={() => onAuthChange(null)}>
              Switch User
            </button>
          </div>
        )}
        <StaffAuthCard roleLabel="Doctor Consultation" onSuccess={onAuthChange} />
      </div>
    );
  }

  const selectPatientToken = async (token) => {
    setActiveToken(token);
    setError('');
    setNotice('');
    if (token.hasPrescription) {
      try {
        const existing = await api.getPrescriptionByToken(token.id);
        setSavedRx(existing);
        setDiagnosis(existing.diagnosis || '');
        setVitals(existing.vitals || '');
        setAdvice(existing.advice || '');
        setFollowUpDate(existing.followUpDate || '');
        setMedicines(existing.medicines?.length ? existing.medicines : [{ ...EMPTY_MED }]);
        return;
      } catch {
        // fallback to blank form
      }
    }
    setSavedRx(null);
    setDiagnosis('');
    setVitals('BP 120/80 mmHg, Temp 98.6 F, SpO2 98%');
    setAdvice('Stay hydrated, take adequate rest.');
    setFollowUpDate('');
    setMedicines([{ ...EMPTY_MED }]);
  };

  const handleCallNext = async () => {
    if (!selectedDoctorId) return;
    setError('');
    setNotice('');
    try {
      const next = await api.callNextToken(selectedDoctorId);
      setNotice(`Called ${next.tokenNumber} (${next.patientName})`);
      await loadDoctorQueue();
      selectPatientToken(next);
    } catch (err) {
      setError(err.message);
    }
  };

  const handleSavePrescription = async (e) => {
    e.preventDefault();
    if (!activeToken) return;
    setError('');
    setNotice('');
    setSaving(true);
    try {
      const res = await api.savePrescription({
        tokenId: activeToken.id,
        diagnosis,
        vitals,
        medicines: medicines.filter((m) => m.medicineName.trim()),
        advice,
        followUpDate: followUpDate || null,
        markCompleted: true,
      });
      setSavedRx(res);
      setNotice(`Prescription saved & PDF generated for ${activeToken.tokenNumber}!`);
      await loadDoctorQueue();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const addMedRow = () => setMedicines([...medicines, { ...EMPTY_MED }]);
  const removeMedRow = (idx) => setMedicines(medicines.filter((_, i) => i !== idx));
  const updateMed = (idx, field, val) => {
    setMedicines(medicines.map((m, i) => (i === idx ? { ...m, [field]: val } : m)));
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="card" style={{ padding: '14px 20px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
            <Stethoscope size={20} color="#0f766e" />
            <div>
              <strong>Doctor Consultation & Digital Prescription Console</strong>
              <div className="muted">{auth.fullName}</div>
            </div>
            {auth.role === 'ADMIN' && (
              <select
                className="select"
                style={{ width: 'auto' }}
                value={selectedDoctorId}
                onChange={(e) => {
                  setSelectedDoctorId(e.target.value);
                  setActiveToken(null);
                }}
              >
                {doctors.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name}
                  </option>
                ))}
              </select>
            )}
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            <button className="btn btn-primary btn-sm" onClick={handleCallNext}>
              <BellRing size={15} /> Call Next Patient
            </button>
            <button className="btn btn-secondary btn-sm" onClick={() => onAuthChange(null)}>
              <LogOut size={15} /> Sign Out
            </button>
          </div>
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {notice && <div className="alert alert-success">{notice}</div>}

      <div className="grid-2" style={{ gridTemplateColumns: '1fr 1.7fr' }}>
        {/* Doctor Queue List */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">Today's Patient Queue ({queue.length})</h2>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {queue.map((t) => {
              const isSelected = activeToken?.id === t.id;
              return (
                <div
                  key={t.id}
                  onClick={() => selectPatientToken(t)}
                  style={{
                    padding: 12,
                    borderRadius: 12,
                    border: `1.5px solid ${isSelected ? '#0f766e' : 'var(--border)'}`,
                    background: isSelected ? 'var(--teal-light)' : '#ffffff',
                    cursor: 'pointer',
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <strong>
                      {t.tokenNumber} — {t.patientName}
                    </strong>
                    <span className="badge badge-slate">{t.status.replace('_', ' ')}</span>
                  </div>
                  <div className="muted" style={{ fontSize: '0.8rem', marginTop: 4 }}>
                    {t.patientAge ? `${t.patientAge}y` : ''} {t.patientGender || ''} •{' '}
                    {t.symptoms || 'General consultation'}
                  </div>
                  {t.hasPrescription && (
                    <div style={{ marginTop: 6 }}>
                      <span className="badge badge-green">Rx Issued</span>
                    </div>
                  )}
                </div>
              );
            })}
            {queue.length === 0 && (
              <div className="muted" style={{ textAlign: 'center', padding: 24 }}>
                No patients in your queue today.
              </div>
            )}
          </div>
        </section>

        {/* Digital Prescription Editor */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">
              <FileText size={19} color="#0f766e" /> Digital Prescription (PDF)
            </h2>
            {savedRx && (
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={() =>
                  api.downloadPrescriptionPdf(
                    `/doctor/prescriptions/${savedRx.id}/pdf`,
                    `prescription-${activeToken?.tokenNumber || savedRx.id}.pdf`,
                    true
                  )
                }
              >
                <FileDown size={15} /> Download PDF
              </button>
            )}
          </div>

          {activeToken ? (
            <form onSubmit={handleSavePrescription} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              <div
                style={{
                  padding: '10px 14px',
                  borderRadius: 10,
                  background: 'var(--surface-muted)',
                  border: '1px solid var(--border)',
                  display: 'flex',
                  justifyContent: 'space-between',
                  flexWrap: 'wrap',
                  gap: 8,
                }}
              >
                <div>
                  <strong>{activeToken.patientName}</strong> ({activeToken.tokenNumber})
                </div>
                <div className="muted">
                  Complaints: {activeToken.symptoms || 'N/A'}
                </div>
              </div>

              <div className="form-grid">
                <div className="form-group">
                  <label>Vitals</label>
                  <input
                    className="input"
                    value={vitals}
                    onChange={(e) => setVitals(e.target.value)}
                    placeholder="BP, Temp, Pulse, SpO2"
                  />
                </div>
                <div className="form-group">
                  <label>Follow-up Date</label>
                  <input
                    className="input"
                    type="date"
                    value={followUpDate}
                    onChange={(e) => setFollowUpDate(e.target.value)}
                  />
                </div>
                <div className="form-group full">
                  <label>Diagnosis *</label>
                  <input
                    className="input"
                    value={diagnosis}
                    onChange={(e) => setDiagnosis(e.target.value)}
                    placeholder="e.g. Viral Upper Respiratory Tract Infection"
                    required
                  />
                </div>
              </div>

              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                  <label style={{ fontSize: '0.84rem', fontWeight: 700, color: 'var(--text-muted)' }}>
                    Rx Medications
                  </label>
                  <button type="button" className="btn btn-secondary btn-sm" onClick={addMedRow}>
                    <Plus size={14} /> Add Medicine
                  </button>
                </div>

                <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                  {medicines.map((med, idx) => (
                    <div
                      key={idx}
                      style={{
                        display: 'grid',
                        gridTemplateColumns: '1.5fr 0.9fr 0.9fr 0.9fr 1.2fr auto',
                        gap: 6,
                        alignItems: 'center',
                      }}
                    >
                      <input
                        className="input"
                        placeholder="Medicine (e.g. Paracetamol)"
                        value={med.medicineName}
                        onChange={(e) => updateMed(idx, 'medicineName', e.target.value)}
                      />
                      <input
                        className="input"
                        placeholder="500 mg"
                        value={med.dosage}
                        onChange={(e) => updateMed(idx, 'dosage', e.target.value)}
                      />
                      <input
                        className="input"
                        placeholder="1-0-1"
                        value={med.frequency}
                        onChange={(e) => updateMed(idx, 'frequency', e.target.value)}
                      />
                      <input
                        className="input"
                        placeholder="5 days"
                        value={med.duration}
                        onChange={(e) => updateMed(idx, 'duration', e.target.value)}
                      />
                      <input
                        className="input"
                        placeholder="After food"
                        value={med.instructions}
                        onChange={(e) => updateMed(idx, 'instructions', e.target.value)}
                      />
                      <button
                        type="button"
                        className="btn btn-danger btn-sm"
                        onClick={() => removeMedRow(idx)}
                        disabled={medicines.length === 1}
                      >
                        <Trash2 size={14} />
                      </button>
                    </div>
                  ))}
                </div>
              </div>

              <div className="form-group">
                <label>Clinical Advice</label>
                <textarea
                  className="textarea"
                  rows={2}
                  value={advice}
                  onChange={(e) => setAdvice(e.target.value)}
                  placeholder="Dietary/lifestyle instructions & warning signs..."
                />
              </div>

              <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                <button className="btn btn-primary" type="submit" disabled={saving}>
                  <FileText size={17} /> {saving ? 'Generating PDF...' : 'Save Prescription & Complete Visit'}
                </button>
              </div>
            </form>
          ) : (
            <div className="muted" style={{ textAlign: 'center', padding: 36 }}>
              Select a patient from the queue on the left to start consultation and generate a digital prescription PDF.
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
