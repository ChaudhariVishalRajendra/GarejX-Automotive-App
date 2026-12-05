const mongoose = require("mongoose");
const { isValidIndianPhone } = require("../utils/validators");

const sosRequestSchema = new mongoose.Schema(
  {
    user: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true },
    phone: {
      type: String,
      required: true,
      trim: true,
      validate: { validator: isValidIndianPhone, message: "Invalid Indian phone number" }
    },
    latitude: { type: Number, required: true, min: -90, max: 90 },
    longitude: { type: Number, required: true, min: -180, max: 180 },
    locationName: { type: String, default: "", trim: true, maxlength: 200 },
    issueType: {
      type: String,
      enum: ["TOWING", "FLAT_TYRE", "BATTERY_JUMPSTART", "EMERGENCY_FUEL", "OTHER"],
      default: "TOWING"
    },
    notes: { type: String, default: "", trim: true, maxlength: 500 },
    status: {
      type: String,
      enum: ["OPEN", "DISPATCHED", "RESOLVED", "CANCELLED"],
      default: "OPEN"
    }
  },
  { timestamps: true }
);

module.exports = mongoose.model("SOSRequest", sosRequestSchema);
