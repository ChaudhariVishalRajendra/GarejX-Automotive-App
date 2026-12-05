import React, { useEffect, useState } from "react";
import api from "../api";
import { PageHead, SearchBox, Modal, Select, Badge, Empty, ErrorBox } from "../components/UI";
import { UserCog, RefreshCw } from "lucide-react";

const TERMINAL_STATUSES = ["COMPLETED", "CANCELLED", "REJECTED"];

export default function AppointmentsPage() {
  const [d, setD] = useState([]);
  const [mechs, setMechs] = useState([]);
  const [q, setQ] = useState("");
  const [modal, setModal] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  async function load() {
    setLoading(true);
    setError("");
    try {
      const [a, m] = await Promise.all([api.get("/appointments"), api.get("/mechanics")]);
      setD(a.data.appointments || []);
      setMechs(m.data.mechanics || []);
    } catch (e) {
      setError(e.response?.data?.message || "Unable to load appointments");
    } finally {
      setLoading(false);
    }
  }
  useEffect(() => { load(); }, []);

  const f = d.filter((a) => `${a.customer?.name || ""} ${a.vehicle?.vehicleNumber || ""} ${a.service?.name || ""} ${a.status}`.toLowerCase().includes(q.toLowerCase()));

  async function assign(e) {
    e.preventDefault();
    setError("");
    if (TERMINAL_STATUSES.includes(modal?.status)) {
      return setError(`Cannot assign a mechanic to a ${modal.status} appointment.`);
    }
    try {
      const mechanicId = new FormData(e.target).get("mechanicId");
      if (!mechanicId) return setError("Please select a mechanic.");
      await api.patch(`/appointments/${modal._id}/assign`, { mechanicId });
      setModal(null);
      await load();
    } catch (e) {
      setError(e.response?.data?.message || "Assignment failed");
    }
  }

  return (
    <>
      <PageHead title="Appointments" subtitle="Review bookings and assign workshop jobs.">
        <button className="secondary" onClick={load} disabled={loading}><RefreshCw size={15} /> Refresh</button>
      </PageHead>
      <div className="toolbar">
        <SearchBox value={q} onChange={setQ} placeholder="Search customer, vehicle, service…" />
      </div>
      {!modal && <ErrorBox error={error} />}
      <div className="panel">
        <div className="table-wrap">
          {loading ? (
            <div className="empty"><div>…</div><b>Loading appointments</b></div>
          ) : (
            <>
              {f.length ? (
                <table>
                  <thead>
                    <tr><th>Customer</th><th>Vehicle / Service</th><th>Date</th><th>Mechanic</th><th>Status</th><th>Actions</th></tr>
                  </thead>
                  <tbody>
                    {f.map((a) => {
                      const isLocked = TERMINAL_STATUSES.includes(a.status);
                      return (
                        <tr key={a._id}>
                          <td><b>{a.customer?.name || "—"}</b><small>{a.customer?.phone || a.customer?.email || ""}</small></td>
                          <td><b>{a.vehicle?.vehicleNumber || "—"}</b><small>{a.service?.name || "—"}</small></td>
                          <td>{new Date(a.appointmentDate).toLocaleString()}</td>
                          <td>{a.mechanic?.name || <span className="muted">Unassigned</span>}</td>
                          <td><Badge type={a.status}>{a.status.replaceAll("_", " ")}</Badge></td>
                          <td>
                            <button
                              className="secondary sm"
                              disabled={isLocked}
                              title={isLocked ? `Cannot assign on ${a.status} appointment` : "Assign mechanic"}
                              onClick={() => { setError(""); setModal(a); }}
                            >
                              <UserCog size={15} /> Assign
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              ) : (
                <Empty text="No appointments found" />
              )}
            </>
          )}
        </div>
      </div>
      {modal && (
        <Modal title="Assign mechanic" onClose={() => { setError(""); setModal(null); }}>
          <div className="appointment-summary">
            <b>{modal.vehicle?.vehicleNumber}</b>
            <span>{modal.customer?.name} · {modal.service?.name}</span>
          </div>
          <form onSubmit={assign}>
            <Select label="Mechanic" name="mechanicId" defaultValue={modal.mechanic?._id || ""} required>
              <option value="">Select mechanic…</option>
              {mechs.map((m) => (
                <option key={m._id} value={m._id}>{m.name} · {m.phone}</option>
              ))}
            </Select>
            <ErrorBox error={error} />
            <div className="modal-actions">
              <button type="button" className="secondary" onClick={() => { setError(""); setModal(null); }}>Cancel</button>
              <button className="primary">Assign mechanic</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
