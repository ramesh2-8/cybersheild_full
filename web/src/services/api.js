const API_BASE = '/api';

async function postJson(endpoint, body) {
  const res = await fetch(`${API_BASE}/${endpoint}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
  return res.json();
}

async function getJson(endpoint) {
  const res = await fetch(`${API_BASE}/${endpoint}`);
  return res.json();
}

export const api = {
  login: (email, password) => postJson('login.php', { email, password }),
  signup: (full_name, email, password) => postJson('signup.php', { full_name, email, password }),
  forgotPassword: (email) => postJson('forgot_password.php', { email }),
  getDashboard: (user_id) => postJson('dashboard.php', { user_id }),
  getCases: (user_id, status = 'all', search = '') =>
    postJson('get_cases.php', { user_id, status, search }),
  createCase: (payload) => postJson('create_case.php', payload),
  getCaseDetail: (case_id, user_id) => postJson('get_case.php', { case_id, user_id }),
  updateCaseStatus: (case_id, status, user_id) =>
    postJson('update_case_status.php', { case_id, status, user_id }),
  getEvidence: (case_id, search = '') => postJson('get_evidence.php', { case_id, search }),
  uploadEvidence: async (formData) => {
    const res = await fetch(`${API_BASE}/upload_evidence.php`, {
      method: 'POST',
      body: formData,
    });
    return res.json();
  },
  uploadForensics: async (formData) => {
    const res = await fetch(`${API_BASE}/upload_forensics.php`, {
      method: 'POST',
      body: formData,
    });
    return res.json();
  },
  getAwareness: () => getJson('get_awareness.php'),
  getLiveAlerts: () => getJson('get_live_alerts.php'),
  getNotes: (user_id) => getJson(`get_notes.php?user_id=${user_id}`),
  addNote: (user_id, note) => postJson('add_note.php', { user_id, note }),
  getTasks: (user_id) => getJson(`get_tasks.php?user_id=${user_id}`),
  createTask: (payload) => postJson('create_task.php', payload),
  updateTaskStatus: (task_id, status) => postJson('update_task_status.php', { task_id, status }),
  generateReport: (user_id, case_id) =>
    postJson('generate_report.php', case_id ? { user_id, case_id } : { user_id }),
  getProfile: (user_id) => postJson('get_profile.php', { user_id }),
  updateProfile: (user_id, full_name, email) =>
    postJson('update_profile.php', { user_id, full_name, email }),
};
