const mongoose = require("mongoose");
const Appointment = require("../models/Appointment");
const Vehicle = require("../models/Vehicle");
const Service = require("../models/Service");
const User = require("../models/User");
const { isValidObjectId, isStartOfTodayOrLater, toFiniteNumber } = require("../utils/validators");
const { createNotification } = require("../utils/notify");

const populate = [
  { path: "customer", select: "name email phone" },
  { path: "vehicle" },
  { path: "service" },
  { path: "mechanic", select: "name email phone" }
];

const ALLOWED_STATUSES = ["PENDING", "CONFIRMED", "ASSIGNED", "IN_PROGRESS", "COMPLETED", "CANCELLED", "REJECTED"];
const TERMINAL_STATUSES = ["COMPLETED", "CANCELLED", "REJECTED"];

async function createAppointment(req, res) {
  try {
    const { vehicle, service, appointmentDate, problemDescription } = req.body;

    if (!vehicle || !service || !appointmentDate) {
      return res.status(400).json({ success: false, message: "vehicle, service and appointmentDate are required" });
    }
    if (!isValidObjectId(vehicle) || !isValidObjectId(service)) {
      return res.status(400).json({ success: false, message: "Valid vehicle and service IDs are required" });
    }

    const parsedDate = new Date(appointmentDate);
    if (Number.isNaN(parsedDate.getTime())) {
      return res.status(400).json({ success: false, message: "Invalid appointmentDate format" });
    }
    if (!isStartOfTodayOrLater(parsedDate)) {
      return res.status(400).json({ success: false, message: "Appointment date cannot be in the past" });
    }

    if (problemDescription !== undefined && typeof problemDescription !== "string") {
      return res.status(400).json({ success: false, message: "problemDescription must be text" });
    }
    if (problemDescription && problemDescription.trim().length > 500) {
      return res.status(400).json({ success: false, message: "problemDescription cannot exceed 500 characters" });
    }

    const vehicleData = await Vehicle.findOne({ _id: vehicle, user: req.user._id });
    if (!vehicleData) return res.status(400).json({ success: false, message: "Vehicle not found for this user" });

    const serviceData = await Service.findOne({ _id: service, isActive: true });
    if (!serviceData) return res.status(400).json({ success: false, message: "Active service not found" });

    // Prevent double-booking the same vehicle on the same calendar day for active bookings
    const dayStart = new Date(parsedDate);
    dayStart.setHours(0, 0, 0, 0);
    const dayEnd = new Date(dayStart);
    dayEnd.setHours(23, 59, 59, 999);

    const existingBooking = await Appointment.findOne({
      vehicle,
      appointmentDate: { $gte: dayStart, $lte: dayEnd },
      status: { $nin: TERMINAL_STATUSES }
    });
    if (existingBooking) {
      return res.status(409).json({
        success: false,
        message: "This vehicle already has an active appointment on the selected date"
      });
    }

    const appointment = await Appointment.create({
      customer: req.user._id,
      vehicle,
      service,
      appointmentDate: parsedDate,
      problemDescription: problemDescription ? problemDescription.trim() : "",
      estimatedCost: serviceData.price
    });

    await appointment.populate(populate);
    await createNotification({
      userId: req.user._id,
      title: "Booking Requested",
      message: `Your ${serviceData.name} booking for ${vehicleData.vehicleNumber} has been received.`,
      type: "BOOKING",
      referenceId: appointment._id
    });
    res.status(201).json({ success: true, message: "Appointment created", appointment });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function getAppointments(req, res) {
  let filter = {};
  if (req.user.role === "USER") filter.customer = req.user._id;
  if (req.user.role === "MECHANIC") filter.mechanic = req.user._id;

  const appointments = await Appointment.find(filter).populate(populate).sort({ appointmentDate: -1 });
  res.json({ success: true, count: appointments.length, appointments });
}

async function getAppointment(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid appointment ID" });

  const appointment = await Appointment.findById(req.params.id).populate(populate);
  if (!appointment) return res.status(404).json({ success: false, message: "Appointment not found" });

  const isOwner = appointment.customer._id.toString() === req.user._id.toString();
  const isMechanic = appointment.mechanic?._id.toString() === req.user._id.toString();
  if (req.user.role === "USER" && !isOwner) return res.status(403).json({ success: false, message: "Access denied" });
  if (req.user.role === "MECHANIC" && !isMechanic) return res.status(403).json({ success: false, message: "Access denied" });

  res.json({ success: true, appointment });
}

async function updateAppointment(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid appointment ID" });

  const appointment = await Appointment.findById(req.params.id);
  if (!appointment) return res.status(404).json({ success: false, message: "Appointment not found" });

  if (TERMINAL_STATUSES.includes(appointment.status)) {
    return res.status(400).json({ success: false, message: `Cannot modify an appointment that is already ${appointment.status}` });
  }

  let allowedFields = [];
  if (req.user.role === "USER") {
    if (appointment.customer.toString() !== req.user._id.toString()) {
      return res.status(403).json({ success: false, message: "Access denied" });
    }
    if (req.body.status && req.body.status !== "CANCELLED") {
      return res.status(403).json({ success: false, message: "User can only cancel an appointment" });
    }
    if (req.body.mechanicNotes !== undefined || req.body.finalCost !== undefined) {
      return res.status(403).json({ success: false, message: "Users cannot modify mechanic notes or final cost" });
    }
    allowedFields = ["appointmentDate", "problemDescription", "status"];
  } else if (req.user.role === "MECHANIC") {
    if (appointment.mechanic?.toString() !== req.user._id.toString()) {
      return res.status(403).json({ success: false, message: "Access denied" });
    }
    if (req.body.status && !["IN_PROGRESS", "COMPLETED"].includes(req.body.status)) {
      return res.status(403).json({ success: false, message: "Mechanic can only update status to IN_PROGRESS or COMPLETED" });
    }
    allowedFields = ["status", "mechanicNotes", "finalCost"];
  } else {
    allowedFields = ["appointmentDate", "problemDescription", "status", "mechanicNotes", "finalCost"];
  }

  if (req.body.status !== undefined && !ALLOWED_STATUSES.includes(req.body.status)) {
    return res.status(400).json({ success: false, message: "Invalid appointment status" });
  }

  if (req.body.appointmentDate !== undefined && allowedFields.includes("appointmentDate")) {
    const newDate = new Date(req.body.appointmentDate);
    if (Number.isNaN(newDate.getTime()) || !isStartOfTodayOrLater(newDate)) {
      return res.status(400).json({ success: false, message: "Appointment date must be a valid future or today date" });
    }
    appointment.appointmentDate = newDate;
  }

  if (req.body.finalCost !== undefined && allowedFields.includes("finalCost")) {
    const parsedCost = toFiniteNumber(req.body.finalCost);
    if (Number.isNaN(parsedCost) || parsedCost < 0) {
      return res.status(400).json({ success: false, message: "finalCost must be a non-negative number" });
    }
    appointment.finalCost = parsedCost;
  }

  if (req.body.problemDescription !== undefined && allowedFields.includes("problemDescription")) {
    if (typeof req.body.problemDescription !== "string" || req.body.problemDescription.trim().length > 500) {
      return res.status(400).json({ success: false, message: "problemDescription must be text up to 500 characters" });
    }
    appointment.problemDescription = req.body.problemDescription.trim();
  }

  if (req.body.mechanicNotes !== undefined && allowedFields.includes("mechanicNotes")) {
    if (typeof req.body.mechanicNotes !== "string" || req.body.mechanicNotes.trim().length > 1000) {
      return res.status(400).json({ success: false, message: "mechanicNotes must be text up to 1000 characters" });
    }
    appointment.mechanicNotes = req.body.mechanicNotes.trim();
  }

  const previousStatus = appointment.status;
  if (req.body.status !== undefined && allowedFields.includes("status")) {
    appointment.status = req.body.status;
  }

  await appointment.save();
  await appointment.populate(populate);

  if (appointment.status !== previousStatus) {
    const vehicleLabel = appointment.vehicle?.vehicleNumber || "your vehicle";
    const serviceLabel = appointment.service?.name || "service";
    const statusMessages = {
      CONFIRMED: `Your ${serviceLabel} booking for ${vehicleLabel} is confirmed.`,
      ASSIGNED: `A workshop technician has been assigned for ${vehicleLabel}.`,
      IN_PROGRESS: `Mechanic has started working on ${vehicleLabel}.`,
      COMPLETED: `${serviceLabel} for ${vehicleLabel} is completed! Check Bills for your invoice.`,
      CANCELLED: `Your ${serviceLabel} booking for ${vehicleLabel} was cancelled.`,
      REJECTED: `Your ${serviceLabel} booking for ${vehicleLabel} could not be accepted.`
    };
    await createNotification({
      userId: appointment.customer?._id || appointment.customer,
      title: `Service ${appointment.status.replace("_", " ")}`,
      message: statusMessages[appointment.status] || `Status updated to ${appointment.status} for ${vehicleLabel}.`,
      type: "BOOKING",
      referenceId: appointment._id
    });
  }

  res.json({ success: true, message: "Appointment updated", appointment });
}

async function assignMechanic(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid appointment ID" });
  const { mechanicId } = req.body;
  if (!isValidObjectId(mechanicId)) return res.status(400).json({ success: false, message: "Valid mechanicId is required" });

  const mechanic = await User.findOne({ _id: mechanicId, role: "MECHANIC" });
  if (!mechanic) return res.status(400).json({ success: false, message: "Mechanic not found" });

  const existing = await Appointment.findById(req.params.id);
  if (!existing) return res.status(404).json({ success: false, message: "Appointment not found" });
  if (TERMINAL_STATUSES.includes(existing.status)) {
    return res.status(400).json({ success: false, message: `Cannot assign mechanic to a ${existing.status} appointment` });
  }

  existing.mechanic = mechanicId;
  existing.status = "ASSIGNED";
  await existing.save();
  await existing.populate(populate);

  const vehicleLabel = existing.vehicle?.vehicleNumber || "vehicle";
  const serviceLabel = existing.service?.name || "Service";
  await Promise.all([
    createNotification({
      userId: existing.customer?._id || existing.customer,
      title: "Technician Assigned",
      message: `${mechanic.name} has been assigned to your ${serviceLabel} (${vehicleLabel}).`,
      type: "BOOKING",
      referenceId: existing._id
    }),
    createNotification({
      userId: mechanicId,
      title: "New Workshop Job Assigned",
      message: `${serviceLabel} for ${vehicleLabel} has been assigned to your bay.`,
      type: "JOB",
      referenceId: existing._id
    })
  ]);

  res.json({ success: true, message: "Mechanic assigned", appointment: existing });
}

async function cancelAppointment(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid appointment ID" });

  const appointment = await Appointment.findById(req.params.id);
  if (!appointment) return res.status(404).json({ success: false, message: "Appointment not found" });

  if (req.user.role === "MECHANIC") {
    return res.status(403).json({ success: false, message: "Mechanics cannot cancel customer appointments" });
  }
  if (req.user.role === "USER" && appointment.customer.toString() !== req.user._id.toString()) {
    return res.status(403).json({ success: false, message: "Access denied" });
  }
  if (TERMINAL_STATUSES.includes(appointment.status)) {
    return res.status(400).json({ success: false, message: `Appointment is already ${appointment.status}` });
  }

  appointment.status = "CANCELLED";
  await appointment.save();
  await appointment.populate(populate);
  await createNotification({
    userId: appointment.customer?._id || appointment.customer,
    title: "Booking Cancelled",
    message: `Your booking for ${appointment.vehicle?.vehicleNumber || "your vehicle"} has been cancelled.`,
    type: "BOOKING",
    referenceId: appointment._id
  });
  res.json({ success: true, message: "Appointment cancelled", appointment });
}

module.exports = { createAppointment, getAppointments, getAppointment, updateAppointment, assignMechanic, cancelAppointment };
