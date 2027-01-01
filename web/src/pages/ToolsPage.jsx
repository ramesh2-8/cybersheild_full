import { useEffect, useState } from 'react';
import { Plus, Pencil, Trash2, CheckSquare, Square, StickyNote } from 'lucide-react';
import { api } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function ToolsPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const uid = user?.id || 1;
  const [tab, setTab] = useState('notes');

  // Notes state
  const [noteInput, setNoteInput] = useState('');
  const [notes, setNotes] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem(`cs_notes_${uid}`) || '[]');
    } catch {
      return [];
    }
  });
  const [editingNote, setEditingNote] = useState(null);
  const [editNoteText, setEditNoteText] = useState('');

  // Tasks state
  const [tasks, setTasks] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem(`cs_tasks_${uid}`) || '[]');
    } catch {
      return [];
    }
  });
  const [taskModal, setTaskModal] = useState(false);
  const [editingTaskIdx, setEditingTaskIdx] = useState(-1);
  const [taskForm, setTaskForm] = useState({ title: '', description: '', priority: 'Medium', due_date: '' });

  useEffect(() => {
    localStorage.setItem(`cs_notes_${uid}`, JSON.stringify(notes));
  }, [notes, uid]);

  useEffect(() => {
    localStorage.setItem(`cs_tasks_${uid}`, JSON.stringify(tasks));
  }, [tasks, uid]);

  useEffect(() => {
    if (notes.length === 0) {
      api.getNotes(uid).then((res) => {
        if (res.success && res.notes?.length > 0) setNotes(res.notes);
      }).catch(() => {});
    }
    if (tasks.length === 0) {
      api.getTasks(uid).then((res) => {
        if (res.success && res.tasks?.length > 0) setTasks(res.tasks);
      }).catch(() => {});
    }
  }, []);

  const handleAddNote = () => {
    const text = noteInput.trim();
    if (!text) {
      showToast('Note cannot be empty');
      return;
    }
    const item = {
      id: Date.now(),
      note: text,
      created_at: new Date().toLocaleString(),
    };
    setNotes([item, ...notes]);
    setNoteInput('');
    showToast('Note added');
    api.addNote(uid, text).catch(() => {});
  };

  const handleSaveEditNote = () => {
    if (!editNoteText.trim()) {
      showToast('Note cannot be empty');
      return;
    }
    setNotes(notes.map((n) => (n.id === editingNote.id ? { ...n, note: editNoteText.trim() } : n)));
    setEditingNote(null);
    showToast('Note updated');
  };

  const handleDeleteNote = (id) => {
    setNotes(notes.filter((n) => n.id !== id));
    showToast('Note deleted');
  };

  const openCreateTask = () => {
    setEditingTaskIdx(-1);
    setTaskForm({ title: '', description: '', priority: 'Medium', due_date: '' });
    setTaskModal(true);
  };

  const openEditTask = (idx, t) => {
    setEditingTaskIdx(idx);
    setTaskForm({
      title: t.title || '',
      description: t.description || '',
      priority: t.priority || 'Medium',
      due_date: t.due_date || '',
    });
    setTaskModal(true);
  };

  const handleSaveTask = (e) => {
    e.preventDefault();
    if (!taskForm.title.trim()) {
      showToast('Task title is required');
      return;
    }
    if (editingTaskIdx >= 0) {
      setTasks(tasks.map((t, i) => (i === editingTaskIdx ? { ...t, ...taskForm, title: taskForm.title.trim() } : t)));
      showToast('Task updated');
    } else {
      const newTask = {
        id: Date.now(),
        title: taskForm.title.trim(),
        description: taskForm.description.trim(),
        priority: taskForm.priority,
        due_date: taskForm.due_date,
        status: 'pending',
      };
      setTasks([newTask, ...tasks]);
      showToast('Task created');
      api.createTask({ user_id: uid, ...newTask }).catch(() => {});
    }
    setTaskModal(false);
  };

  const toggleTask = (idx) => {
    const target = tasks[idx];
    const nextStatus = (target.status || '').toLowerCase() === 'completed' ? 'pending' : 'completed';
    setTasks(tasks.map((t, i) => (i === idx ? { ...t, status: nextStatus } : t)));
    showToast(nextStatus === 'completed' ? 'Task marked as completed' : 'Task marked as pending');
    if (target.id) api.updateTaskStatus(target.id, nextStatus).catch(() => {});
  };

  const deleteTask = (idx) => {
    setTasks(tasks.filter((_, i) => i !== idx));
    showToast('Task deleted');
  };

  const priorityBadge = (p) => {
    if ((p || '').toLowerCase() === 'high') return 'cs-badge cs-badge-danger';
    if ((p || '').toLowerCase() === 'medium') return 'cs-badge cs-badge-warning';
    return 'cs-badge cs-badge-success';
  };

  return (
    <div>
      <h1 className="cs-page-title">Officer Tools</h1>
      <p className="cs-page-subtitle">Quick notes and task management for investigations</p>

      <div className="cs-tabs">
        <button type="button" className={`cs-tab ${tab === 'notes' ? 'active' : ''}`} onClick={() => setTab('notes')}>
          Quick Notepad
        </button>
        <button type="button" className={`cs-tab ${tab === 'tasks' ? 'active' : ''}`} onClick={() => setTab('tasks')}>
          Task Manager
        </button>
      </div>

      {tab === 'notes' ? (
        <div>
          <div className="cs-card" style={{ marginBottom: 16 }}>
            <div className="cs-field" style={{ marginBottom: 10 }}>
              <label className="cs-label">Quick Note</label>
              <textarea
                className="cs-textarea"
                rows={3}
                placeholder="Type your note here..."
                value={noteInput}
                onChange={(e) => setNoteInput(e.target.value)}
              />
            </div>
            <div style={{ textAlign: 'right' }}>
              <button type="button" className="cs-btn cs-btn-primary" onClick={handleAddNote}>
                <Plus size={16} /> Add Note
              </button>
            </div>
          </div>

          {notes.length === 0 ? (
            <div className="cs-empty">
              <StickyNote size={32} style={{ marginBottom: 8, opacity: 0.5 }} />
              <div>No notes yet. Add your first investigation note above.</div>
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              {notes.map((n) => (
                <div key={n.id} className="cs-card" style={{ borderLeft: '4px solid var(--cs-accent)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
                  <div>
                    <div style={{ fontSize: 15, fontWeight: 500 }}>{n.note}</div>
                    <div style={{ fontSize: 12, color: 'var(--cs-text-muted)', marginTop: 4 }}>{n.created_at}</div>
                  </div>
                  <div style={{ display: 'flex', gap: 4 }}>
                    <button
                      type="button"
                      className="cs-btn cs-btn-text"
                      onClick={() => {
                        setEditingNote(n);
                        setEditNoteText(n.note);
                      }}
                    >
                      <Pencil size={14} /> Edit
                    </button>
                    <button type="button" className="cs-btn cs-btn-danger-text" onClick={() => handleDeleteNote(n.id)}>
                      <Trash2 size={14} /> Delete
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      ) : (
        <div>
          <div style={{ marginBottom: 16 }}>
            <button type="button" className="cs-btn cs-btn-primary" onClick={openCreateTask}>
              <Plus size={18} /> Create Task
            </button>
          </div>

          {tasks.length === 0 ? (
            <div className="cs-empty">No tasks yet. Click &quot;Create Task&quot; to add your first investigation task.</div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              {tasks.map((t, idx) => {
                const done = (t.status || '').toLowerCase() === 'completed';
                return (
                  <div key={t.id || idx} className="cs-card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
                    <div style={{ display: 'flex', alignItems: 'flex-start', gap: 12 }}>
                      <button
                        type="button"
                        onClick={() => toggleTask(idx)}
                        style={{ background: 'transparent', border: 'none', cursor: 'pointer', color: done ? 'var(--cs-success)' : 'var(--cs-text-muted)', marginTop: 2 }}
                      >
                        {done ? <CheckSquare size={20} /> : <Square size={20} />}
                      </button>
                      <div>
                        <div style={{ fontWeight: 700, fontSize: 15, textDecoration: done ? 'line-through' : 'none', color: done ? 'var(--cs-text-muted)' : 'var(--cs-text)' }}>
                          {t.title}
                        </div>
                        {t.description && <div style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginTop: 2 }}>{t.description}</div>}
                        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginTop: 8 }}>
                          <span className={priorityBadge(t.priority)}>{t.priority || 'Medium'}</span>
                          <span style={{ fontSize: 12, color: 'var(--cs-text-muted)' }}>
                            {t.due_date ? `Due: ${t.due_date}` : 'No due date'}
                          </span>
                        </div>
                      </div>
                    </div>
                    <div style={{ display: 'flex', gap: 4 }}>
                      <button type="button" className="cs-btn cs-btn-text" onClick={() => openEditTask(idx, t)}>
                        <Pencil size={14} /> Edit
                      </button>
                      <button type="button" className="cs-btn cs-btn-danger-text" onClick={() => deleteTask(idx)}>
                        <Trash2 size={14} /> Delete
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {editingNote && (
        <div className="cs-modal-backdrop" onClick={() => setEditingNote(null)}>
          <div className="cs-modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ fontSize: 18, fontWeight: 700, marginBottom: 12 }}>Edit Note</h2>
            <textarea className="cs-textarea" rows={3} value={editNoteText} onChange={(e) => setEditNoteText(e.target.value)} />
            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10, marginTop: 14 }}>
              <button type="button" className="cs-btn cs-btn-outlined" onClick={() => setEditingNote(null)}>Cancel</button>
              <button type="button" className="cs-btn cs-btn-primary" onClick={handleSaveEditNote}>Save</button>
            </div>
          </div>
        </div>
      )}

      {taskModal && (
        <div className="cs-modal-backdrop" onClick={() => setTaskModal(false)}>
          <div className="cs-modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ fontSize: 18, fontWeight: 700, marginBottom: 14 }}>
              {editingTaskIdx >= 0 ? 'Edit Task' : 'Create Task'}
            </h2>
            <form onSubmit={handleSaveTask}>
              <div className="cs-field">
                <label className="cs-label">Task Title *</label>
                <input className="cs-input" value={taskForm.title} onChange={(e) => setTaskForm({ ...taskForm, title: e.target.value })} />
              </div>
              <div className="cs-field">
                <label className="cs-label">Description / Case Details (Optional)</label>
                <textarea className="cs-textarea" rows={3} value={taskForm.description} onChange={(e) => setTaskForm({ ...taskForm, description: e.target.value })} />
              </div>
              <div className="cs-grid-2">
                <div className="cs-field">
                  <label className="cs-label">Priority</label>
                  <select className="cs-select" value={taskForm.priority} onChange={(e) => setTaskForm({ ...taskForm, priority: e.target.value })}>
                    <option value="High">High</option>
                    <option value="Medium">Medium</option>
                    <option value="Low">Low</option>
                  </select>
                </div>
                <div className="cs-field">
                  <label className="cs-label">Due Date</label>
                  <input type="date" className="cs-input" value={taskForm.due_date} onChange={(e) => setTaskForm({ ...taskForm, due_date: e.target.value })} />
                </div>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="cs-btn cs-btn-outlined" onClick={() => setTaskModal(false)}>Cancel</button>
                <button type="submit" className="cs-btn cs-btn-primary">
                  {editingTaskIdx >= 0 ? 'Save Changes' : 'Create Task'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
