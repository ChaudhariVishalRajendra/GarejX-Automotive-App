import React, { useEffect, useState } from "react";
import api from "../api";
import { PageHead, Field, Textarea, ErrorBox } from "../components/UI";
import { isValidEmail, isValidIndianPhone, isValidTimeHHMM } from "../utils/validators";

const empty = { name: "", phone: "", email: "", address: "", openingTime: "09:00", closingTime: "19:00" };

export default function GaragePage() {
  const [d, setD] = useState(empty);
  const [msg, setMsg] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const r = await api.get("/garage");
        if (active) setD({ ...empty, ...(r.data.garage || {}) });
      } catch (e) {
        if (active) setError(e.response?.data?.message || "Unable to load garage settings");
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => { active = false; };
  }, []);

  function change(e) {
    setD((v) => ({ ...v, [e.target.name]: e.target.value }));
    setMsg("");
    setError("");
  }

  async function save(e) {
    e.preventDefault();
    setError("");
    setMsg("");

    const name = (d.name || "").trim();
    const phone = (d.phone || "").trim();
    const email = (d.email || "").trim();
    const address = (d.address || "").trim();
    const openingTime = (d.openingTime || "").trim();
    const closingTime = (d.closingTime || "").trim();

    if (name.length < 2 || name.length > 120) {
      return setError("Garage name must be between 2 and 120 characters.");
    }
    if (phone && !isValidIndianPhone(phone)) {
      return setError("Please enter a valid 10-digit Indian phone number.");
    }
    if (email && !isValidEmail(email)) {
      return setError("Please enter a valid email address.");
    }
    if (address.length > 300) {
      return setError("Address cannot exceed 300 characters.");
    }
    if (!isValidTimeHHMM(openingTime) || !isValidTimeHHMM(closingTime)) {
      return setError("Opening and closing times must be in HH:MM format.");
    }
    if (openingTime >= closingTime) {
      return setError("Closing time must be later than opening time.");
    }

    setSaving(true);
    try {
      const r = await api.put("/garage", { name, phone, email, address, openingTime, closingTime });
      setD({ ...empty, ...(r.data.garage || d) });
      setMsg("Garage settings saved successfully.");
    } catch (e) {
      setError(e.response?.data?.message || "Save failed");
    } finally {
      setSaving(false);
    }
  }

  return (
    <>
      <PageHead title="Garage Settings" subtitle="Update the information shown across your garage operations." />
      <div className="settings-layout">
        <form className="panel settings-form" onSubmit={save}>
          <h3>Business profile</h3>
          <p className="muted">These settings are stored by your GarejX backend.</p>
          {loading ? (
            <div className="empty"><div>…</div><b>Loading garage settings</b></div>
          ) : (
            <>
              <Field label="Garage name" name="name" value={d.name} onChange={change} minLength="2" maxLength="120" required />
              <div className="two">
                <Field label="Phone" name="phone" type="tel" value={d.phone} onChange={change} placeholder="+91 9876543210" />
                <Field label="Email" name="email" type="email" value={d.email} onChange={change} />
              </div>
              <Textarea label="Address" name="address" maxLength="300" value={d.address} onChange={change} />
              <div className="two">
                <Field label="Opening time" name="openingTime" type="time" value={d.openingTime} onChange={change} required />
                <Field label="Closing time" name="closingTime" type="time" value={d.closingTime} onChange={change} required />
              </div>
              <ErrorBox error={error} />
              {msg && <div className="success-box">{msg}</div>}
              <button className="primary" disabled={saving}>{saving ? "Saving…" : "Save settings"}</button>
            </>
          )}
        </form>
        <div className="panel info-panel">
          <div className="service-icon">GX</div>
          <h3>GarejX API</h3>
          <p>Your admin panel is connected directly to the backend endpoints supplied in the project.</p>
          <div className="api-row">
            <span>Base URL</span>
            <b>{import.meta.env.VITE_API_URL || "https://garejx-automotive-app.onrender.com/api"}</b>
          </div>
          <div className="api-row">
            <span>Auth</span>
            <b>Bearer JWT</b>
          </div>
        </div>
      </div>
    </>
  );
}
