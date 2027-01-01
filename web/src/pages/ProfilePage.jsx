import { useEffect, useRef, useState } from 'react';
import { Camera } from 'lucide-react';
import { api } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function ProfilePage() {
  const { user, updateUser } = useAuth();
  const { showToast } = useToast();
  const uid = user?.id || 0;
  const photoInputRef = useRef(null);

  const [fullName, setFullName] = useState(user?.full_name || localStorage.getItem('cs_signup_name') || '');
  const [email, setEmail] = useState(user?.email || localStorage.getItem('cs_signup_email') || '');
  const [phone, setPhone] = useState(() => localStorage.getItem(`cs_phone_${uid}`) || '');
  const [photo, setPhoto] = useState(() => localStorage.getItem(`cs_photo_${uid}`) || '');
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!uid) return;
    setLoading(true);
    api.getProfile(uid)
      .then((res) => {
        if (res.success && res.profile) {
          setFullName(res.profile.full_name || '');
          setEmail(res.profile.email || '');
          updateUser({ full_name: res.profile.full_name, email: res.profile.email });
        }
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [uid]);

  const getInitials = (name) => {
    const parts = (name || 'CS').trim().split(/\s+/);
    if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
    return (parts[0][0] || 'C').toUpperCase();
  };

  const handlePhotoChange = (file) => {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = reader.result;
      setPhoto(dataUrl);
      localStorage.setItem(`cs_photo_${uid}`, dataUrl);
      showToast('Profile photo updated');
    };
    reader.readAsDataURL(file);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (!fullName.trim()) {
      showToast('Full Name is required');
      return;
    }
    setSaving(true);
    localStorage.setItem(`cs_phone_${uid}`, phone.trim());
    updateUser({ full_name: fullName.trim(), email });

    try {
      if (uid > 0 && email) {
        await api.updateProfile(uid, fullName.trim(), email);
      }
      showToast('Profile updated successfully');
    } catch {
      showToast('Profile updated locally');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div style={{ maxWidth: 640, margin: '0 auto' }}>
      <h1 className="cs-page-title">Edit Profile</h1>
      <p className="cs-page-subtitle">Manage your officer account details and profile photo</p>

      {loading && <div className="cs-empty" style={{ marginBottom: 16 }}>Loading profile...</div>}

      <div className="cs-card" style={{ textAlign: 'center', marginBottom: 18 }}>
        <div style={{ position: 'relative', width: 112, height: 112, margin: '0 auto' }}>
          {photo ? (
            <img
              src={photo}
              alt="Profile"
              style={{ width: 112, height: 112, borderRadius: '50%', objectFit: 'cover', border: '3px solid var(--cs-primary)' }}
            />
          ) : (
            <div
              style={{
                width: 112,
                height: 112,
                borderRadius: '50%',
                background: 'var(--cs-primary)',
                color: '#FFFFFF',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontSize: 34,
                fontWeight: 700,
              }}
            >
              {getInitials(fullName)}
            </div>
          )}

          <button
            type="button"
            onClick={() => photoInputRef.current?.click()}
            style={{
              position: 'absolute',
              right: 0,
              bottom: 0,
              width: 36,
              height: 36,
              borderRadius: '50%',
              background: 'var(--cs-accent)',
              color: '#FFFFFF',
              border: '2px solid #FFFFFF',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              cursor: 'pointer',
            }}
            title="Change profile photo"
          >
            <Camera size={16} />
          </button>
          <input
            ref={photoInputRef}
            type="file"
            accept="image/*"
            hidden
            onChange={(e) => handlePhotoChange(e.target.files?.[0])}
          />
        </div>

        <h2 style={{ fontSize: 19, fontWeight: 700, marginTop: 12 }}>{fullName || 'Officer'}</h2>
        <p style={{ fontSize: 13, color: 'var(--cs-text-muted)' }}>{email}</p>
      </div>

      <div className="cs-card">
        <h3 style={{ fontSize: 16, fontWeight: 700, marginBottom: 14 }}>Basic Information</h3>
        <form onSubmit={handleSave}>
          <div className="cs-field">
            <label className="cs-label">Full Name</label>
            <input className="cs-input" value={fullName} onChange={(e) => setFullName(e.target.value)} />
          </div>
          <div className="cs-field">
            <label className="cs-label">Email Address</label>
            <input className="cs-input" value={email} disabled />
          </div>
          <div className="cs-field">
            <label className="cs-label">Phone Number</label>
            <input className="cs-input" placeholder="Enter phone number" value={phone} onChange={(e) => setPhone(e.target.value)} />
          </div>
          <button type="submit" className="cs-btn cs-btn-primary" style={{ width: '100%' }} disabled={saving}>
            {saving ? 'Saving Changes...' : 'Save Changes'}
          </button>
        </form>
      </div>
    </div>
  );
}
