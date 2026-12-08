import React, { useEffect, useState } from "react";
import api from "../api";
import { PageHead, SearchBox, Modal, Select, Badge, Empty, ErrorBox } from "../components/UI";
import { UserCog, RefreshCw, Trash2 } from "lucide-react";

const ASSIGN_BLOCKED_STATUSES = ["ACCEPTED", "IN_PROGRESS", "COMPLETED", "HANDED_OVER", "CANCELLED"];

function getIstDayKey(dateInput) {
  const d = new Date(dateInput);
  if (Number.isNaN(d.getTime())) return "";
  return new Date(d.getTime() + 5.5 * 60 * 60 * 1000).toISOString().slice(0, 10);
}

function isPastAppointmentDate(dateInput) {
  const apptDay = getIstDayKey(dateInput);
  const todayDay = getIstDayKey(new Date());
  return Boolean(apptDay && todayDay && apptDay < todayDay);
}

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
    if (isPastAppointmentDate(modal?.appointmentDate)) {
      return setError("Cannot assign a mechanic to a past-date appointment.");
    }
    if (ASSIGN_BLOCKED_STATUSES.includes(modal?.status)) {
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

  async function markHandedOver(appt) {
    if (!confirm(`Confirm car handover for ${appt.vehicle?.vehicleNumber || "vehicle"} to ${appt.customer?.name || "customer"}?`)) {
      return;
    }
    setError("");
    try {
      await api.put(`/appointments/${appt._id}`, { status: "HANDED_OVER" });
      await load();
    } catch (e) {
      setError(e.response?.data?.message || "Failed to update handover status");
    }
  }

  async function removeAppointment(appt) {
    if (!confirm(`Delete ${appt.customer?.name || "customer"}'s ${appt.service?.name || "service"} booking permanently?`)) {
      return;
    }
    setError("");
    try {
      await api.delete(`/appointments/${appt._id}`);
      await load();
    } catch (e) {
      setError(e.response?.data?.message || "Delete failed");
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
                      const isPast = isPastAppointmentDate(a.appointmentDate);
                      const isLocked = ASSIGN_BLOCKED_STATUSES.includes(a.status) || isPast;
                      const lockReason = isPast
                        ? "Past date — mechanic cannot be assigned"
                        : ASSIGN_BLOCKED_STATUSES.includes(a.status)
                          ? `Cannot assign on ${a.status} appointment`
                          : "Assign mechanic";
                      return (
                        <tr key={a._id}>
                          <td><b>{a.customer?.name || "—"}</b><small>{a.customer?.phone || a.customer?.email || ""}</small></td>
                          <td><b>{a.vehicle?.vehicleNumber || "—"}</b><small>{a.service?.name || "—"}</small></td>
                          <td>
                            {new Date(a.appointmentDate).toLocaleDateString()}
                            {a.timeSlot && <small>{a.timeSlot}</small>}
                            {isPast && <small style={{ color: "#bd4352" }}>Past Date</small>}
                          </td>
                          <td>{a.mechanic?.name || <span className="muted">Unassigned</span>}</td>
                          <td>
                            <Badge type={a.status}>{a.status.replaceAll("_", " ")}</Badge>
                            {a.rating && <small style={{ color: "#147d4e", fontWeight: 700 }}>{a.rating}★ {a.reviewComment || ""}</small>}
                            {a.mechanicNotes && <small>{a.mechanicNotes}</small>}
                          </td>
                          <td className="row-actions">
                            <button
                              className="secondary sm"
                              disabled={isLocked}
                              title={lockReason}
                              onClick={() => { setError(""); setModal(a); }}
                            >
                              <UserCog size={15} /> Assign
                            </button>
                            {a.status === "COMPLETED" && (
                              <button
                                className="primary sm"
                                title="Mark vehicle handed over to customer"
                                onClick={() => markHandedOver(a)}
                              >
                                Hand Over
                              </button>
                            )}
                            <button
                              className="icon-btn danger"
                              title="Delete service appointment"
                              onClick={() => removeAppointment(a)}
                            >
                              <Trash2 size={15} />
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
