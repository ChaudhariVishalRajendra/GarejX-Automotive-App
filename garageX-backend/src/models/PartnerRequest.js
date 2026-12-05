const mongoose = require("mongoose");
const { isValidEmail, isValidIndianPhone } = require("../utils/validators");

const partnerRequestSchema = new mongoose.Schema(
  {
    fullName: { type: String, required: true, trim: true, minlength: 2, maxlength: 100 },
    phone: {
      type: String,
      required: true,
      trim: true,
      validate: { validator: isValidIndianPhone, message: "Invalid Indian phone number" }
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
    workshopName: { type: String, required: true, trim: true, minlength: 2, maxlength: 120 },
    city: { type: String, required: true, trim: true, minlength: 2, maxlength: 80 },
    experienceYears: { type: Number, default: 1, min: 0, max: 80 },
    servicesOffered: { type: [String], default: [] },
    status: {
      type: String,
      enum: ["PENDING", "APPROVED", "REJECTED"],
      default: "PENDING"
    }
  },
  { timestamps: true }
);

module.exports = mongoose.model("PartnerRequest", partnerRequestSchema);
