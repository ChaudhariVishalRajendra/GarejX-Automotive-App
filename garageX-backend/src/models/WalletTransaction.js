const mongoose = require("mongoose");

const walletTransactionSchema = new mongoose.Schema(
  {
    user: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true },
    amount: { type: Number, required: true, min: 1 },
    type: { type: String, enum: ["CREDIT", "DEBIT"], required: true },
    description: { type: String, required: true, trim: true, maxlength: 200 },
    referenceId: { type: String, default: "" }
  },
  { timestamps: true }
);

module.exports = mongoose.model("WalletTransaction", walletTransactionSchema);
