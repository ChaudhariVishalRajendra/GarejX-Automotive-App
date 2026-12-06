const mongoose = require("mongoose");

const billSchema = new mongoose.Schema(
  {
    appointment: { type: mongoose.Schema.Types.ObjectId, ref: "Appointment", required: true, unique: true },
    customer: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true },
    items: {
      type: [
        {
          name: { type: String, required: true, trim: true, maxlength: 120 },
          quantity: { type: Number, required: true, min: 1 },
          price: { type: Number, required: true, min: 0 },
          total: { type: Number, required: true, min: 0 }
        }
      ],
      validate: {
        validator: (v) => Array.isArray(v) && v.length > 0,
        message: "Bill must include at least one item"
      }
    },
    subtotal: { type: Number, default: 0, min: 0 },
    tax: { type: Number, default: 0, min: 0 },
    discount: { type: Number, default: 0, min: 0 },
    grandTotal: { type: Number, default: 0, min: 0 },
    paymentStatus: { type: String, enum: ["PENDING", "PAID"], default: "PENDING" },
    paymentMethod: { type: String, enum: ["CASH", "UPI", "CARD", "RAZORPAY", "WALLET", "OTHER"], default: "CASH" }
  },
  { timestamps: true }
);

module.exports = mongoose.model("Bill", billSchema);
