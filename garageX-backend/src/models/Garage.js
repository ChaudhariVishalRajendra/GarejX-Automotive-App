const mongoose = require("mongoose");
const { isValidEmail, isValidIndianPhone, isValidTimeHHMM } = require("../utils/validators");

const garageSchema = new mongoose.Schema(
  {
    name: { type: String, default: "GarejX Garage", trim: true, maxlength: 120 },
    phone: {
      type: String,
      default: "",
      trim: true,
      validate: {
        validator: (v) => !v || isValidIndianPhone(v),
        message: "Invalid Indian phone number"
      }
    },
    email: {
      type: String,
      default: "",
      trim: true,
      validate: {
        validator: (v) => !v || isValidEmail(v),
        message: "Invalid email address"
      }
    },
    address: { type: String, default: "", trim: true, maxlength: 300 },
    openingTime: {
      type: String,
      default: "09:00",
      validate: { validator: isValidTimeHHMM, message: "Opening time must be in HH:MM format" }
    },
    closingTime: {
      type: String,
      default: "19:00",
      validate: { validator: isValidTimeHHMM, message: "Closing time must be in HH:MM format" }
    }
  },
  { timestamps: true }
);

module.exports = mongoose.model("Garage", garageSchema);
