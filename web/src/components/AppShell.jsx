import { useState } from 'react';
import { NavLink, useLocation, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  FolderKanban,
  FileImage,
  ScanSearch,
  ShieldAlert,
  Wrench,
  FileText,
  UserCircle,
  LogOut,
  Menu,
  ArrowLeft,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const navItems = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/cases', label: 'Cases', icon: FolderKanban },
  { to: '/evidence', label: 'Evidence', icon: FileImage },
  { to: '/forensics', label: 'Forensics', icon: ScanSearch },
  { to: '/awareness', label: 'Awareness', icon: ShieldAlert },
  { to: '/tools', label: 'Officer Tools', icon: Wrench },
  { to: '/reports', label: 'Reports', icon: FileText },
  { to: '/profile', label: 'Profile', icon: UserCircle },
];

export default function AppShell({ children }) {
  const [drawerOpen, setDrawerOpen] = useState(false);
  const { user, logoutUser } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const isDashboard = location.pathname === '/dashboard';

  const handleLogout = () => {
    logoutUser();
    navigate('/login', { replace: true });
  };

  return (
    <div className="cs-shell">
      <aside className={`cs-sidebar ${drawerOpen ? 'open' : ''}`}>
        <div className="cs-sidebar-header">
          <img src="/cyber-shield-logo.svg" alt="Cyber Shield" />
          <div className="cs-sidebar-brand">
            <h2>Cyber Shield</h2>
            <span>Investigation Platform</span>
          </div>
        </div>

        <nav className="cs-nav">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                onClick={() => setDrawerOpen(false)}
                className={({ isActive }) => `cs-nav-item ${isActive ? 'active' : ''}`}
              >
                <Icon size={18} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="cs-sidebar-footer">
          <button type="button" className="cs-nav-item" onClick={handleLogout}>
            <LogOut size={18} />
            <span>Logout</span>
          </button>
        </div>
      </aside>

      <div className="cs-main">
        <header className="cs-topbar">
          <div className="cs-topbar-left">
            <button
              type="button"
              className="cs-menu-btn"
              onClick={() => setDrawerOpen((v) => !v)}
              aria-label="Toggle Menu"
            >
              <Menu size={22} />
            </button>
            {!isDashboard && (
              <button
                type="button"
                onClick={() => navigate('/dashboard', { replace: true })}
                title="Back to Home Dashboard"
                style={{
                  background: 'rgba(255,255,255,0.14)',
                  border: 'none',
                  color: '#fff',
                  borderRadius: 8,
                  padding: '6px 10px',
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: 6,
                  cursor: 'pointer',
                  fontSize: 13,
                  fontWeight: 600,
                }}
              >
                <ArrowLeft size={16} />
                Home
              </button>
            )}
            <div>
              <div className="cs-topbar-title">Cyber Shield</div>
              <div className="cs-topbar-sub">Investigation Platform</div>
            </div>
          </div>

          <div style={{ fontSize: 13, color: '#E2E8F0', fontWeight: 500 }}>
            {user?.full_name || user?.email || 'Officer'}
          </div>
        </header>

        <main className="cs-content">{children}</main>
      </div>
    </div>
  );
}
