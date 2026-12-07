import React, { useEffect, useState } from "react";
import api from "../api";
import { PageHead, SearchBox, Modal, Field, Select, Badge, Empty, ErrorBox } from "../components/UI";
import { Plus, Edit2, Trash2 } from "lucide-react";
import { isValidEmail, isValidIndianPhone } from "../utils/validators";

export default function UsersPage() {
  const [data, setData] = useState([]);
  const [q, setQ] = useState("");
  const [role, setRole] = useState("ALL");
  const [modal, setModal] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  async function load() {
    setLoading(true);
    try {
      const r = await api.get("/users");
      setData(r.data.users || []);
    } catch (e) {
      setError(e.response?.data?.message || "Unable to load users");
    } finally {
      setLoading(false);
    }
  }
  useEffect(() => { load(); }, []);

  const filtered = data.filter(
    (x) =>
      (role === "ALL" || x.role === role) &&
      `${x.name} ${x.email} ${x.phone} ${x.role}`.toLowerCase().includes(q.toLowerCase())
  );

  async function save(e) {
    e.preventDefault();
    setError("");
    const raw = Object.fromEntries(new FormData(e.target));
    const name = (raw.name || "").trim();
    const phone = (raw.phone || "").trim();
    const email = (raw.email || "").trim();
    const password = raw.password || "";
    const confirmPassword = raw.confirmPassword || "";

    if (name.length < 2 || name.length > 100) {
      return setError("Name must be between 2 and 100 characters.");
    }
    if (!isValidIndianPhone(phone)) {
      return setError("Please enter a valid 10-digit Indian phone number (e.g. +91 9876543210).");
    }
    if (modal.mode === "add") {
      if (!isValidEmail(email)) {
        return setError("Please enter a valid email address.");
      }
      if (!password.trim() || password.trim().length < 6) {
        return setError("Password must be at least 6 non-whitespace characters.");
      }
      if (password !== confirmPassword) {
        return setError("Password and Confirm Password do not match.");
      }
    }

    const body = { name, phone };
    if (modal.mode === "add") {
      body.role = raw.role;
      body.email = email;
      body.password = password;
    }

    try {
      if (modal.mode === "add") await api.post("/users/staff", body);
      else await api.put(`/users/${modal.item._id}`, body);
      setModal(null);
      await load();
    } catch (e) {
      setError(e.response?.data?.message || "Request failed");
    }
  }

  async function del(id) {
    if (confirm("Delete this user?")) {
      try {
        await api.delete(`/users/${id}`);
        await load();
      } catch (e) {
        alert(e.response?.data?.message || "Delete failed");
      }
    }
  }

  return (
    <>
      <PageHead title="Customers & Staff" subtitle="Manage every user account from one place.">
        <button className="primary" onClick={() => { setError(""); setModal({ mode: "add" }); }}>
          <Plus size={18} /> Add Staff
        </button>
      </PageHead>
      <div className="toolbar">
        <SearchBox value={q} onChange={setQ} placeholder="Search name, email, phone…" />
        <select value={role} onChange={(e) => setRole(e.target.value)}>
          <option value="ALL">All roles</option>
          <option value="USER">Customers</option>
          <option value="MECHANIC">Mechanics</option>
          <option value="ADMIN">Admins</option>
        </select>
      </div>
      <div className="notice-box">
        <b>Staff & Role Policy:</b> Only Admin can add Mechanic or Admin accounts via <code>POST /api/users/staff</code> or <code>POST /api/mechanics</code>. Customers registered as <code>USER</code> cannot be promoted to Mechanic or Admin.
      </div>
      {!modal && <ErrorBox error={error} />}
      <div className="panel">
        <div className="table-wrap">
          {loading ? (
            <div className="empty"><div>…</div><b>Loading users</b></div>
          ) : (
            <>
              <table>
                <thead>
                  <tr><th>User</th><th>Phone</th><th>Role</th><th>Created</th><th></th></tr>
                </thead>
                <tbody>
                  {filtered.map((x) => (
                    <tr key={x._id}>
                      <td><b>{x.name}</b><small>{x.email}</small></td>
                      <td>{x.phone}</td>
                      <td><Badge type={x.role}>{x.role}</Badge></td>
                      <td>{new Date(x.createdAt).toLocaleDateString()}</td>
                      <td className="row-actions">
                        <button className="icon-btn" onClick={() => { setError(""); setModal({ mode: "edit", item: x }); }}>
                          <Edit2 size={16} />
                        </button>
                        <button className="icon-btn danger" onClick={() => del(x._id)}>
                          <Trash2 size={16} />
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {!filtered.length && <Empty />}
            </>
          )}
        </div>
      </div>
      {modal && (
        <Modal title={modal.mode === "add" ? "Create Staff" : "Edit User"} onClose={() => { setError(""); setModal(null); }}>
          <form onSubmit={save} className="form-grid">
            <Field label="Name" name="name" defaultValue={modal.item?.name || ""} minLength="2" maxLength="100" required />
            <Field label="Phone" name="phone" type="tel" defaultValue={modal.item?.phone || ""} placeholder="+91 9876543210" required />
            <Field label="Email" name="email" type="email" defaultValue={modal.item?.email || ""} required disabled={modal.mode === "edit"} />
            {modal.mode === "add" && (
              <>
                <Field label="Password" name="password" type="password" minLength="6" maxLength="100" required />
                <Field label="Confirm Password" name="confirmPassword" type="password" minLength="6" maxLength="100" required />
              </>
            )}
            {modal.mode === "add" ? (
              <Select label="Role" name="role" defaultValue="MECHANIC">
                <option value="MECHANIC">MECHANIC</option>
                <option value="ADMIN">ADMIN</option>
              </Select>
            ) : (
              <Field
                label="Role (Locked — Customer cannot become Mechanic/Admin)"
                name="roleDisplay"
                value={modal.item?.role || "USER"}
                disabled
              />
            )}
            <ErrorBox error={error} />
            <div className="modal-actions">
              <button type="button" className="secondary" onClick={() => { setError(""); setModal(null); }}>Cancel</button>
              <button className="primary">Save changes</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
