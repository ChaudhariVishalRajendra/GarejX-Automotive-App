import React, { useEffect, useState } from "react";
import api from "../api";
import { PageHead, Badge, Empty, ErrorBox } from "../components/UI";
import { RefreshCw, MapPin } from "lucide-react";

export default function StoreOrdersPage() {
  const [orders, setOrders] = useState([]);
  const [sosList, setSosList] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  async function load() {
    setLoading(true);
    setError("");
    try {
      const [oRes, sRes] = await Promise.all([
        api.get("/payments/all-store-orders"),
        api.get("/sos")
      ]);
      setOrders(oRes.data.orders || []);
      setSosList(sRes.data.sosRequests || []);
    } catch (e) {
      setError(e.response?.data?.message || "Unable to load GoStore orders and SOS alerts");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function updateOrderStatus(id, status) {
    try {
      await api.patch(`/payments/store-orders/${id}/status`, { status });
      await load();
    } catch (e) {
      setError(e.response?.data?.message || "Failed to update order status");
    }
  }

  async function updateSos(id, status) {
    try {
      await api.patch(`/sos/${id}`, { status });
      await load();
    } catch (e) {
      setError(e.response?.data?.message || "Failed to update SOS status");
    }
  }

  return (
    <>
      <PageHead title="GoStore Orders & Emergency SOS" subtitle="Track accessory deliveries and roadside SOS locations.">
        <button className="secondary" onClick={load} disabled={loading}>
          <RefreshCw size={15} /> Refresh
        </button>
      </PageHead>
      <ErrorBox error={error} />

      <div className="panel" style={{ marginBottom: 22 }}>
        <div className="panel-head">
          <div>
            <h3>GoStore Accessory Orders ({orders.length})</h3>
            <p>Update shipping and delivery progress for customer orders.</p>
          </div>
        </div>
        <div className="table-wrap">
          {loading ? (
            <div className="empty"><div>…</div><b>Loading orders</b></div>
          ) : orders.length ? (
            <table>
              <thead>
                <tr><th>Order</th><th>Customer</th><th>Items</th><th>Total / Method</th><th>Status</th><th>Update</th></tr>
              </thead>
              <tbody>
                {orders.map((o) => (
                  <tr key={o._id}>
                    <td><b>#{o._id.slice(-6).toUpperCase()}</b><small>{new Date(o.createdAt).toLocaleDateString()}</small></td>
                    <td><b>{o.user?.name || "Customer"}</b><small>{o.user?.phone || o.user?.email || ""}</small></td>
                    <td>{o.items?.map((i) => `${i.name} x${i.quantity}`).join(", ")}</td>
                    <td><b>₹{o.totalAmount}</b><small>{o.paymentMethod}</small></td>
                    <td><Badge type={o.status === "DELIVERED" ? "completed" : "confirmed"}>{o.status}</Badge></td>
                    <td>
                      <select value={o.status} onChange={(e) => updateOrderStatus(o._id, e.target.value)}>
                        <option value="PLACED">PLACED</option>
                        <option value="SHIPPED">SHIPPED</option>
                        <option value="DELIVERED">DELIVERED</option>
                        <option value="CANCELLED">CANCELLED</option>
                      </select>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <Empty text="No GoStore orders yet" />
          )}
        </div>
      </div>

      <div className="panel">
        <div className="panel-head">
          <div>
            <h3>Emergency Roadside SOS Requests ({sosList.length})</h3>
            <p>View live GPS coordinates from stranded customers.</p>
          </div>
        </div>
        <div className="table-wrap">
          {loading ? (
            <div className="empty"><div>…</div><b>Loading SOS requests</b></div>
          ) : sosList.length ? (
            <table>
              <thead>
                <tr><th>Customer</th><th>Issue</th><th>Location</th><th>Status</th><th>Update</th></tr>
              </thead>
              <tbody>
                {sosList.map((s) => (
                  <tr key={s._id}>
                    <td><b>{s.user?.name || "Customer"}</b><small>{s.phone}</small></td>
                    <td><b>{s.issueType?.replaceAll("_", " ")}</b><small>{s.notes || "No notes"}</small></td>
                    <td>
                      <div>{s.locationName || "Roadside GPS"}</div>
                      <a
                        href={`https://www.google.com/maps?q=${s.latitude},${s.longitude}`}
                        target="_blank"
                        rel="noreferrer"
                        style={{ display: "inline-flex", alignItems: "center", gap: 4, color: "#635bff", fontSize: 11, fontWeight: 700 }}
                      >
                        <MapPin size={12} /> View Map ({Number(s.latitude).toFixed(4)}, {Number(s.longitude).toFixed(4)})
                      </a>
                    </td>
                    <td><Badge type={s.status === "RESOLVED" ? "completed" : "pending"}>{s.status}</Badge></td>
                    <td>
                      <select value={s.status} onChange={(e) => updateSos(s._id, e.target.value)}>
                        <option value="OPEN">OPEN</option>
                        <option value="DISPATCHED">DISPATCHED</option>
                        <option value="RESOLVED">RESOLVED</option>
                        <option value="CANCELLED">CANCELLED</option>
                      </select>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <Empty text="No SOS alerts" />
          )}
        </div>
      </div>
    </>
  );
}
