import React, { useEffect, useState } from "react";
import api from "../api";
import { PageHead, Modal, Field, Select, Badge, Empty, ErrorBox } from "../components/UI";
import { Plus, Trash2, Power } from "lucide-react";

export default function CouponsPage() {
  const [coupons, setCoupons] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [showAdd, setShowAdd] = useState(false);

  async function load() {
    setLoading(true);
    setError("");
    try {
      const res = await api.get("/coupons");
      setCoupons(res.data.coupons || []);
    } catch (e) {
      setError(e.response?.data?.message || "Unable to load coupons");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function createCoupon(e) {
    e.preventDefault();
    setError("");
    const raw = Object.fromEntries(new FormData(e.target));
    try {
      await api.post("/coupons", {
        code: raw.code,
        description: raw.description,
        discountType: raw.discountType,
        discountValue: Number(raw.discountValue),
        minOrderAmount: Number(raw.minOrderAmount || 0),
        maxDiscount: Number(raw.maxDiscount || 0)
      });
      setShowAdd(false);
      await load();
    } catch (err) {
      setError(err.response?.data?.message || "Failed to create coupon");
    }
  }

  async function toggle(id) {
    try {
      await api.patch(`/coupons/${id}/toggle`);
      await load();
    } catch (err) {
      setError(err.response?.data?.message || "Failed to toggle coupon");
    }
  }

  async function remove(id) {
    if (!confirm("Delete this coupon?")) return;
    try {
      await api.delete(`/coupons/${id}`);
      await load();
    } catch (err) {
      setError(err.response?.data?.message || "Failed to delete coupon");
    }
  }

  return (
    <>
      <PageHead title="Coupons & Offers" subtitle="Create discount codes for Bookings and GoStore.">
        <button className="primary" onClick={() => { setError(""); setShowAdd(true); }}>
          <Plus size={18} /> Add Coupon
        </button>
      </PageHead>
      {!showAdd && <ErrorBox error={error} />}
      <div className="panel">
        <div className="table-wrap">
          {loading ? (
            <div className="empty"><div>…</div><b>Loading coupons</b></div>
          ) : coupons.length ? (
            <table>
              <thead>
                <tr><th>Code</th><th>Discount</th><th>Min Order</th><th>Status</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {coupons.map((c) => (
                  <tr key={c._id}>
                    <td><b>{c.code}</b><small>{c.description || "Promo discount"}</small></td>
                    <td>{c.discountType === "PERCENT" ? `${c.discountValue}% (Max ₹${c.maxDiscount || c.discountValue})` : `₹${c.discountValue} FLAT`}</td>
                    <td>₹{c.minOrderAmount || 0}</td>
                    <td><Badge type={c.isActive ? "completed" : "cancelled"}>{c.isActive ? "ACTIVE" : "PAUSED"}</Badge></td>
                    <td className="row-actions">
                      <button className="secondary sm" onClick={() => toggle(c._id)}>
                        <Power size={14} /> {c.isActive ? "Pause" : "Activate"}
                      </button>
                      <button className="icon-btn danger" onClick={() => remove(c._id)}>
                        <Trash2 size={15} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <Empty text="No coupons created yet" />
          )}
        </div>
      </div>

      {showAdd && (
        <Modal title="Create Coupon Code" onClose={() => setShowAdd(false)}>
          <form onSubmit={createCoupon} className="form-grid">
            <Field label="Coupon Code" name="code" placeholder="e.g. SAVE250" minLength="3" maxLength="24" required />
            <Field label="Description" name="description" placeholder="Flat Rs. 250 off on periodic service" />
            <Select label="Discount Type" name="discountType" defaultValue="FLAT">
              <option value="FLAT">FLAT (₹)</option>
              <option value="PERCENT">PERCENT (%)</option>
            </Select>
            <Field label="Discount Value" name="discountValue" type="number" min="1" required />
            <Field label="Min Order Amount (₹)" name="minOrderAmount" type="number" min="0" defaultValue="500" />
            <Field label="Max Discount Cap (₹, for %)" name="maxDiscount" type="number" min="0" defaultValue="500" />
            <ErrorBox error={error} />
            <div className="modal-actions">
              <button type="button" className="secondary" onClick={() => setShowAdd(false)}>Cancel</button>
              <button className="primary">Create Coupon</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
