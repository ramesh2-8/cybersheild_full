import { useEffect, useState } from 'react';
import { jsPDF } from 'jspdf';
import { Eye, Download } from 'lucide-react';
import { api } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function ReportsPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [cases, setCases] = useState([]);
  const [effectiveUserId, setEffectiveUserId] = useState(user?.id || 1);
  const [selectedCaseId, setSelectedCaseId] = useState('');
  const [caseDetail, setCaseDetail] = useState(null);
  const [evidence, setEvidence] = useState([]);
  const [selectedEvidenceIds, setSelectedEvidenceIds] = useState(new Set());
  const [loading, setLoading] = useState(false);
  const [previewUrl, setPreviewUrl] = useState('');

  useEffect(() => {
    const loadCases = async () => {
      setLoading(true);
      try {
        const uid = user?.id || 1;
        let res = await api.getCases(uid, 'all', '');
        let usedUid = uid;
        if ((!res.cases || res.cases.length === 0) && uid !== 1) {
          res = await api.getCases(1, 'all', '');
          usedUid = 1;
        }
        setEffectiveUserId(usedUid);
        setCases(res.cases || []);
      } catch (err) {
        showToast('Failed to load cases: ' + err.message);
      } finally {
        setLoading(false);
      }
    };
    loadCases();
  }, []);

  const handleSelectCase = async (cid) => {
    setSelectedCaseId(cid);
    if (!cid) {
      setCaseDetail(null);
      setEvidence([]);
      return;
    }
    setLoading(true);
    try {
      const res = await api.generateReport(effectiveUserId, Number(cid));
      if (res.success && res.report) {
        const c = res.report.case || cases.find((item) => String(item.id) === String(cid));
        const ev = res.report.evidence || [];
        setCaseDetail(c);
        setEvidence(ev);
        setSelectedEvidenceIds(new Set(ev.map((e) => e.id)));
      } else {
        const c = cases.find((item) => String(item.id) === String(cid));
        setCaseDetail(c || null);
        setEvidence([]);
        setSelectedEvidenceIds(new Set());
      }
    } catch (err) {
      showToast('Failed to load case report data: ' + err.message);
    } finally {
      setLoading(false);
    }
  };

  const toggleEvidence = (id) => {
    setSelectedEvidenceIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const buildPdf = () => {
    const doc = new jsPDF();
    doc.setFillColor(30, 58, 138);
    doc.rect(0, 0, 210, 28, 'F');
    doc.setTextColor(255, 255, 255);
    doc.setFontSize(14);
    doc.text('Cyber Shield Investigation Platform - Case Report', 14, 14);
    doc.setFontSize(9);
    doc.text(`Generated: ${new Date().toLocaleString()}`, 14, 22);

    doc.setTextColor(30, 41, 59);
    let y = 40;
    doc.setFontSize(12);
    doc.text('CASE DETAILS', 14, y);
    y += 8;
    doc.setFontSize(10);
    doc.text(`Case ID: #${caseDetail?.id ?? ''}`, 14, y); y += 6;
    doc.text(`Title: ${caseDetail?.case_title || 'N/A'}`, 14, y); y += 6;
    doc.text(`Status: ${caseDetail?.status || 'Open'}`, 14, y); y += 6;
    doc.text(`Assigned Officer: ${user?.full_name || user?.email || 'Officer'}`, 14, y); y += 6;
    doc.text(`Date: ${caseDetail?.created_at || 'N/A'}`, 14, y); y += 10;

    const chosen = evidence.filter((e) => selectedEvidenceIds.has(e.id));
    doc.setFontSize(12);
    doc.text(`EVIDENCE LIST (${chosen.length})`, 14, y);
    y += 8;
    doc.setFontSize(10);

    if (chosen.length === 0) {
      doc.text('No evidence items selected for this case.', 14, y);
    } else {
      chosen.forEach((ev) => {
        if (y > 270) {
          doc.addPage();
          y = 20;
        }
        doc.text(`#${ev.id} - ${ev.evidence_name} (${ev.evidence_type})`, 14, y);
        y += 5;
        doc.text(`Uploaded: ${ev.uploaded_at || 'N/A'}`, 18, y);
        y += 5;
        if (ev.description) {
          doc.text(`Description: ${ev.description}`, 18, y);
          y += 5;
        }
        y += 4;
      });
    }
    return doc;
  };

  const handlePreview = () => {
    if (!caseDetail) {
      showToast('Please select a case first');
      return;
    }
    const doc = buildPdf();
    const blobUrl = doc.output('bloburl');
    setPreviewUrl(blobUrl);
  };

  const handleDownload = () => {
    if (!caseDetail) {
      showToast('Please select a case first');
      return;
    }
    const doc = buildPdf();
    const filename = `Case_${caseDetail.id}_Report.pdf`;
    doc.save(filename);
    showToast(`Downloaded ${filename}`);
  };

  return (
    <div>
      <h1 className="cs-page-title">Report Generator</h1>
      <p className="cs-page-subtitle">Select a specific case to preview or download its forensic PDF report</p>

      <div className="cs-card" style={{ marginBottom: 16 }}>
        <div className="cs-field" style={{ marginBottom: 6 }}>
          <label className="cs-label">Select Case</label>
          <select className="cs-select" value={selectedCaseId} onChange={(e) => handleSelectCase(e.target.value)}>
            <option value="">Select a case...</option>
            {cases.map((c) => (
              <option key={c.id} value={c.id}>
                Case #{c.id} - {c.case_title}
              </option>
            ))}
          </select>
        </div>
        {!caseDetail && (
          <p style={{ fontSize: 12, color: 'var(--cs-text-muted)' }}>
            Please select a case first to preview or download its report.
          </p>
        )}
      </div>

      {loading && <div className="cs-empty" style={{ marginBottom: 16 }}>Loading case details...</div>}

      {caseDetail && (
        <div className="cs-card" style={{ marginBottom: 16 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
            <h2 style={{ fontSize: 17, fontWeight: 700 }}>
              Case #{caseDetail.id}: {caseDetail.case_title}
            </h2>
            <span className="cs-badge cs-badge-navy">{caseDetail.status || 'Open'}</span>
          </div>
          <div style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginBottom: 4 }}>
            Date: {caseDetail.created_at || 'N/A'}
          </div>
          <div style={{ fontSize: 13, fontWeight: 700, color: 'var(--cs-primary)', marginBottom: 12 }}>
            Attached Evidence Items: {evidence.length}
          </div>

          {evidence.length > 0 && (
            <div style={{ borderTop: '1px solid var(--cs-border)', paddingTop: 12 }}>
              <div style={{ fontSize: 13, fontWeight: 700, marginBottom: 8 }}>Include Evidence Items:</div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                {evidence.map((ev) => (
                  <label key={ev.id} style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13, cursor: 'pointer' }}>
                    <input
                      type="checkbox"
                      checked={selectedEvidenceIds.has(ev.id)}
                      onChange={() => toggleEvidence(ev.id)}
                    />
                    <span>#{ev.id} - {ev.evidence_name} ({ev.evidence_type})</span>
                  </label>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      <div className="cs-grid-2">
        <button type="button" className="cs-btn cs-btn-outlined" disabled={!caseDetail} onClick={handlePreview}>
          <Eye size={18} /> View / Preview PDF
        </button>
        <button type="button" className="cs-btn cs-btn-primary" disabled={!caseDetail} onClick={handleDownload}>
          <Download size={18} /> Download / Share PDF
        </button>
      </div>

      {previewUrl && (
        <div className="cs-modal-backdrop" onClick={() => setPreviewUrl('')}>
          <div className="cs-modal" style={{ maxWidth: 820 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
              <h2 style={{ fontSize: 17, fontWeight: 700 }}>Case_{caseDetail?.id}_Report.pdf</h2>
              <button type="button" className="cs-btn cs-btn-text" onClick={() => setPreviewUrl('')}>Close</button>
            </div>
            <iframe src={previewUrl} title="PDF Preview" style={{ width: '100%', height: 500, border: '1px solid var(--cs-border)', borderRadius: 8 }} />
          </div>
        </div>
      )}
    </div>
  );
}
