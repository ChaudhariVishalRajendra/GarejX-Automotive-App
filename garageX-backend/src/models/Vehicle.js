const mongoose = require("mongoose");
const { isValidVehicleNumber, isValidManufacturingYear } = require("../utils/validators");

const vehicleSchema = new mongoose.Schema(
  {
    user: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true },
    vehicleNumber: {
      type: String,
      required: true,
      trim: true,
      uppercase: true,
      validate: { validator: isValidVehicleNumber, message: "Invalid Indian vehicle registration number (e.g. MH12AB1234)" }
    },
    brand: { type: String, required: true, trim: true, minlength: 2, maxlength: 60 },
    model: { type: String, required: true, trim: true, minlength: 1, maxlength: 60 },
    fuelType: { type: String, enum: ["PETROL", "DIESEL", "CNG", "ELECTRIC", "HYBRID"], required: true },
    transmission: { type: String, enum: ["MANUAL", "AUTOMATIC"], default: "MANUAL" },
    carImageUrl: { type: String, default: "" },
    manufacturingYear: {
      type: Number,
      validate: {
        validator: (v) => v === undefined || v === null || isValidManufacturingYear(v),
        message: "Manufacturing year must be between 1980 and next year"
      }
    },
    kilometers: { type: Number, default: 0, min: 0, max: 2000000 },
    insuranceExpiryDate: { type: Date, default: null },
    pucExpiryDate: { type: Date, default: null },
    nextServiceDate: { type: Date, default: null }
  },
  { timestamps: true }
);

vehicleSchema.index({ vehicleNumber: 1 }, { unique: true });

module.exports = mongoose.model("Vehicle", vehicleSchema);
