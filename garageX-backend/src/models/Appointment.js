const mongoose = require("mongoose");

const appointmentSchema = new mongoose.Schema(
  {
    customer: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true },
    vehicle: { type: mongoose.Schema.Types.ObjectId, ref: "Vehicle", required: true },
    service: { type: mongoose.Schema.Types.ObjectId, ref: "Service", required: true },
    mechanic: { type: mongoose.Schema.Types.ObjectId, ref: "User", default: null },
    appointmentDate: { type: Date, required: true },
    problemDescription: { type: String, default: "", trim: true, maxlength: 500 },
    status: {
      type: String,
      enum: ["PENDING", "CONFIRMED", "ASSIGNED", "ACCEPTED", "IN_PROGRESS", "COMPLETED", "CANCELLED", "REJECTED"],
      default: "PENDING"
    },
    mechanicNotes: { type: String, default: "", trim: true, maxlength: 1000 },
    estimatedCost: { type: Number, default: 0, min: 0 },
    finalCost: { type: Number, default: 0, min: 0 },
    paymentStatus: { type: String, enum: ["UNPAID", "ADVANCE_PAID", "PAID"], default: "UNPAID" },
    paidAmount: { type: Number, default: 0, min: 0 },
    paymentId: { type: String, default: "" }
  },
  { timestamps: true }
);

module.exports = mongoose.model("Appointment", appointmentSchema);
