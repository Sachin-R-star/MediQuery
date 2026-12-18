import React, { useEffect, useState } from 'react';
import { Activity, ClipboardList, Monitor, Stethoscope, User } from 'lucide-react';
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
  const [auth, setAuth] = useState(() => getStoredAuth());

  useEffect(() => {
    api.getClinicOverview().then(setOverview).catch(() => {});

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

    return () => sse.close();
  }, []);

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
    </div>
  );
}
