import React, { useEffect, useState } from "react";
import api from "../api";
import { PageHead, SearchBox, Modal, Field, Badge, Empty, ErrorBox } from "../components/UI";
import { Plus } from "lucide-react";
import { isValidEmail, isValidIndianPhone } from "../utils/validators";

export default function MechanicsPage() {
  const [d, setD] = useState([]);
  const [q, setQ] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [showAdd, setShowAdd] = useState(false);

  async function load() {
    setLoading(true);
    try {
      const r = await api.get("/mechanics");
      setD(r.data.mechanics || []);
    } catch (e) {
      setError(e.response?.data?.message || "Unable to load mechanics");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function addMechanic(e) {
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
    if (!isValidEmail(email)) {
      return setError("Please enter a valid email address.");
    }
    if (!password.trim() || password.trim().length < 6) {
      return setError("Password must be at least 6 non-whitespace characters.");
    }
    if (password !== confirmPassword) {
      return setError("Password and Confirm Password do not match.");
    }

    try {
      await api.post("/mechanics", { name, phone, email, password });
      setShowAdd(false);
      await load();
    } catch (err) {
      setError(err.response?.data?.message || "Failed to add mechanic");
    }
  }

  const f = d.filter((x) => `${x.name} ${x.email} ${x.phone}`.toLowerCase().includes(q.toLowerCase()));

  return (
    <>
      <PageHead title="Mechanics" subtitle="Only Admin can add workshop mechanics.">
        <button className="primary" onClick={() => { setError(""); setShowAdd(true); }}>
          <Plus size={18} /> Add Mechanic
        </button>
      </PageHead>
      <div className="toolbar">
        <SearchBox value={q} onChange={setQ} placeholder="Search mechanics…" />
      </div>
      {!showAdd && <ErrorBox error={error} />}
      {loading ? (
        <div className="panel"><div className="empty"><div>…</div><b>Loading mechanics</b></div></div>
      ) : (
        <div className="card-grid">
          {f.map((x) => (
            <div className="mechanic-card" key={x._id}>
              <div className="avatar xl">{(x.name || "M")[0]}</div>
              <div>
                <h3>{x.name}</h3>
                <p>{x.email}</p>
                <p>{x.phone}</p>
              </div>
              <Badge type="MECHANIC">MECHANIC</Badge>
            </div>
          ))}
          {!f.length && <div className="panel"><Empty text="No mechanics found" /></div>}
        </div>
      )}
      {showAdd && (
        <Modal title="Add New Mechanic" onClose={() => { setError(""); setShowAdd(false); }}>
          <form onSubmit={addMechanic} className="form-grid">
            <Field label="Name" name="name" minLength="2" maxLength="100" placeholder="e.g. Suresh Mechanic" required />
            <Field label="Phone" name="phone" type="tel" placeholder="+91 9876543210" required />
            <Field label="Email" name="email" type="email" placeholder="mechanic@garejx.com" required />
            <Field label="Password" name="password" type="password" minLength="6" maxLength="100" required />
            <Field label="Confirm Password" name="confirmPassword" type="password" minLength="6" maxLength="100" required />
            <ErrorBox error={error} />
            <div className="modal-actions">
              <button type="button" className="secondary" onClick={() => { setError(""); setShowAdd(false); }}>Cancel</button>
              <button className="primary">Create Mechanic</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
