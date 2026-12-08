const mongoose = require("mongoose");

const appointmentSchema = new mongoose.Schema(
  {
    customer: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true },
    vehicle: { type: mongoose.Schema.Types.ObjectId, ref: "Vehicle", required: true },
    service: { type: mongoose.Schema.Types.ObjectId, ref: "Service", required: true },
    mechanic: { type: mongoose.Schema.Types.ObjectId, ref: "User", default: null },
    appointmentDate: { type: Date, required: true },
    timeSlot: {
      type: String,
      enum: ["09:00 AM - 11:00 AM", "11:00 AM - 01:00 PM", "02:00 PM - 04:00 PM", "04:00 PM - 06:00 PM"],
      default: "09:00 AM - 11:00 AM"
    },
    problemDescription: { type: String, default: "", trim: true, maxlength: 500 },
    status: {
      type: String,
      enum: ["PENDING", "CONFIRMED", "ASSIGNED", "ACCEPTED", "IN_PROGRESS", "COMPLETED", "HANDED_OVER", "CANCELLED", "REJECTED"],
      default: "PENDING"
    },
    handedOverAt: { type: Date, default: null },
    mechanicNotes: { type: String, default: "", trim: true, maxlength: 1000 },
    inspectionChecklist: {
      type: [
        {
          item: { type: String, required: true, trim: true, maxlength: 80 },
          status: { type: String, enum: ["GOOD", "FAIR", "NEEDS_ATTENTION"], default: "GOOD" },
          notes: { type: String, default: "", trim: true, maxlength: 200 }
        }
      ],
      default: []
    },
    rating: { type: Number, min: 1, max: 5, default: null },
    reviewComment: { type: String, default: "", trim: true, maxlength: 500 },
    reviewedAt: { type: Date, default: null },
    estimatedCost: { type: Number, default: 0, min: 0 },
    discountAmount: { type: Number, default: 0, min: 0 },
    couponCode: { type: String, default: "", trim: true },
    finalCost: { type: Number, default: 0, min: 0 },
    paymentStatus: { type: String, enum: ["UNPAID", "ADVANCE_PAID", "PAID"], default: "UNPAID" },
    paidAmount: { type: Number, default: 0, min: 0 },
    paymentId: { type: String, default: "" }
  },
  { timestamps: true }
);

module.exports = mongoose.model("Appointment", appointmentSchema);
