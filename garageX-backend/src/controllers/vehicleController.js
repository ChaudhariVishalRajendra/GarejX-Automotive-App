const mongoose = require("mongoose");
const Vehicle = require("../models/Vehicle");
const Appointment = require("../models/Appointment");
const {
  isNonEmptyString,
  isValidVehicleNumber,
  isValidManufacturingYear,
  toFiniteNumber
} = require("../utils/validators");

const FUEL_TYPES = ["PETROL", "DIESEL", "CNG", "ELECTRIC", "HYBRID"];
const TRANSMISSIONS = ["MANUAL", "AUTOMATIC"];

async function createVehicle(req, res) {
  try {
    const {
      vehicleNumber,
      brand,
      model,
      fuelType,
      transmission,
      carImageUrl,
      manufacturingYear,
      kilometers,
      insuranceExpiryDate,
      pucExpiryDate,
      nextServiceDate
    } = req.body;

    if (!isValidVehicleNumber(vehicleNumber)) {
      return res.status(400).json({ success: false, message: "Enter a valid Indian registration number (e.g. MH12AB1234)" });
    }
    if (!isNonEmptyString(brand, 2, 60) || !isNonEmptyString(model, 1, 60)) {
      return res.status(400).json({ success: false, message: "Valid brand and model are required" });
    }
    if (!FUEL_TYPES.includes(fuelType)) {
      return res.status(400).json({ success: false, message: "Invalid fuelType" });
    }
    if (transmission !== undefined && !TRANSMISSIONS.includes(transmission)) {
      return res.status(400).json({ success: false, message: "Invalid transmission type" });
    }
    if (manufacturingYear !== undefined && manufacturingYear !== null && !isValidManufacturingYear(manufacturingYear)) {
      return res.status(400).json({ success: false, message: `Manufacturing year must be between 1980 and ${new Date().getFullYear() + 1}` });
    }

    let parsedKm = 0;
    if (kilometers !== undefined && kilometers !== null && kilometers !== "") {
      parsedKm = toFiniteNumber(kilometers);
      if (Number.isNaN(parsedKm) || parsedKm < 0 || parsedKm > 2000000) {
        return res.status(400).json({ success: false, message: "Odometer kilometers must be between 0 and 2,000,000" });
      }
    }

    const vehicle = await Vehicle.create({
      user: req.user._id,
      vehicleNumber: vehicleNumber.trim().toUpperCase(),
      brand: brand.trim(),
      model: model.trim(),
      fuelType,
      transmission: transmission || "MANUAL",
      carImageUrl: typeof carImageUrl === "string" ? carImageUrl.trim() : "",
      manufacturingYear: manufacturingYear !== undefined && manufacturingYear !== null ? Number(manufacturingYear) : undefined,
      kilometers: parsedKm,
      insuranceExpiryDate: insuranceExpiryDate ? new Date(insuranceExpiryDate) : null,
      pucExpiryDate: pucExpiryDate ? new Date(pucExpiryDate) : null,
      nextServiceDate: nextServiceDate ? new Date(nextServiceDate) : null
    });

    res.status(201).json({ success: true, message: "Vehicle created", vehicle });
  } catch (error) {
    if (error.code === 11000) return res.status(409).json({ success: false, message: "Vehicle number already exists" });
    res.status(400).json({ success: false, message: error.message });
  }
}

async function getVehicles(req, res) {
  const filter = req.user.role === "ADMIN" ? {} : { user: req.user._id };
  const vehicles = await Vehicle.find(filter).populate("user", "name email phone").sort({ createdAt: -1 });
  res.json({ success: true, count: vehicles.length, vehicles });
}

async function getVehicle(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid vehicle ID" });

  const vehicle = await Vehicle.findById(req.params.id).populate("user", "name email phone");
  if (!vehicle) return res.status(404).json({ success: false, message: "Vehicle not found" });

  if (req.user.role !== "ADMIN" && vehicle.user._id.toString() !== req.user._id.toString()) {
    return res.status(403).json({ success: false, message: "Access denied" });
  }

  res.json({ success: true, vehicle });
}

async function updateVehicle(req, res) {
  try {
    if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid vehicle ID" });

    const vehicle = await Vehicle.findById(req.params.id);
    if (!vehicle) return res.status(404).json({ success: false, message: "Vehicle not found" });

    if (req.user.role !== "ADMIN" && vehicle.user.toString() !== req.user._id.toString()) {
      return res.status(403).json({ success: false, message: "Access denied" });
    }

    if (req.body.vehicleNumber !== undefined) {
      if (!isValidVehicleNumber(req.body.vehicleNumber)) {
        return res.status(400).json({ success: false, message: "Enter a valid Indian registration number (e.g. MH12AB1234)" });
      }
      vehicle.vehicleNumber = req.body.vehicleNumber.trim().toUpperCase();
    }
    if (req.body.brand !== undefined) {
      if (!isNonEmptyString(req.body.brand, 2, 60)) return res.status(400).json({ success: false, message: "Invalid brand name" });
      vehicle.brand = req.body.brand.trim();
    }
    if (req.body.model !== undefined) {
      if (!isNonEmptyString(req.body.model, 1, 60)) return res.status(400).json({ success: false, message: "Invalid model name" });
      vehicle.model = req.body.model.trim();
    }
    if (req.body.fuelType !== undefined) {
      if (!FUEL_TYPES.includes(req.body.fuelType)) return res.status(400).json({ success: false, message: "Invalid fuelType" });
      vehicle.fuelType = req.body.fuelType;
    }
    if (req.body.transmission !== undefined) {
      if (!TRANSMISSIONS.includes(req.body.transmission)) return res.status(400).json({ success: false, message: "Invalid transmission" });
      vehicle.transmission = req.body.transmission;
    }
    if (req.body.manufacturingYear !== undefined) {
      if (!isValidManufacturingYear(req.body.manufacturingYear)) {
        return res.status(400).json({ success: false, message: "Invalid manufacturing year" });
      }
      vehicle.manufacturingYear = Number(req.body.manufacturingYear);
    }
    if (req.body.kilometers !== undefined) {
      const parsedKm = toFiniteNumber(req.body.kilometers);
      if (Number.isNaN(parsedKm) || parsedKm < 0 || parsedKm > 2000000) {
        return res.status(400).json({ success: false, message: "Odometer kilometers must be between 0 and 2,000,000" });
      }
      vehicle.kilometers = parsedKm;
    }
    if (req.body.insuranceExpiryDate !== undefined) {
      vehicle.insuranceExpiryDate = req.body.insuranceExpiryDate ? new Date(req.body.insuranceExpiryDate) : null;
    }
    if (req.body.pucExpiryDate !== undefined) {
      vehicle.pucExpiryDate = req.body.pucExpiryDate ? new Date(req.body.pucExpiryDate) : null;
    }
    if (req.body.nextServiceDate !== undefined) {
      vehicle.nextServiceDate = req.body.nextServiceDate ? new Date(req.body.nextServiceDate) : null;
    }

    await vehicle.save();
    res.json({ success: true, message: "Vehicle updated", vehicle });
  } catch (error) {
    if (error.code === 11000) return res.status(409).json({ success: false, message: "Vehicle number already exists" });
    res.status(400).json({ success: false, message: error.message });
  }
}

async function deleteVehicle(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid vehicle ID" });

  const vehicle = await Vehicle.findById(req.params.id);
  if (!vehicle) return res.status(404).json({ success: false, message: "Vehicle not found" });

  if (req.user.role !== "ADMIN" && vehicle.user.toString() !== req.user._id.toString()) {
    return res.status(403).json({ success: false, message: "Access denied" });
  }

  const activeAppt = await Appointment.findOne({
    vehicle: vehicle._id,
    status: { $in: ["PENDING", "CONFIRMED", "ASSIGNED", "ACCEPTED", "IN_PROGRESS"] }
  });
  if (activeAppt) {
    return res.status(409).json({ success: false, message: "Cannot delete a vehicle with active appointments" });
  }

  await vehicle.deleteOne();
  res.json({ success: true, message: "Vehicle deleted" });
}

module.exports = { createVehicle, getVehicles, getVehicle, updateVehicle, deleteVehicle };
