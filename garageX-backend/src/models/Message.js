const mongoose = require("mongoose");

const messageSchema = new mongoose.Schema(
  {
    appointment: { type: mongoose.Schema.Types.ObjectId, ref: "Appointment", required: true, index: true },
    sender: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true },
    senderName: { type: String, required: true, trim: true },
    senderRole: { type: String, enum: ["USER", "MECHANIC", "ADMIN"], required: true },
    text: { type: String, required: true, trim: true, maxlength: 1000 }
  },
  { timestamps: true }
);

messageSchema.index({ appointment: 1, createdAt: 1 });

module.exports = mongoose.model("Message", messageSchema);
