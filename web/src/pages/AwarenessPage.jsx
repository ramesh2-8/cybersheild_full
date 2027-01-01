import { useEffect, useState } from 'react';
import { ShieldAlert, Newspaper, ExternalLink } from 'lucide-react';
import { api } from '../services/api';

export default function AwarenessPage() {
  const [awareness, setAwareness] = useState([]);
  const [alerts, setAlerts] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const loadAll = async () => {
      setLoading(true);
      try {
        const [aw, al] = await Promise.allSettled([api.getAwareness(), api.getLiveAlerts()]);
        if (aw.status === 'fulfilled' && aw.value?.success) {
          setAwareness(aw.value.data || []);
        }
        if (al.status === 'fulfilled' && al.value?.articles) {
          setAlerts(al.value.articles.slice(0, 8));
        }
      } finally {
        setLoading(false);
      }
    };
    loadAll();
  }, []);

  return (
    <div>
      <h1 className="cs-page-title">Cyber Awareness & Live Alerts</h1>
      <p className="cs-page-subtitle">Stay updated on cybercrime advisories, threats, and prevention guidelines</p>

      {loading ? (
        <div className="cs-empty">Loading awareness resources...</div>
      ) : (
        <div className="cs-grid-2">
          <div>
            <h2 style={{ fontSize: 17, fontWeight: 700, marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
              <ShieldAlert size={18} color="var(--cs-primary)" /> Security Guidelines
            </h2>
            {awareness.length === 0 ? (
              <div className="cs-empty">No awareness articles available.</div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                {awareness.map((item) => (
                  <div key={item.id} className="cs-card">
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                      <strong style={{ fontSize: 15 }}>{item.title}</strong>
                      {item.category && <span className="cs-badge cs-badge-navy">{item.category}</span>}
                    </div>
                    <p style={{ fontSize: 13, color: 'var(--cs-text-muted)' }}>{item.description}</p>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div>
            <h2 style={{ fontSize: 17, fontWeight: 700, marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
              <Newspaper size={18} color="var(--cs-accent)" /> Live Cyber Alerts
            </h2>
            {alerts.length === 0 ? (
              <div className="cs-empty">Live alerts unavailable right now.</div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                {alerts.map((art, idx) => (
                  <div key={idx} className="cs-card">
                    <div style={{ fontWeight: 700, fontSize: 14, marginBottom: 6 }}>{art.title}</div>
                    <p style={{ fontSize: 12, color: 'var(--cs-text-muted)', marginBottom: 8 }}>{art.description}</p>
                    {art.url && (
                      <a
                        href={art.url}
                        target="_blank"
                        rel="noreferrer"
                        style={{ fontSize: 12, fontWeight: 600, color: 'var(--cs-primary)', display: 'inline-flex', alignItems: 'center', gap: 4, textDecoration: 'none' }}
                      >
                        Read Advisory <ExternalLink size={12} />
                      </a>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
