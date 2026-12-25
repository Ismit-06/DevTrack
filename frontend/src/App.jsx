import { useEffect, useRef, useState } from "react";
import { Client } from "@stomp/stompjs";
import {
  addComment,
  addProjectMember,
  createProject,
  createTask,
  deleteProject,
  deleteTask,
  exportTasksCsv,
  getComments,
  getDashboardStats,
  getMyProfile,
  getNotifications,
  getProjectBoard,
  getProjects,
  getTasks,
  getWsUrl,
  listUsers,
  login,
  markAllNotificationsRead,
  markNotificationRead,
  register,
  searchTasksPaginated,
  toggleTask,
  updateMyProfile,
  updateTaskStatus,
} from "./api";

const STATUSES = ["TO_DO", "IN_PROGRESS", "IN_REVIEW", "DONE"];
const PRIORITIES = ["LOW", "MEDIUM", "HIGH", "CRITICAL"];

const PRIORITY_COLORS = {
  LOW: "#64748b",
  MEDIUM: "#2563eb",
  HIGH: "#d97706",
  CRITICAL: "#dc2626",
};

export default function App() {
  const [token, setToken] = useState(localStorage.getItem("token"));
  const [isRegister, setIsRegister] = useState(false);
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");

  const [tab, setTab] = useState("tasks");
  const [profile, setProfile] = useState(null);
  const [stats, setStats] = useState(null);
  const [users, setUsers] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [projects, setProjects] = useState([]);
  const [notifications, setNotifications] = useState([]);

  // Filters & search
  const [searchKeyword, setSearchKeyword] = useState("");
  const [filterStatus, setFilterStatus] = useState("");
  const [filterPriority, setFilterPriority] = useState("");

  // New task form
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [priority, setPriority] = useState("MEDIUM");
  const [status, setStatus] = useState("TO_DO");
  const [dueDate, setDueDate] = useState("");
  const [labelsInput, setLabelsInput] = useState("");
  const [taskProjectId, setTaskProjectId] = useState("");
  const [assigneeUsername, setAssigneeUsername] = useState("");

  // Selected task comments
  const [activeTask, setActiveTask] = useState(null);
  const [comments, setComments] = useState([]);
  const [commentText, setCommentText] = useState("");

  // Projects & Kanban
  const [projectName, setProjectName] = useState("");
  const [projectDesc, setProjectDesc] = useState("");
  const [projectDeadline, setProjectDeadline] = useState("");
  const [selectedProject, setSelectedProject] = useState(null);
  const [board, setBoard] = useState(null);
  const [memberInput, setMemberInput] = useState("");

  // Profile form
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [profileMsg, setProfileMsg] = useState("");

  // Real-time 1-on-1 WebSocket Chat
  const [chatPeer, setChatPeer] = useState("");
  const [chatMessages, setChatMessages] = useState([]);
  const [chatInput, setChatInput] = useState("");
  const [wsConnected, setWsConnected] = useState(false);
  const stompRef = useRef(null);

  useEffect(() => {
    if (!token) return;
    loadInitialData();
  }, [token]);

  useEffect(() => {
    if (!profile?.username) return;
    const client = new Client({
      brokerURL: getWsUrl(),
      reconnectDelay: 3000,
      onConnect: () => {
        setWsConnected(true);
        client.subscribe(`/topic/chat.${profile.username}`, (msg) => {
          const payload = JSON.parse(msg.body);
          setChatMessages((prev) => [...prev, payload]);
        });
      },
      onDisconnect: () => setWsConnected(false),
    });
    client.activate();
    stompRef.current = client;
    return () => {
      client.deactivate();
      setWsConnected(false);
    };
  }, [profile?.username]);

  async function loadInitialData() {
    try {
      setError("");
      const [me, dash, userList, taskList, projList, notifList] = await Promise.all([
        getMyProfile(),
        getDashboardStats(),
        listUsers(),
        getTasks(),
        getProjects(),
        getNotifications(),
      ]);
      setProfile(me);
      setFullName(me.fullName || "");
      setEmail(me.email || "");
      setStats(dash);
      setUsers(userList);
      setTasks(taskList);
      setProjects(projList);
      setNotifications(notifList);
    } catch (err) {
      if (err.message.includes("401") || err.message.includes("403")) {
        handleLogout();
      } else {
        setError(err.message);
      }
    }
  }

  async function refreshTasksAndStats(
    nextStatus = filterStatus,
    nextPriority = filterPriority,
    nextKeyword = searchKeyword
  ) {
    try {
      setError("");
      let taskList;
      if (nextKeyword.trim()) {
        const page = await searchTasksPaginated(nextKeyword.trim());
        taskList = page.content || [];
      } else {
        taskList = await getTasks({ status: nextStatus, priority: nextPriority });
      }
      const [dash, notifList] = await Promise.all([getDashboardStats(), getNotifications()]);
      setTasks(taskList);
      setStats(dash);
      setNotifications(notifList);
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleAuth(e) {
    e.preventDefault();
    try {
      setError("");
      const data = isRegister
        ? await register(username, password)
        : await login(username, password);
      localStorage.setItem("token", data.token);
      setToken(data.token);
      setPassword("");
    } catch (err) {
      setError(err.message);
    }
  }

  function handleLogout() {
    localStorage.removeItem("token");
    setToken(null);
    setProfile(null);
    setTasks([]);
    setProjects([]);
    setChatMessages([]);
  }

  async function handleCreateTask(e) {
    e.preventDefault();
    try {
      setError("");
      const labels = labelsInput
        .split(",")
        .map((s) => s.trim())
        .filter(Boolean);
      await createTask({
        title,
        description,
        completed: status === "DONE",
        priority,
        status,
        dueDate: dueDate || null,
        labels,
        projectId: taskProjectId || null,
        assigneeUsername: assigneeUsername || null,
      });
      setTitle("");
      setDescription("");
      setDueDate("");
      setLabelsInput("");
      await refreshTasksAndStats();
      if (selectedProject) loadBoard(selectedProject);
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleToggle(id) {
    await toggleTask(id);
    await refreshTasksAndStats();
    if (selectedProject) loadBoard(selectedProject);
  }

  async function handleDelete(id) {
    await deleteTask(id);
    if (activeTask?.id === id) setActiveTask(null);
    await refreshTasksAndStats();
    if (selectedProject) loadBoard(selectedProject);
  }

  async function openComments(task) {
    setActiveTask(task);
    const list = await getComments(task.id);
    setComments(list);
  }

  async function handleAddComment(e) {
    e.preventDefault();
    if (!commentText.trim() || !activeTask) return;
    await addComment(activeTask.id, commentText.trim());
    setCommentText("");
    const list = await getComments(activeTask.id);
    setComments(list);
  }

  async function handleCreateProject(e) {
    e.preventDefault();
    try {
      setError("");
      const created = await createProject({
        name: projectName,
        description: projectDesc,
        deadline: projectDeadline || null,
      });
      setProjectName("");
      setProjectDesc("");
      setProjectDeadline("");
      const projList = await getProjects();
      setProjects(projList);
      setStats(await getDashboardStats());
      loadBoard(created);
    } catch (err) {
      setError(err.message);
    }
  }

  async function loadBoard(proj) {
    setSelectedProject(proj);
    const data = await getProjectBoard(proj.id);
    setBoard(data);
  }

  async function handleMoveStatus(taskId, newStatus) {
    await updateTaskStatus(taskId, newStatus);
    if (selectedProject) await loadBoard(selectedProject);
    await refreshTasksAndStats();
  }

  async function handleAddMember(e) {
    e.preventDefault();
    if (!selectedProject || !memberInput.trim()) return;
    try {
      setError("");
      const updated = await addProjectMember(selectedProject.id, memberInput.trim());
      setMemberInput("");
      setSelectedProject(updated);
      setProjects(await getProjects());
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleDeleteProject(projectId) {
    try {
      setError("");
      await deleteProject(projectId);
      if (selectedProject?.id === projectId) {
        setSelectedProject(null);
        setBoard(null);
      }
      setProjects(await getProjects());
      setStats(await getDashboardStats());
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleSaveProfile(e) {
    e.preventDefault();
    try {
      setProfileMsg("");
      const updated = await updateMyProfile({ fullName, email });
      setProfile(updated);
      setProfileMsg("Profile saved!");
    } catch (err) {
      setError(err.message);
    }
  }

  function handleSendChat(e) {
    e.preventDefault();
    if (!chatInput.trim() || !chatPeer || !stompRef.current?.connected) return;
    stompRef.current.publish({
      destination: "/app/chat.send",
      body: JSON.stringify({
        sender: profile.username,
        recipient: chatPeer,
        content: chatInput.trim(),
      }),
    });
    setChatInput("");
  }

  const unreadCount = notifications.filter((n) => !n.read).length;
  const visibleChatMessages = chatMessages.filter(
    (m) =>
      (m.sender === profile?.username && m.recipient === chatPeer) ||
      (m.sender === chatPeer && m.recipient === profile?.username)
  );

  if (!token) {
    return (
      <div
        style={{
          minHeight: "100vh",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          background: "linear-gradient(135deg, #0f172a 0%, #1e293b 100%)",
          padding: 16,
        }}
      >
        <div style={{ width: "100%", maxWidth: 410, padding: 28 }} className="card">
          <div style={{ display: "flex", alignItems: "center", gap: 10, marginBottom: 8 }}>
            <div
              style={{
                width: 34,
                height: 34,
                borderRadius: 9,
                background: "#2563eb",
                color: "#fff",
                display: "grid",
                placeItems: "center",
                fontWeight: 700,
                fontSize: 16,
              }}
            >
              D
            </div>
            <div>
              <h2 style={{ margin: 0, fontSize: 20 }}>DevTrack</h2>
              <div style={{ fontSize: 12, color: "#64748b" }}>
                Developer Project & Task Management
              </div>
            </div>
          </div>

          <h3 style={{ margin: "18px 0 12px", fontSize: 16, fontWeight: 600 }}>
            {isRegister ? "Create your account" : "Sign in to your workspace"}
          </h3>

          {error && (
            <div
              style={{
                background: "#fef2f2",
                border: "1px solid #fecaca",
                color: "#b91c1c",
                padding: "8px 10px",
                borderRadius: 8,
                fontSize: 13,
                marginBottom: 12,
              }}
            >
              {error}
            </div>
          )}

          <form onSubmit={handleAuth} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
            <input
              placeholder="Username"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              required
            />
            <input
              type="password"
              placeholder="Password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
            <button type="submit" className="primary" style={{ padding: "10px 14px", fontSize: 14 }}>
              {isRegister ? "Create Account" : "Sign In"}
            </button>
          </form>

          <button
            onClick={() => {
              setIsRegister(!isRegister);
              setError("");
            }}
            style={{
              marginTop: 14,
              border: "none",
              background: "transparent",
              color: "#2563eb",
              padding: 0,
              fontSize: 13,
            }}
          >
            {isRegister ? "Already have an account? Sign in" : "New to DevTrack? Create an account"}
          </button>
        </div>
      </div>
    );
  }

  return (
    <div style={{ maxWidth: 1180, margin: "0 auto", padding: "20px 18px" }}>
      {/* Navbar */}
      <header
        className="card"
        style={{
          display: "flex",
          flexWrap: "wrap",
          justifyContent: "space-between",
          alignItems: "center",
          gap: 12,
          marginBottom: 18,
          padding: "14px 18px",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <div
            style={{
              width: 32,
              height: 32,
              borderRadius: 8,
              background: "#2563eb",
              color: "#fff",
              display: "grid",
              placeItems: "center",
              fontWeight: 700,
            }}
          >
            D
          </div>
          <strong style={{ fontSize: 18, letterSpacing: "-0.02em" }}>DevTrack</strong>
          {profile && (
            <span
              className="badge"
              style={{ background: "#eff6ff", color: "#1d4ed8", border: "1px solid #bfdbfe" }}
            >
              @{profile.username} · {profile.role}
            </span>
          )}
        </div>
        <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
          <button className={tab === "tasks" ? "primary" : ""} onClick={() => setTab("tasks")}>
            Tasks & Dashboard
          </button>
          <button className={tab === "projects" ? "primary" : ""} onClick={() => setTab("projects")}>
            Projects & Task Board
          </button>
          <button className={tab === "chat" ? "primary" : ""} onClick={() => setTab("chat")}>
            Live Chat
          </button>
          <button
            className={tab === "notifications" ? "primary" : ""}
            onClick={() => setTab("notifications")}
          >
            Notifications {unreadCount > 0 ? `(${unreadCount})` : ""}
          </button>
          <button className={tab === "profile" ? "primary" : ""} onClick={() => setTab("profile")}>
            Profile
          </button>
          <button className="danger" onClick={handleLogout}>
            Logout
          </button>
        </div>
      </header>

      {error && (
        <div
          className="card"
          style={{ background: "#fef2f2", borderColor: "#fecaca", color: "#b91c1c", marginBottom: 16 }}
        >
          {error}
        </div>
      )}

      {/* TASKS & DASHBOARD TAB */}
      {tab === "tasks" && (
        <div style={{ display: "grid", gap: 16 }}>
          {stats && (
            <div
              style={{
                display: "grid",
                gridTemplateColumns: "repeat(auto-fit, minmax(140px, 1fr))",
                gap: 12,
              }}
            >
              {[
                ["Total Tasks", stats.totalTasks, "#2563eb"],
                ["To Do", stats.todoTasks, "#64748b"],
                ["In Progress", stats.inProgressTasks, "#d97706"],
                ["Completed", stats.completedTasks, "#16a34a"],
                ["Overdue", stats.overdueTasks, "#dc2626"],
                ["Projects", stats.totalProjects, "#7c3aed"],
              ].map(([label, val, accent]) => (
                <div
                  key={label}
                  className="card"
                  style={{ textAlign: "center", borderTop: `3px solid ${accent}`, padding: "14px 12px" }}
                >
                  <div style={{ fontSize: 24, fontWeight: 700, color: "#0f172a" }}>{val}</div>
                  <div style={{ fontSize: 12, color: "#64748b", marginTop: 2 }}>{label}</div>
                </div>
              ))}
            </div>
          )}

          {/* Create Task Form */}
          <form onSubmit={handleCreateTask} className="card" style={{ display: "grid", gap: 10 }}>
            <strong>Create New Task</strong>
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 8 }}>
              <input
                placeholder="Task title *"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                required
              />
              <input
                placeholder="Description"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
              />
              <select value={priority} onChange={(e) => setPriority(e.target.value)}>
                {PRIORITIES.map((p) => (
                  <option key={p} value={p}>
                    Priority: {p}
                  </option>
                ))}
              </select>
              <select value={status} onChange={(e) => setStatus(e.target.value)}>
                {STATUSES.map((s) => (
                  <option key={s} value={s}>
                    Status: {s}
                  </option>
                ))}
              </select>
              <input type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} />
              <input
                placeholder="Labels (comma separated)"
                value={labelsInput}
                onChange={(e) => setLabelsInput(e.target.value)}
              />
              <select value={taskProjectId} onChange={(e) => setTaskProjectId(e.target.value)}>
                <option value="">No Project</option>
                {projects.map((p) => (
                  <option key={p.id} value={p.id}>
                    Project: {p.name}
                  </option>
                ))}
              </select>
              <select value={assigneeUsername} onChange={(e) => setAssigneeUsername(e.target.value)}>
                <option value="">Unassigned</option>
                {users.map((u) => (
                  <option key={u.id} value={u.username}>
                    Assign to: @{u.username}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <button type="submit" className="primary">
                Add Task
              </button>
            </div>
          </form>

          {/* Search & Filters */}
          <div className="card" style={{ display: "flex", flexWrap: "wrap", gap: 8, alignItems: "center" }}>
            <input
              placeholder="Search tasks..."
              value={searchKeyword}
              onChange={(e) => setSearchKeyword(e.target.value)}
            />
            <button onClick={() => refreshTasksAndStats()}>Search</button>
            <select
              value={filterStatus}
              onChange={(e) => {
                const val = e.target.value;
                setFilterStatus(val);
                refreshTasksAndStats(val, filterPriority, searchKeyword);
              }}
            >
              <option value="">All Statuses</option>
              {STATUSES.map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </select>
            <select
              value={filterPriority}
              onChange={(e) => {
                const val = e.target.value;
                setFilterPriority(val);
                refreshTasksAndStats(filterStatus, val, searchKeyword);
              }}
            >
              <option value="">All Priorities</option>
              {PRIORITIES.map((p) => (
                <option key={p} value={p}>
                  {p}
                </option>
              ))}
            </select>
            <button
              onClick={async () => {
                const csv = await exportTasksCsv();
                const blob = new Blob([csv], { type: "text/csv" });
                const url = URL.createObjectURL(blob);
                const a = document.createElement("a");
                a.href = url;
                a.download = "devtrack-tasks.csv";
                a.click();
                URL.revokeObjectURL(url);
              }}
            >
              Export CSV
            </button>
          </div>

          {/* Task List + Comments */}
          <div style={{ display: "grid", gridTemplateColumns: activeTask ? "2fr 1fr" : "1fr", gap: 16 }}>
            <div className="card">
              {tasks.length === 0 ? (
                <p style={{ color: "#64748b", margin: 0 }}>No tasks found.</p>
              ) : (
                tasks.map((task) => (
                  <div
                    key={task.id}
                    style={{
                      display: "flex",
                      justifyContent: "space-between",
                      alignItems: "center",
                      padding: "10px 0",
                      borderBottom: "1px solid #f1f5f9",
                      gap: 8,
                    }}
                  >
                    <div>
                      <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
                        <strong style={{ textDecoration: task.completed ? "line-through" : "none" }}>
                          {task.title}
                        </strong>
                        <span
                          style={{
                            fontSize: 11,
                            color: "#fff",
                            background: PRIORITY_COLORS[task.priority] || "#64748b",
                            padding: "2px 6px",
                            borderRadius: 4,
                          }}
                        >
                          {task.priority}
                        </span>
                        <span style={{ fontSize: 11, background: "#e2e8f0", padding: "2px 6px", borderRadius: 4 }}>
                          {task.status}
                        </span>
                        {task.dueDate && (
                          <span style={{ fontSize: 11, color: "#64748b" }}>Due: {task.dueDate}</span>
                        )}
                        {task.assigneeUsername && (
                          <span style={{ fontSize: 11, color: "#2563eb" }}>@{task.assigneeUsername}</span>
                        )}
                      </div>
                      {task.description && (
                        <div style={{ fontSize: 13, color: "#475569", marginTop: 2 }}>{task.description}</div>
                      )}
                    </div>
                    <div style={{ display: "flex", gap: 6 }}>
                      <button onClick={() => openComments(task)}>Comments</button>
                      <button onClick={() => handleToggle(task.id)}>
                        {task.completed ? "Undo" : "Done"}
                      </button>
                      <button className="danger" onClick={() => handleDelete(task.id)}>
                        Delete
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>

            {activeTask && (
              <div className="card">
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                  <strong>Comments: {activeTask.title}</strong>
                  <button onClick={() => setActiveTask(null)}>Close</button>
                </div>
                <div style={{ margin: "12px 0", maxHeight: 260, overflowY: "auto" }}>
                  {comments.length === 0 ? (
                    <p style={{ fontSize: 13, color: "#64748b" }}>No comments yet.</p>
                  ) : (
                    comments.map((c) => (
                      <div key={c.id} style={{ padding: "6px 0", borderBottom: "1px solid #f1f5f9" }}>
                        <strong style={{ fontSize: 12 }}>@{c.authorUsername}</strong>
                        <div style={{ fontSize: 13 }}>{c.content}</div>
                      </div>
                    ))
                  )}
                </div>
                <form onSubmit={handleAddComment} style={{ display: "flex", gap: 6 }}>
                  <input
                    style={{ flex: 1 }}
                    placeholder="Write a comment..."
                    value={commentText}
                    onChange={(e) => setCommentText(e.target.value)}
                    required
                  />
                  <button type="submit" className="primary">
                    Send
                  </button>
                </form>
              </div>
            )}
          </div>
        </div>
      )}

      {/* PROJECTS & KANBAN TAB */}
      {tab === "projects" && (
        <div style={{ display: "grid", gap: 16 }}>
          <form onSubmit={handleCreateProject} className="card" style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
            <input
              placeholder="Project name *"
              value={projectName}
              onChange={(e) => setProjectName(e.target.value)}
              required
            />
            <input
              placeholder="Description"
              value={projectDesc}
              onChange={(e) => setProjectDesc(e.target.value)}
            />
            <input
              type="date"
              value={projectDeadline}
              onChange={(e) => setProjectDeadline(e.target.value)}
            />
            <button type="submit" className="primary">
              Create Project
            </button>
          </form>

          <div style={{ display: "flex", flexWrap: "wrap", gap: 10 }}>
            {projects.map((p) => (
              <div
                key={p.id}
                className="card"
                style={{
                  minWidth: 220,
                  borderColor: selectedProject?.id === p.id ? "#2563eb" : "#e2e8f0",
                }}
              >
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                  <strong>{p.name}</strong>
                  <button className="danger" onClick={() => handleDeleteProject(p.id)}>
                    Delete
                  </button>
                </div>
                <div style={{ fontSize: 12, color: "#64748b", margin: "4px 0" }}>
                  Owner: @{p.ownerUsername} | Members: {p.memberUsernames?.length || 0}
                </div>
                <button className="primary" style={{ marginTop: 6 }} onClick={() => loadBoard(p)}>
                  Open Task Board
                </button>
              </div>
            ))}
          </div>

          {selectedProject && board && (
            <div className="card">
              <div style={{ display: "flex", flexWrap: "wrap", justifyContent: "space-between", gap: 12, marginBottom: 14 }}>
                <div>
                  <h3 style={{ margin: 0 }}>{selectedProject.name} — Task Board</h3>
                  <div style={{ fontSize: 12, color: "#64748b" }}>
                    Members: {[selectedProject.ownerUsername, ...(selectedProject.memberUsernames || [])].join(", ")}
                  </div>
                </div>
                <form onSubmit={handleAddMember} style={{ display: "flex", gap: 6 }}>
                  <input
                    placeholder="Add member username"
                    value={memberInput}
                    onChange={(e) => setMemberInput(e.target.value)}
                  />
                  <button type="submit">Add Member</button>
                </form>
              </div>

              <div
                style={{
                  display: "grid",
                  gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))",
                  gap: 12,
                }}
              >
                {STATUSES.map((col) => (
                  <div
                    key={col}
                    style={{ background: "#f8fafc", padding: 10, borderRadius: 8, border: "1px solid #e2e8f0" }}
                  >
                    <strong style={{ fontSize: 13 }}>{col.replace("_", " ")}</strong>
                    <div style={{ display: "grid", gap: 8, marginTop: 8 }}>
                      {(board[col] || []).map((t) => (
                        <div key={t.id} className="card" style={{ padding: 10 }}>
                          <div style={{ fontWeight: 600, fontSize: 14 }}>{t.title}</div>
                          <div style={{ fontSize: 11, color: "#64748b", margin: "4px 0" }}>
                            {t.priority} {t.assigneeUsername ? `• @${t.assigneeUsername}` : ""}
                          </div>
                          <select
                            value={t.status}
                            onChange={(e) => handleMoveStatus(t.id, e.target.value)}
                            style={{ width: "100%", fontSize: 12, padding: 4 }}
                          >
                            {STATUSES.map((s) => (
                              <option key={s} value={s}>
                                Move to {s}
                              </option>
                            ))}
                          </select>
                        </div>
                      ))}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {/* LIVE 1-ON-1 WEBSOCKET CHAT TAB */}
      {tab === "chat" && (
        <div className="card" style={{ display: "grid", gridTemplateColumns: "220px 1fr", gap: 16, minHeight: 380 }}>
          <div style={{ borderRight: "1px solid #e2e8f0", paddingRight: 12 }}>
            <div style={{ fontSize: 12, color: wsConnected ? "#16a34a" : "#dc2626", marginBottom: 8 }}>
              ● {wsConnected ? "WebSocket Connected" : "Connecting..."}
            </div>
            <strong>Users</strong>
            <div style={{ display: "grid", gap: 6, marginTop: 8 }}>
              {users
                .filter((u) => u.username !== profile?.username)
                .map((u) => (
                  <button
                    key={u.id}
                    className={chatPeer === u.username ? "primary" : ""}
                    onClick={() => setChatPeer(u.username)}
                    style={{ textAlign: "left" }}
                  >
                    @{u.username}
                  </button>
                ))}
            </div>
          </div>

          <div style={{ display: "flex", flexDirection: "column", justifyContent: "space-between" }}>
            {!chatPeer ? (
              <p style={{ color: "#64748b" }}>Select a user on the left to start a live 1-on-1 chat.</p>
            ) : (
              <>
                <div>
                  <strong>Chat with @{chatPeer}</strong>
                  <div style={{ marginTop: 10, maxHeight: 280, overflowY: "auto", display: "grid", gap: 6 }}>
                    {visibleChatMessages.map((m, idx) => (
                      <div
                        key={idx}
                        style={{
                          alignSelf: m.sender === profile?.username ? "end" : "start",
                          background: m.sender === profile?.username ? "#dbeafe" : "#f1f5f9",
                          padding: "6px 10px",
                          borderRadius: 8,
                          fontSize: 13,
                        }}
                      >
                        <strong>@{m.sender}: </strong>
                        {m.content}
                      </div>
                    ))}
                  </div>
                </div>
                <form onSubmit={handleSendChat} style={{ display: "flex", gap: 8, marginTop: 12 }}>
                  <input
                    style={{ flex: 1 }}
                    placeholder={`Message @${chatPeer}...`}
                    value={chatInput}
                    onChange={(e) => setChatInput(e.target.value)}
                  />
                  <button type="submit" className="primary">
                    Send
                  </button>
                </form>
              </>
            )}
          </div>
        </div>
      )}

      {/* NOTIFICATIONS TAB */}
      {tab === "notifications" && (
        <div className="card">
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 12 }}>
            <strong>Notifications</strong>
            <button
              onClick={async () => {
                await markAllNotificationsRead();
                setNotifications(await getNotifications());
              }}
            >
              Mark All Read
            </button>
          </div>
          {notifications.length === 0 ? (
            <p style={{ color: "#64748b" }}>No notifications yet.</p>
          ) : (
            notifications.map((n) => (
              <div
                key={n.id}
                style={{
                  display: "flex",
                  justifyContent: "space-between",
                  padding: "8px 0",
                  borderBottom: "1px solid #f1f5f9",
                  opacity: n.read ? 0.6 : 1,
                }}
              >
                <span>{n.message}</span>
                {!n.read && (
                  <button
                    onClick={async () => {
                      await markNotificationRead(n.id);
                      setNotifications(await getNotifications());
                    }}
                  >
                    Mark Read
                  </button>
                )}
              </div>
            ))
          )}
        </div>
      )}

      {/* PROFILE TAB */}
      {tab === "profile" && (
        <form onSubmit={handleSaveProfile} className="card" style={{ maxWidth: 420, display: "grid", gap: 10 }}>
          <strong>My Profile (@{profile?.username})</strong>
          {profileMsg && <span style={{ color: "#16a34a", fontSize: 13 }}>{profileMsg}</span>}
          <input
            placeholder="Full Name"
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
          />
          <input
            type="email"
            placeholder="Email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
          <button type="submit" className="primary">
            Save Profile
          </button>
        </form>
      )}
    </div>
  );
}
