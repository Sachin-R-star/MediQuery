import React from 'react';
import { Monitor, Volume2 } from 'lucide-react';
import { getDoctorAvatar } from '../utils/doctorAvatars';

export default function WaitingBoard({ overview }) {
  const doctors = overview?.doctors || [];

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="card" style={{ background: '#0f172a', color: '#f8fafc', borderColor: '#1e293b' }}>
        <div className="card-header" style={{ marginBottom: 0 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <Monitor size={24} color="#2dd4bf" />
            <div>
              <h2 style={{ margin: 0, fontSize: '1.25rem' }}>
                {overview?.clinicName || 'MediQueue Clinic'} — Live Waiting Room Display
              </h2>
              <p style={{ margin: 0, fontSize: '0.84rem', color: '#94a3b8' }}>
                Auto-syncing live OPD queue status across all consultation rooms
              </p>
            </div>
          </div>
          <span className="badge badge-teal">
            <Volume2 size={14} /> Live Board
          </span>
        </div>
      </div>

      <div className="grid-3">
        {doctors.map((doc) => (
          <div key={doc.id} className="board-card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span className="badge badge-teal">{doc.roomNumber}</span>
              <span className={`badge ${doc.available ? 'badge-green' : 'badge-red'}`}>
                {doc.available ? 'OPD Open' : 'On Break'}
              </span>
            </div>

            <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginTop: 12 }}>
              <img src={getDoctorAvatar(doc)} alt={doc.name} className="doc-avatar-sm" />
              <div>
                <h3 style={{ margin: '0 0 2px', fontSize: '1.12rem' }}>{doc.name}</h3>
                <p style={{ margin: 0, color: '#94a3b8', fontSize: '0.84rem' }}>{doc.specialization}</p>
              </div>
            </div>

            <div className="board-serving">
              <div style={{ fontSize: '0.75rem', textTransform: 'uppercase', letterSpacing: '0.08em', opacity: 0.9 }}>
                Now Serving
              </div>
              <div className="board-token-huge">{doc.currentTokenNumber || '—'}</div>
              <div style={{ fontSize: '0.9rem', opacity: 0.95 }}>
                {doc.currentPatientName || 'Ready for next patient'}
              </div>
            </div>

            <div style={{ fontSize: '0.8rem', color: '#94a3b8', marginBottom: 8, fontWeight: 600 }}>
              UP NEXT ({doc.waitingCount} WAITING)
            </div>

            {doc.nextTokens?.length ? (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                {doc.nextTokens.map((t, i) => (
                  <div
                    key={t.tokenNumber}
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      padding: '8px 12px',
                      borderRadius: 10,
                      background: '#1e293b',
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                      <span style={{ color: '#2dd4bf', fontWeight: 800 }}>{t.tokenNumber}</span>
                      <span style={{ fontSize: '0.88rem' }}>{t.patientName}</span>
                    </div>
                    <div style={{ display: 'flex', gap: 6 }}>
                      {t.priority === 'URGENT' && <span className="badge badge-red">URGENT</span>}
                      <span className="badge badge-slate">~{(i + 1) * doc.avgConsultMinutes}m</span>
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <div style={{ color: '#64748b', fontSize: '0.88rem', padding: '10px 0' }}>
                No patients currently waiting.
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
