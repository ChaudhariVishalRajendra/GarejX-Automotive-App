import React, { useEffect, useState } from "react";
import api from "../api";
import { PageHead, SearchBox, Modal, Select, Badge, Empty, ErrorBox, Field } from "../components/UI";
import { Plus, IndianRupee } from "lucide-react";
import { parseFiniteNumber } from "../utils/validators";

export default function BillsPage() {
  const [d, setD] = useState([]);
  const [apps, setApps] = useState([]);
  const [q, setQ] = useState("");
  const [modal, setModal] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  async function load() {
    setLoading(true);
    try {
      const [b, a] = await Promise.all([api.get("/bills"), api.get("/appointments")]);
      setD(b.data.bills || []);
      setApps(a.data.appointments || []);
    } catch (e) {
      setError(e.response?.data?.message || "Unable to load bills");
    } finally {
      setLoading(false);
    }
  }
  useEffect(() => { load(); }, []);

  const f = d.filter((x) => `${x.customer?.name || ""} ${x.paymentStatus} ${x.paymentMethod}`.toLowerCase().includes(q.toLowerCase()));

  async function pay(e, bill) {
    e.preventDefault();
    const b = Object.fromEntries(new FormData(e.target));
    if (bill.paymentStatus === "PAID") {
      if (b.paymentStatus === "PENDING") return alert("A PAID bill cannot be reverted to PENDING.");
      if (b.paymentStatus === "PAID") return alert("This bill is already marked as PAID.");
    }
    try {
      await api.patch(`/bills/${bill._id}/payment`, b);
      await load();
    } catch (e) {
      alert(e.response?.data?.message || "Payment update failed");
    }
  }

  async function create(e) {
    e.preventDefault();
    setError("");
    const fData = new FormData(e.target);
    const appointment = fData.get("appointment");
    const itemName = (fData.get("itemName") || "").toString().trim();
    const quantity = parseFiniteNumber(fData.get("quantity"));
    const price = parseFiniteNumber(fData.get("price"));
    const tax = fData.get("tax") === "" ? 0 : parseFiniteNumber(fData.get("tax"));
    const discount = fData.get("discount") === "" ? 0 : parseFiniteNumber(fData.get("discount"));

    if (!appointment) return setError("Please select an appointment.");
    if (itemName.length < 1 || itemName.length > 120) return setError("Item / service name is required (max 120 chars).");
    if (!Number.isInteger(quantity) || quantity < 1) return setError("Quantity must be a whole number of at least 1.");
    if (Number.isNaN(price) || price < 0) return setError("Price must be ₹0 or greater.");
    if (Number.isNaN(tax) || tax < 0) return setError("Tax cannot be negative.");
    if (Number.isNaN(discount) || discount < 0) return setError("Discount cannot be negative.");

    const subtotal = quantity * price;
    if (discount > subtotal + tax) {
      return setError("Discount cannot exceed subtotal plus tax (grand total cannot be negative).");
    }

    const body = {
      appointment,
      tax,
      discount,
      paymentMethod: fData.get("paymentMethod"),
      items: [{ name: itemName, quantity, price }]
    };

    try {
      await api.post("/bills", body);
      setModal(null);
      await load();
    } catch (e) {
      setError(e.response?.data?.message || "Bill creation failed");
    }
  }

  return (
    <>
      <PageHead title="Bills & Payments" subtitle="Create bills and track payment status.">
        <button className="primary" onClick={() => { setError(""); setModal(true); }}>
          <Plus size={18} /> Create Bill
        </button>
      </PageHead>
      <div className="toolbar">
        <SearchBox value={q} onChange={setQ} placeholder="Search customer or payment…" />
      </div>
      {!modal && <ErrorBox error={error} />}
      <div className="panel">
        <div className="table-wrap">
          {loading ? (
            <div className="empty"><div>…</div><b>Loading bills</b></div>
          ) : (
            <>
              <table>
                <thead>
                  <tr><th>Customer</th><th>Bill date</th><th>Subtotal</th><th>Total</th><th>Payment</th><th>Update</th></tr>
                </thead>
                <tbody>
                  {f.map((b) => (
                    <tr key={b._id}>
                      <td><b>{b.customer?.name || "—"}</b><small>{b.customer?.phone || ""}</small></td>
                      <td>{new Date(b.createdAt).toLocaleDateString()}</td>
                      <td>₹{Number(b.subtotal).toLocaleString()}</td>
                      <td><strong>₹{Number(b.grandTotal).toLocaleString()}</strong></td>
                      <td><Badge type={b.paymentStatus}>{b.paymentStatus}</Badge><small>{b.paymentMethod}</small></td>
                      <td>
                        <form className="inline-form" onSubmit={(e) => pay(e, b)}>
                          <select name="paymentStatus" defaultValue={b.paymentStatus} disabled={b.paymentStatus === "PAID"}>
                            <option>PENDING</option>
                            <option>PAID</option>
                          </select>
                          <select name="paymentMethod" defaultValue={b.paymentMethod} disabled={b.paymentStatus === "PAID"}>
                            <option>CASH</option>
                            <option>UPI</option>
                            <option>CARD</option>
                            <option>OTHER</option>
                          </select>
                          <button className="secondary sm" disabled={b.paymentStatus === "PAID"}>
                            {b.paymentStatus === "PAID" ? "Paid" : "Save"}
                          </button>
                        </form>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {!f.length && <Empty text="No bills found" />}
            </>
          )}
        </div>
      </div>
      {modal && (
        <Modal title="Create bill" onClose={() => { setError(""); setModal(false); }}>
          <form onSubmit={create} className="form-grid">
            <Select label="Appointment" name="appointment" required>
              <option value="">Select appointment…</option>
              {apps
                .filter((a) => !["CANCELLED", "REJECTED"].includes(a.status))
                .map((a) => (
                  <option key={a._id} value={a._id}>
                    {a.customer?.name || "Customer"} · {a.vehicle?.vehicleNumber || "Vehicle"} · {a.service?.name || "Service"}
                  </option>
                ))}
            </Select>
            <Field label="Item / service" name="itemName" placeholder="Service or parts" maxLength="120" required />
            <Field label="Quantity" name="quantity" type="number" min="1" step="1" defaultValue="1" required />
            <Field label="Price (₹)" name="price" type="number" min="0" step="0.01" required />
            <Field label="Tax (₹)" name="tax" type="number" min="0" step="0.01" defaultValue="0" />
            <Field label="Discount (₹)" name="discount" type="number" min="0" step="0.01" defaultValue="0" />
            <Select label="Payment method" name="paymentMethod">
              <option>CASH</option>
              <option>UPI</option>
              <option>CARD</option>
              <option>OTHER</option>
            </Select>
            <ErrorBox error={error} />
            <div className="modal-actions">
              <button type="button" className="secondary" onClick={() => { setError(""); setModal(false); }}>Cancel</button>
              <button className="primary"><IndianRupee size={16} /> Create bill</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
