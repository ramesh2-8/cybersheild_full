import { useEffect, useState } from 'react';
import { Plus, Search, FolderKanban } from 'lucide-react';
import { api } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function CasesPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [cases, setCases] = useState([]);
  const [statusFilter, setStatusFilter] = useState('all');
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);

  const [showCreate, setShowCreate] = useState(false);
  const [newCase, setNewCase] = useState({
    case_title: '',
    suspect_name: '',
    victim_name: '',
    priority: 'Medium',
    description: '',
  });

  const [selectedCase, setSelectedCase] = useState(null);
  const [detailStatus, setDetailStatus] = useState('open');

  const fetchCases = async () => {
    setLoading(true);
    try {
      const uid = user?.id || 1;
      let res = await api.getCases(uid, statusFilter, search);
      if ((!res.cases || res.cases.length === 0) && uid !== 1) {
        res = await api.getCases(1, statusFilter, search);
      }
      setCases(res.cases || []);
    } catch (err) {
      showToast('Failed to load cases: ' + err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchCases();
  }, [statusFilter]);

  const handleCreateCase = async (e) => {
    e.preventDefault();
    if (!newCase.case_title.trim() || !newCase.description.trim()) {
      showToast('Case Title and Description are required');
      return;
    }
    try {
      const res = await api.createCase({
        user_id: user?.id || 1,
        ...newCase,
      });
      showToast(res.message || 'Case created');
      if (res.success) {
        setShowCreate(false);
        setNewCase({ case_title: '', suspect_name: '', victim_name: '', priority: 'Medium', description: '' });
        fetchCases();
      }
    } catch (err) {
      showToast('Error creating case: ' + err.message);
    }
  };

  const openCaseDetail = async (c) => {
    try {
      const res = await api.getCaseDetail(c.id);
      const detail = res.success && res.case ? res.case : c;
      setSelectedCase(detail);
      setDetailStatus((detail.status || 'open').toLowerCase());
    } catch {
      setSelectedCase(c);
      setDetailStatus((c.status || 'open').toLowerCase());
    }
  };

  const handleUpdateStatus = async () => {
    if (!selectedCase) return;
    try {
      const res = await api.updateCaseStatus(selectedCase.id, detailStatus);
      showToast(res.message || 'Status updated');
      if (res.success) {
        setSelectedCase(null);
        fetchCases();
      }
    } catch (err) {
      showToast('Error updating status: ' + err.message);
    }
  };

  const statusBadgeClass = (s) => {
    const val = (s || '').toLowerCase();
    if (val === 'closed') return 'cs-badge cs-badge-success';
    if (val === 'pending') return 'cs-badge cs-badge-warning';
    return 'cs-badge cs-badge-navy';
  };

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12, marginBottom: 16 }}>
        <div>
          <h1 className="cs-page-title">Case Management</h1>
          <p className="cs-page-subtitle">Track, filter, and manage active cybercrime investigations</p>
        </div>
        <button type="button" className="cs-btn cs-btn-primary" onClick={() => setShowCreate(true)}>
          <Plus size={18} /> Create New Case
        </button>
      </div>

      <div className="cs-card" style={{ marginBottom: 16, display: 'flex', gap: 12, flexWrap: 'wrap' }}>
        <div style={{ flex: 1, minWidth: 220, display: 'flex', gap: 8 }}>
          <input
            type="text"
            className="cs-input"
            placeholder="Search cases by title..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && fetchCases()}
          />
          <button type="button" className="cs-btn cs-btn-navy" onClick={fetchCases}>
            <Search size={16} />
          </button>
        </div>

        <select
          className="cs-select"
          style={{ width: 170 }}
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
        >
          <option value="all">All Status</option>
          <option value="open">Open</option>
          <option value="pending">Pending</option>
          <option value="closed">Closed</option>
        </select>
      </div>

      {loading ? (
        <div className="cs-empty">Loading cases...</div>
      ) : cases.length === 0 ? (
        <div className="cs-empty">
          <FolderKanban size={36} style={{ marginBottom: 8, opacity: 0.5 }} />
          <div>No cases found. Click &quot;Create New Case&quot; to get started.</div>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {cases.map((c) => (
            <div
              key={c.id}
              className="cs-card"
              onClick={() => openCaseDetail(c)}
              style={{ cursor: 'pointer', display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}
            >
              <div>
                <div style={{ fontSize: 16, fontWeight: 700 }}>
                  #{c.id} — {c.case_title}
                </div>
                <div style={{ fontSize: 12, color: 'var(--cs-text-muted)', marginTop: 4 }}>
                  Created: {c.created_at || 'N/A'}
                </div>
              </div>
              <span className={statusBadgeClass(c.status)}>{c.status || 'Open'}</span>
            </div>
          ))}
        </div>
      )}

      {showCreate && (
        <div className="cs-modal-backdrop" onClick={() => setShowCreate(false)}>
          <div className="cs-modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ fontSize: 18, fontWeight: 700, marginBottom: 14 }}>Create New Case</h2>
            <form onSubmit={handleCreateCase}>
              <div className="cs-field">
                <label className="cs-label">Case Title *</label>
                <input
                  className="cs-input"
                  value={newCase.case_title}
                  onChange={(e) => setNewCase({ ...newCase, case_title: e.target.value })}
                />
              </div>
              <div className="cs-grid-2">
                <div className="cs-field">
                  <label className="cs-label">Suspect Name</label>
                  <input
                    className="cs-input"
                    value={newCase.suspect_name}
                    onChange={(e) => setNewCase({ ...newCase, suspect_name: e.target.value })}
                  />
                </div>
                <div className="cs-field">
                  <label className="cs-label">Victim Name</label>
                  <input
                    className="cs-input"
                    value={newCase.victim_name}
                    onChange={(e) => setNewCase({ ...newCase, victim_name: e.target.value })}
                  />
                </div>
              </div>
              <div className="cs-field">
                <label className="cs-label">Priority *</label>
                <select
                  className="cs-select"
                  value={newCase.priority}
                  onChange={(e) => setNewCase({ ...newCase, priority: e.target.value })}
                >
                  <option value="Low">Low</option>
                  <option value="Medium">Medium</option>
                  <option value="High">High</option>
                </select>
              </div>
              <div className="cs-field">
                <label className="cs-label">Description *</label>
                <textarea
                  className="cs-textarea"
                  rows={3}
                  value={newCase.description}
                  onChange={(e) => setNewCase({ ...newCase, description: e.target.value })}
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="cs-btn cs-btn-outlined" onClick={() => setShowCreate(false)}>
                  Cancel
                </button>
                <button type="submit" className="cs-btn cs-btn-primary">
                  Create Case
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {selectedCase && (
        <div className="cs-modal-backdrop" onClick={() => setSelectedCase(null)}>
          <div className="cs-modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ fontSize: 18, fontWeight: 700, marginBottom: 10 }}>
              Case #{selectedCase.id}: {selectedCase.case_title}
            </h2>
            <p style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginBottom: 12 }}>
              Created: {selectedCase.created_at || 'N/A'}
            </p>
            <div style={{ fontSize: 14, display: 'flex', flexDirection: 'column', gap: 6, marginBottom: 16 }}>
              <div><strong>Suspect:</strong> {selectedCase.suspect_name || 'N/A'}</div>
              <div><strong>Victim:</strong> {selectedCase.victim_name || 'N/A'}</div>
              <div><strong>Priority:</strong> {selectedCase.priority || 'N/A'}</div>
              <div><strong>Description:</strong> {selectedCase.description || 'N/A'}</div>
            </div>
            <div className="cs-field">
              <label className="cs-label">Update Status</label>
              <select className="cs-select" value={detailStatus} onChange={(e) => setDetailStatus(e.target.value)}>
                <option value="open">Open</option>
                <option value="pending">Pending</option>
                <option value="closed">Closed</option>
              </select>
            </div>
            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
              <button type="button" className="cs-btn cs-btn-outlined" onClick={() => setSelectedCase(null)}>
                Close
              </button>
              <button type="button" className="cs-btn cs-btn-primary" onClick={handleUpdateStatus}>
                Update Status
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
