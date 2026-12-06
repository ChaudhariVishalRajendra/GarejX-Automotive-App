const mongoose = require("mongoose");

const storeOrderSchema = new mongoose.Schema(
  {
    user: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true },
    items: {
      type: [
        {
          name: { type: String, required: true, trim: true, maxlength: 140 },
          category: { type: String, default: "Accessories", trim: true },
          price: { type: Number, required: true, min: 0 },
          quantity: { type: Number, required: true, min: 1 },
          total: { type: Number, required: true, min: 0 }
        }
      ],
      validate: {
        validator: (v) => Array.isArray(v) && v.length > 0,
        message: "Order must contain at least one item"
      }
    },
    totalAmount: { type: Number, required: true, min: 1 },
    paymentStatus: { type: String, enum: ["PENDING", "PAID"], default: "PAID" },
    paymentMethod: { type: String, enum: ["RAZORPAY", "WALLET", "COD"], default: "RAZORPAY" },
    razorpayPaymentId: { type: String, default: "" },
    status: { type: String, enum: ["PLACED", "SHIPPED", "DELIVERED", "CANCELLED"], default: "PLACED" }
  },
  { timestamps: true }
);

module.exports = mongoose.model("StoreOrder", storeOrderSchema);
