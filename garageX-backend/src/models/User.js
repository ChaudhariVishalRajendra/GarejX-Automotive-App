const mongoose = require("mongoose");
const { isValidEmail, isValidIndianPhone } = require("../utils/validators");

const userSchema = new mongoose.Schema(
  {
    name: { type: String, required: true, trim: true, minlength: 2, maxlength: 100 },
    email: {
      type: String,
      required: true,
      unique: true,
      lowercase: true,
      trim: true,
      validate: { validator: isValidEmail, message: "Invalid email address" }
    },
    phone: {
      type: String,
      required: true,
      trim: true,
      validate: { validator: isValidIndianPhone, message: "Invalid Indian phone number" }
    },
    password: { type: String, required: true, minlength: 6 },
    role: { type: String, enum: ["ADMIN", "MECHANIC", "USER"], default: "USER" },
    address: { type: String, default: "", maxlength: 300 },
    profileImage: { type: String, default: "" },
    activeVehicle: { type: mongoose.Schema.Types.ObjectId, ref: "Vehicle", default: null },
    walletBalance: { type: Number, default: 1500, min: 0 },
    isClubMember: { type: Boolean, default: false },
    referralCode: { type: String, unique: true, sparse: true, uppercase: true, trim: true },
    referredBy: { type: mongoose.Schema.Types.ObjectId, ref: "User", default: null }
  },
  { timestamps: true }
);

module.exports = mongoose.model("User", userSchema);
