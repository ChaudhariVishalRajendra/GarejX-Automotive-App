import React, { useEffect, useState } from "react";
import api from "../api";
import { PageHead, SearchBox, Modal, Field, Textarea, Badge, Empty, ErrorBox } from "../components/UI";
import { Plus, Edit2, Trash2 } from "lucide-react";
import { parseFiniteNumber } from "../utils/validators";

export default function ServicesPage() {
  const [d, setD] = useState([]);
  const [q, setQ] = useState("");
  const [modal, setModal] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  async function load() {
    setLoading(true);
    try {
      const r = await api.get("/services");
      setD(r.data.services || []);
    } catch (e) {
      setError(e.response?.data?.message || "Unable to load services");
    } finally {
      setLoading(false);
    }
  }
  useEffect(() => { load(); }, []);

  const f = d.filter((x) => `${x.name} ${x.description}`.toLowerCase().includes(q.toLowerCase()));

  async function save(e) {
    e.preventDefault();
    setError("");
    const raw = Object.fromEntries(new FormData(e.target));
    const name = (raw.name || "").trim();
    const description = (raw.description || "").trim();
    const price = parseFiniteNumber(raw.price);
    const estimatedTime = parseFiniteNumber(raw.estimatedTime);

    if (name.length < 2 || name.length > 120) {
      return setError("Service name must be between 2 and 120 characters.");
    }
    if (Number.isNaN(price) || price < 0 || price > 1000000) {
      return setError("Price must be a valid number between ₹0 and ₹10,00,000.");
    }
    if (!Number.isInteger(estimatedTime) || estimatedTime < 1 || estimatedTime > 1440) {
      return setError("Estimated time must be a whole number between 1 and 1440 minutes.");
    }
    if (description.length > 500) {
      return setError("Description cannot exceed 500 characters.");
    }

    const b = { name, description, price, estimatedTime, isActive: raw.isActive === "true" };
    try {
      if (modal.mode === "add") await api.post("/services", b);
      else await api.put(`/services/${modal.item._id}`, b);
      setModal(null);
      await load();
    } catch (e) {
      setError(e.response?.data?.message || "Request failed");
    }
  }

  async function del(id) {
    if (!confirm("Delete this service?")) return;
    try {
      await api.delete(`/services/${id}`);
      await load();
    } catch (e) {
      alert(e.response?.data?.message || "Delete failed");
    }
  }

  return (
    <>
      <PageHead title="Services" subtitle="Control your workshop service catalogue.">
        <button className="primary" onClick={() => { setError(""); setModal({ mode: "add" }); }}>
          <Plus size={18} /> Add Service
        </button>
      </PageHead>
      <div className="toolbar">
        <SearchBox value={q} onChange={setQ} placeholder="Search services…" />
      </div>
      {!modal && <ErrorBox error={error} />}
      {loading ? (
        <div className="panel"><div className="empty"><div>…</div><b>Loading services</b></div></div>
      ) : (
        <div className="service-grid">
          {f.map((x) => (
            <div className="service-card" key={x._id}>
              <div className="service-top">
                <div className="service-icon">W</div>
                <Badge type={x.isActive ? "PAID" : "CANCELLED"}>{x.isActive ? "ACTIVE" : "INACTIVE"}</Badge>
              </div>
              <h3>{x.name}</h3>
              <p>{x.description || "No description"}</p>
              <div className="service-meta">
                <b>₹{Number(x.price).toLocaleString()}</b>
                <span>{x.estimatedTime} min</span>
              </div>
              <div className="card-actions">
                <button className="secondary" onClick={() => { setError(""); setModal({ mode: "edit", item: x }); }}>
                  <Edit2 size={15} /> Edit
                </button>
                <button className="icon-btn danger" onClick={() => del(x._id)}>
                  <Trash2 size={16} />
                </button>
              </div>
            </div>
          ))}
          {!f.length && <div className="panel"><Empty /></div>}
        </div>
      )}
      {modal && (
        <Modal title={modal.mode === "add" ? "Add Service" : "Edit Service"} onClose={() => { setError(""); setModal(null); }}>
          <form onSubmit={save} className="form-grid">
            <Field label="Service name" name="name" defaultValue={modal.item?.name || ""} minLength="2" maxLength="120" required />
            <Field label="Price (₹)" name="price" type="number" step="0.01" min="0" max="1000000" defaultValue={modal.item?.price ?? 0} required />
            <Field label="Estimated time (minutes)" name="estimatedTime" type="number" min="1" max="1440" defaultValue={modal.item?.estimatedTime ?? 60} required />
            <Textarea label="Description" name="description" maxLength="500" defaultValue={modal.item?.description || ""} />
            <SelectLike label="Status" name="isActive" defaultValue={String(modal.item?.isActive ?? true)}>
              <option value="true">Active</option>
              <option value="false">Inactive</option>
            </SelectLike>
            <ErrorBox error={error} />
            <div className="modal-actions">
              <button type="button" className="secondary" onClick={() => { setError(""); setModal(null); }}>Cancel</button>
              <button className="primary">Save service</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}

function SelectLike({ label, children, ...p }) {
  return <label className="field"><span>{label}</span><select {...p}>{children}</select></label>;
}
