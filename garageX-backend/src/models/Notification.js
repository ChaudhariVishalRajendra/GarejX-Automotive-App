const mongoose = require("mongoose");

const notificationSchema = new mongoose.Schema(
  {
    user: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true, index: true },
    title: { type: String, required: true, trim: true, maxlength: 140 },
    message: { type: String, required: true, trim: true, maxlength: 500 },
    type: {
      type: String,
      enum: ["BOOKING", "PAYMENT", "BILL", "SOS", "JOB", "SYSTEM"],
      default: "SYSTEM"
    },
    referenceId: { type: String, default: "", trim: true },
    isRead: { type: Boolean, default: false },
    deliveredToDevice: { type: Boolean, default: false }
  },
  { timestamps: true }
);

notificationSchema.index({ user: 1, createdAt: -1 });
notificationSchema.index({ user: 1, deliveredToDevice: 1 });

module.exports = mongoose.model("Notification", notificationSchema);
