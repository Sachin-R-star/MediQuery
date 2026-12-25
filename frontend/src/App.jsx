import React, { useEffect, useState } from 'react';
import { Activity, ClipboardList, Loader2, Monitor, Stethoscope, User, X } from 'lucide-react';
import { api, API_BASE, getStoredAuth, setStoredAuth } from './api/client';
import PatientPortal from './components/PatientPortal';
import WaitingBoard from './components/WaitingBoard';
import ReceptionDashboard from './components/ReceptionDashboard';
import DoctorConsole from './components/DoctorConsole';

const TABS = [
  { id: 'patient', label: 'Patient Booking & Tracker', icon: User },
  { id: 'board', label: 'TV Waiting Board', icon: Monitor },
  { id: 'reception', label: 'Reception Desk', icon: ClipboardList },
  { id: 'doctor', label: 'Doctor & Rx PDF', icon: Stethoscope },
];

export default function App() {
  const [activeTab, setActiveTab] = useState('patient');
  const [overview, setOverview] = useState(null);
  const [liveConnected, setLiveConnected] = useState(false);
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const [warmupDismissed, setWarmupDismissed] = useState(false);
  const [auth, setAuth] = useState(() => getStoredAuth());

  useEffect(() => {
    let cancelled = false;
    let retryTimer = null;

    const loadOverview = async () => {
      try {
        const data = await api.getClinicOverview();
        if (!cancelled) {
          setOverview(data);
        }
      } catch {
        if (!cancelled) {
          retryTimer = setTimeout(loadOverview, 4000);
        }
      }
    };

    loadOverview();

    const sse = new EventSource(`${API_BASE}/queue/stream`);
    sse.addEventListener('queue-update', (event) => {
      try {
        const data = JSON.parse(event.data);
        setOverview(data);
        setLiveConnected(true);
      } catch {
        // ignore parse errors
      }
    });
    sse.onopen = () => setLiveConnected(true);
    sse.onerror = () => setLiveConnected(false);

    return () => {
      cancelled = true;
      if (retryTimer) clearTimeout(retryTimer);
      sse.close();
    };
  }, []);

  useEffect(() => {
    if (overview !== null) return undefined;
    const interval = setInterval(() => {
      setElapsedSeconds((prev) => prev + 1);
    }, 1000);
    return () => clearInterval(interval);
  }, [overview]);

  const handleAuthChange = (nextAuth) => {
    setStoredAuth(nextAuth);
    setAuth(nextAuth);
  };

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-inner">
          <div className="brand">
            <div className="brand-icon">
              <Activity size={22} />
            </div>
            <div>
              <h1>{overview?.clinicName || 'MediQueue'}</h1>
              <p>{overview?.tagline || 'Local Clinic Live Token & Queue Manager'}</p>
            </div>
          </div>

          <nav className="nav-tabs">
            {TABS.map((tab) => {
              const Icon = tab.icon;
              return (
                <button
                  key={tab.id}
                  className={`nav-tab ${activeTab === tab.id ? 'active' : ''}`}
                  onClick={() => setActiveTab(tab.id)}
                >
                  <Icon size={16} />
                  {tab.label}
                </button>
              );
            })}
          </nav>

          <div className={`live-pill ${liveConnected ? '' : 'offline'}`}>
            <span className="pulse-dot" />
            {liveConnected ? 'Live Sync Active' : 'Connecting...'}
          </div>
        </div>
      </header>

      {overview === null && !warmupDismissed && (
        <div className="warmup-banner" role="status" aria-live="polite">
          <div className="warmup-banner-inner">
            <div className="warmup-banner-left">
              <Loader2 size={20} className="spin-icon" />
              <div>
                <strong>Starting full application &amp; database (takes ~40–50 seconds)...</strong>
                <div className="warmup-subtext">
                  Hosted on Render&apos;s free tier — the backend server and database wake up on the first visit and will load automatically.
                </div>
              </div>
            </div>
            <div className="warmup-banner-right">
              <span className="badge badge-amber">Wait: {elapsedSeconds}s</span>
              <button
                type="button"
                className="warmup-close"
                aria-label="Dismiss startup notice"
                onClick={() => setWarmupDismissed(true)}
              >
                <X size={16} />
              </button>
            </div>
          </div>
        </div>
      )}

      <main className="container">
        {activeTab === 'patient' && <PatientPortal overview={overview} />}
        {activeTab === 'board' && <WaitingBoard overview={overview} />}
        {activeTab === 'reception' && (
          <ReceptionDashboard overview={overview} auth={auth} onAuthChange={handleAuthChange} />
        )}
        {activeTab === 'doctor' && (
          <DoctorConsole overview={overview} auth={auth} onAuthChange={handleAuthChange} />
        )}
      </main>

      <footer className="app-footer">
        <div className="app-footer-inner">
          <div>
            <strong>{overview?.clinicName || 'MediQueue Care Clinic'}</strong>
            {overview?.clinicAddress ? ` • ${overview.clinicAddress}` : ''}
            {overview?.clinicPhone ? ` • ${overview.clinicPhone}` : ''}
          </div>
          <div>Java Spring Boot + React • Live Token &amp; Digital Prescription System</div>
        </div>
      </footer>
    </div>
  );
}
