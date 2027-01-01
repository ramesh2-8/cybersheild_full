import { useEffect, useState } from 'react';
import { Upload, Search, FileImage } from 'lucide-react';
import { api } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function EvidencePage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [cases, setCases] = useState([]);
  const [selectedCaseId, setSelectedCaseId] = useState('');
  const [evidenceList, setEvidenceList] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(false);

  const [showUpload, setShowUpload] = useState(false);
  const [uploadCaseId, setUploadCaseId] = useState('');
  const [evidenceName, setEvidenceName] = useState('');
  const [evidenceType, setEvidenceType] = useState('Image');
  const [description, setDescription] = useState('');
  const [file, setFile] = useState(null);

  const [detailItem, setDetailItem] = useState(null);

  useEffect(() => {
    const loadCases = async () => {
      try {
        const uid = user?.id || 1;
        let res = await api.getCases(uid, 'all', '');
        if ((!res.cases || res.cases.length === 0) && uid !== 1) {
          res = await api.getCases(1, 'all', '');
        }
        const list = res.cases || [];
        setCases(list);
        if (list.length > 0) {
          setSelectedCaseId(String(list[0].id));
          setUploadCaseId(String(list[0].id));
        }
      } catch (err) {
        showToast('Failed to load cases: ' + err.message);
      }
    };
    loadCases();
  }, []);

  const fetchEvidence = async () => {
    if (!selectedCaseId) return;
    setLoading(true);
    try {
      const res = await api.getEvidence(selectedCaseId, search);
      setEvidenceList(res.evidence || []);
    } catch (err) {
      showToast('Failed to load evidence: ' + err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (selectedCaseId) fetchEvidence();
  }, [selectedCaseId]);

  const handleUpload = async (e) => {
    e.preventDefault();
    if (!uploadCaseId || !evidenceName.trim() || !file) {
      showToast('Case, evidence name, and file are required');
      return;
    }
    const fd = new FormData();
    fd.append('user_id', String(user?.id || 1));
    fd.append('case_id', uploadCaseId);
    fd.append('evidence_name', evidenceName.trim());
    fd.append('evidence_type', evidenceType);
    fd.append('description', description.trim());
    fd.append('file', file);

    try {
      const res = await api.uploadEvidence(fd);
      showToast(res.message || 'Evidence uploaded');
      if (res.success) {
        setShowUpload(false);
        setEvidenceName('');
        setDescription('');
        setFile(null);
        setSelectedCaseId(uploadCaseId);
        fetchEvidence();
      }
    } catch (err) {
      showToast('Upload failed: ' + err.message);
    }
  };

  const resolveFileUrl = (path) => {
    if (!path) return '';
    if (path.startsWith('http')) return path;
    return `/api/${path}`;
  };

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12, marginBottom: 16 }}>
        <div>
          <h1 className="cs-page-title">Evidence Management</h1>
          <p className="cs-page-subtitle">Upload, inspect, and organize digital evidence per case</p>
        </div>
        <button type="button" className="cs-btn cs-btn-primary" onClick={() => setShowUpload(true)}>
          <Upload size={18} /> Upload Evidence
        </button>
      </div>

      <div className="cs-card" style={{ marginBottom: 16, display: 'flex', gap: 12, flexWrap: 'wrap' }}>
        <select
          className="cs-select"
          style={{ minWidth: 220, flex: 1 }}
          value={selectedCaseId}
          onChange={(e) => setSelectedCaseId(e.target.value)}
        >
          {cases.length === 0 && <option value="">No cases available</option>}
          {cases.map((c) => (
            <option key={c.id} value={c.id}>
              Case #{c.id} - {c.case_title}
            </option>
          ))}
        </select>

        <div style={{ flex: 1, minWidth: 220, display: 'flex', gap: 8 }}>
          <input
            type="text"
            className="cs-input"
            placeholder="Search evidence..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && fetchEvidence()}
          />
          <button type="button" className="cs-btn cs-btn-navy" onClick={fetchEvidence}>
            <Search size={16} />
          </button>
        </div>
      </div>

      {loading ? (
        <div className="cs-empty">Loading evidence...</div>
      ) : evidenceList.length === 0 ? (
        <div className="cs-empty">
          <FileImage size={36} style={{ marginBottom: 8, opacity: 0.5 }} />
          <div>No evidence items found for this case.</div>
        </div>
      ) : (
        <div className="cs-grid-2">
          {evidenceList.map((ev) => (
            <div
              key={ev.id}
              className="cs-card"
              onClick={() => setDetailItem(ev)}
              style={{ cursor: 'pointer', display: 'flex', gap: 14, alignItems: 'center' }}
            >
              {ev.file_path ? (
                <img
                  src={resolveFileUrl(ev.file_path)}
                  alt={ev.evidence_name}
                  style={{ width: 68, height: 68, borderRadius: 10, objectFit: 'cover', background: '#E2E8F0' }}
                />
              ) : (
                <div style={{ width: 68, height: 68, borderRadius: 10, background: '#E0E7FF', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'var(--cs-primary)' }}>
                  <FileImage size={28} />
                </div>
              )}
              <div style={{ flex: 1, minWidth: 0 }}>
                <div style={{ fontWeight: 700, fontSize: 15 }}>{ev.evidence_name}</div>
                <div style={{ fontSize: 12, color: 'var(--cs-text-muted)', marginTop: 2 }}>
                  {ev.evidence_type} • {ev.uploaded_at || 'N/A'}
                </div>
                {ev.description && (
                  <div style={{ fontSize: 13, marginTop: 4, color: 'var(--cs-text)' }}>{ev.description}</div>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {showUpload && (
        <div className="cs-modal-backdrop" onClick={() => setShowUpload(false)}>
          <div className="cs-modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ fontSize: 18, fontWeight: 700, marginBottom: 14 }}>Upload Evidence</h2>
            <form onSubmit={handleUpload}>
              <div className="cs-field">
                <label className="cs-label">Select Case *</label>
                <select className="cs-select" value={uploadCaseId} onChange={(e) => setUploadCaseId(e.target.value)}>
                  {cases.map((c) => (
                    <option key={c.id} value={c.id}>
                      Case #{c.id} - {c.case_title}
                    </option>
                  ))}
                </select>
              </div>
              <div className="cs-field">
                <label className="cs-label">Evidence Name *</label>
                <input className="cs-input" value={evidenceName} onChange={(e) => setEvidenceName(e.target.value)} />
              </div>
              <div className="cs-field">
                <label className="cs-label">Type</label>
                <select className="cs-select" value={evidenceType} onChange={(e) => setEvidenceType(e.target.value)}>
                  <option value="Image">Image</option>
                  <option value="Document">Document</option>
                  <option value="Video">Video</option>
                  <option value="Audio">Audio</option>
                </select>
              </div>
              <div className="cs-field">
                <label className="cs-label">Description</label>
                <textarea className="cs-textarea" rows={2} value={description} onChange={(e) => setDescription(e.target.value)} />
              </div>
              <div className="cs-field">
                <label className="cs-label">File *</label>
                <input type="file" accept="image/*" onChange={(e) => setFile(e.target.files?.[0] || null)} />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="cs-btn cs-btn-outlined" onClick={() => setShowUpload(false)}>Cancel</button>
                <button type="submit" className="cs-btn cs-btn-primary">Upload</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {detailItem && (
        <div className="cs-modal-backdrop" onClick={() => setDetailItem(null)}>
          <div className="cs-modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ fontSize: 18, fontWeight: 700, marginBottom: 10 }}>{detailItem.evidence_name}</h2>
            <p style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginBottom: 12 }}>
              {detailItem.evidence_type} • Uploaded {detailItem.uploaded_at || 'N/A'}
            </p>
            {detailItem.file_path && (
              <img
                src={resolveFileUrl(detailItem.file_path)}
                alt={detailItem.evidence_name}
                style={{ width: '100%', maxHeight: 320, objectFit: 'contain', borderRadius: 10, background: '#F1F5F9', marginBottom: 12 }}
              />
            )}
            <p style={{ fontSize: 14, marginBottom: 16 }}>{detailItem.description || 'No description provided.'}</p>
            <div style={{ textAlign: 'right' }}>
              <button type="button" className="cs-btn cs-btn-outlined" onClick={() => setDetailItem(null)}>Close</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
