import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { FolderKanban, FileImage, FolderOpen, Clock, RefreshCw, Plus, ScanSearch, FileText } from 'lucide-react';
import { api } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function DashboardPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const [stats, setStats] = useState({
    userName: user?.full_name || 'Officer',
    totalCases: 0,
    evidenceItems: 0,
    openCases: 0,
    pendingTasks: 0,
  });

  const loadDashboard = async () => {
    setLoading(true);
    try {
      const res = await api.getDashboard(0);
      if (res.success && res.dashboard) {
        setStats({
          userName: user?.full_name || res.user_name || 'All Users',
          totalCases: res.dashboard.total_cases ?? 0,
          evidenceItems: res.dashboard.evidence_items ?? 0,
          openCases: res.dashboard.open_cases ?? 0,
          pendingTasks: res.dashboard.pending_tasks ?? 0,
        });
      }
    } catch (err) {
      showToast('Failed to load dashboard: ' + err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  const cards = [
    { label: 'Total Cases', value: stats.totalCases, icon: FolderKanban, color: '#2563EB', bg: '#DBEAFE' },
    { label: 'Evidence Items', value: stats.evidenceItems, icon: FileImage, color: '#9333EA', bg: '#F3E8FF' },
    { label: 'Open Cases', value: stats.openCases, icon: FolderOpen, color: '#16A34A', bg: '#DCFCE7' },
    { label: 'Pending Tasks', value: stats.pendingTasks, icon: Clock, color: '#D97706', bg: '#FEF3C7' },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h1 className="cs-page-title">Welcome back, {stats.userName}</h1>
          <p className="cs-page-subtitle">Here&apos;s an overview of your investigations</p>
        </div>
        <button type="button" className="cs-btn cs-btn-outlined" onClick={loadDashboard} disabled={loading}>
          <RefreshCw size={16} />
          {loading ? 'Refreshing...' : 'Refresh'}
        </button>
      </div>

      <div className="cs-grid-4" style={{ marginBottom: 22 }}>
        {cards.map((c) => {
          const Icon = c.icon;
          return (
            <div key={c.label} className="cs-card" style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
              <div style={{ width: 48, height: 48, borderRadius: 12, background: c.bg, display: 'flex', alignItems: 'center', justifyContent: 'center', color: c.color }}>
                <Icon size={24} />
              </div>
              <div>
                <div style={{ fontSize: 13, color: 'var(--cs-text-muted)' }}>{c.label}</div>
                <div style={{ fontSize: 24, fontWeight: 700, color: 'var(--cs-text)' }}>{c.value}</div>
              </div>
            </div>
          );
        })}
      </div>

      <div className="cs-card">
        <h2 style={{ fontSize: 17, fontWeight: 700, marginBottom: 14 }}>Quick Actions</h2>
        <div className="cs-grid-4">
          <button type="button" className="cs-btn cs-btn-primary" onClick={() => navigate('/cases')}>
            <Plus size={18} /> Manage Cases
          </button>
          <button type="button" className="cs-btn cs-btn-navy" onClick={() => navigate('/evidence')}>
            <FileImage size={18} /> Upload Evidence
          </button>
          <button type="button" className="cs-btn cs-btn-outlined" onClick={() => navigate('/forensics')}>
            <ScanSearch size={18} /> Forensics Lab
          </button>
          <button type="button" className="cs-btn cs-btn-outlined" onClick={() => navigate('/reports')}>
            <FileText size={18} /> Generate Report
          </button>
        </div>
      </div>
    </div>
  );
}
