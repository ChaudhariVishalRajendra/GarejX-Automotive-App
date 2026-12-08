const mongoose = require("mongoose");
const Service = require("../models/Service");
const Appointment = require("../models/Appointment");
const { isNonEmptyString, toFiniteNumber } = require("../utils/validators");

async function ensureDefaultServices() {
  const existing = await Service.findOne({ name: "Monsoon Shield Package" });
  if (!existing) {
    await Service.create({
      name: "Monsoon Shield Package",
      description: "40-Point Free Monsoon Checkup + Wiper Blades, Brake & Underbody Seal Inspection",
      price: 1499,
      estimatedTime: 90,
      isActive: true
    });
  }
}

async function getServices(req, res) {
  await ensureDefaultServices();
  const filter = req.user?.role === "ADMIN" ? {} : { isActive: true };
  const services = await Service.find(filter).sort({ name: 1 });
  res.json({ success: true, count: services.length, services });
}

async function getService(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid service ID" });
  const service = await Service.findById(req.params.id);
  if (!service) return res.status(404).json({ success: false, message: "Service not found" });
  res.json({ success: true, service });
}

async function createService(req, res) {
  try {
    const { name, description = "", price, estimatedTime = 60 } = req.body;
    if (!isNonEmptyString(name, 2, 120)) {
      return res.status(400).json({ success: false, message: "Service name must be at least 2 characters" });
    }
    const parsedPrice = toFiniteNumber(price);
    if (Number.isNaN(parsedPrice) || parsedPrice < 0 || parsedPrice > 1000000) {
      return res.status(400).json({ success: false, message: "Price must be between 0 and 1,000,000" });
    }
    const parsedTime = toFiniteNumber(estimatedTime);
    if (!Number.isInteger(parsedTime) || parsedTime < 1 || parsedTime > 1440) {
      return res.status(400).json({ success: false, message: "Estimated time must be an integer between 1 and 1440 minutes" });
    }
    if (typeof description !== "string" || description.trim().length > 500) {
      return res.status(400).json({ success: false, message: "Description must be text up to 500 characters" });
    }

    const service = await Service.create({
      name: name.trim(),
      description: description.trim(),
      price: parsedPrice,
      estimatedTime: parsedTime
    });
    res.status(201).json({ success: true, message: "Service created", service });
  } catch (error) {
    res.status(400).json({ success: false, message: error.message });
  }
}

async function updateService(req, res) {
  try {
    if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid service ID" });

    const service = await Service.findById(req.params.id);
    if (!service) return res.status(404).json({ success: false, message: "Service not found" });

    if (req.body.name !== undefined) {
      if (!isNonEmptyString(req.body.name, 2, 120)) return res.status(400).json({ success: false, message: "Invalid service name" });
      service.name = req.body.name.trim();
    }
    if (req.body.description !== undefined) {
      if (typeof req.body.description !== "string" || req.body.description.trim().length > 500) {
        return res.status(400).json({ success: false, message: "Invalid description" });
      }
      service.description = req.body.description.trim();
    }
    if (req.body.price !== undefined) {
      const parsedPrice = toFiniteNumber(req.body.price);
      if (Number.isNaN(parsedPrice) || parsedPrice < 0 || parsedPrice > 1000000) {
        return res.status(400).json({ success: false, message: "Price must be between 0 and 1,000,000" });
      }
      service.price = parsedPrice;
    }
    if (req.body.estimatedTime !== undefined) {
      const parsedTime = toFiniteNumber(req.body.estimatedTime);
      if (!Number.isInteger(parsedTime) || parsedTime < 1 || parsedTime > 1440) {
        return res.status(400).json({ success: false, message: "Estimated time must be an integer between 1 and 1440 minutes" });
      }
      service.estimatedTime = parsedTime;
    }
    if (req.body.isActive !== undefined) {
      if (typeof req.body.isActive !== "boolean") return res.status(400).json({ success: false, message: "isActive must be boolean" });
      service.isActive = req.body.isActive;
    }

    await service.save();
    res.json({ success: true, message: "Service updated", service });
  } catch (error) {
    res.status(400).json({ success: false, message: error.message });
  }
}

async function deleteService(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid service ID" });

  const activeAppt = await Appointment.findOne({
    service: req.params.id,
    status: { $in: ["PENDING", "CONFIRMED", "ASSIGNED", "IN_PROGRESS"] }
  });
  if (activeAppt) {
    return res.status(409).json({ success: false, message: "Cannot delete a service linked to active appointments" });
  }

  const service = await Service.findByIdAndDelete(req.params.id);
  if (!service) return res.status(404).json({ success: false, message: "Service not found" });
  res.json({ success: true, message: "Service deleted" });
}

module.exports = { getServices, getService, createService, updateService, deleteService };
