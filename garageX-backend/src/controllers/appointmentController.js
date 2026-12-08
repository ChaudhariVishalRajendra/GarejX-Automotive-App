const mongoose = require("mongoose");
const Appointment = require("../models/Appointment");
const Vehicle = require("../models/Vehicle");
const Service = require("../models/Service");
const User = require("../models/User");
const Bill = require("../models/Bill");
const { calculateCouponDiscount } = require("./couponController");
const {
  isValidObjectId,
  isStartOfTodayOrLater,
  toFiniteNumber,
  getIstDayKey,
  getTodayIstKey,
  getIstDayBounds
} = require("../utils/validators");
const { createNotification } = require("../utils/notify");

const populate = [
  { path: "customer", select: "name email phone" },
  { path: "vehicle" },
  { path: "service" },
  { path: "mechanic", select: "name email phone" }
];

const TIME_SLOTS = [
  "09:00 AM - 11:00 AM",
  "11:00 AM - 01:00 PM",
  "02:00 PM - 04:00 PM",
  "04:00 PM - 06:00 PM"
];
const MAX_BAYS_PER_SLOT = 4;
const ALLOWED_INSPECTION_STATUSES = ["GOOD", "FAIR", "NEEDS_ATTENTION"];

const ALLOWED_STATUSES = ["PENDING", "CONFIRMED", "ASSIGNED", "ACCEPTED", "IN_PROGRESS", "COMPLETED", "HANDED_OVER", "CANCELLED", "REJECTED"];
const TERMINAL_STATUSES = ["COMPLETED", "HANDED_OVER", "CANCELLED", "REJECTED"];
const IMMUTABLE_STATUSES = ["HANDED_OVER", "CANCELLED", "REJECTED"];
const ASSIGN_BLOCKED_STATUSES = ["ACCEPTED", "IN_PROGRESS", "COMPLETED", "HANDED_OVER", "CANCELLED"];

async function getAvailableSlots(req, res) {
  try {
    const dateParam = req.query.date || new Date().toISOString();
    const bounds = getIstDayBounds(dateParam);
    if (!bounds) {
      return res.status(400).json({ success: false, message: "Invalid date parameter" });
    }

    const bookings = await Appointment.find({
      appointmentDate: { $gte: bounds.start, $lte: bounds.end },
      status: { $nin: TERMINAL_STATUSES }
    }).select("timeSlot");

    const counts = {};
    for (const s of TIME_SLOTS) counts[s] = 0;
    for (const b of bookings) {
      const slot = TIME_SLOTS.includes(b.timeSlot) ? b.timeSlot : TIME_SLOTS[0];
      counts[slot] = (counts[slot] || 0) + 1;
    }

    const slots = TIME_SLOTS.map((slot) => {
      const booked = counts[slot] || 0;
      const remaining = Math.max(0, MAX_BAYS_PER_SLOT - booked);
      return {
        slot,
        booked,
        capacity: MAX_BAYS_PER_SLOT,
        remaining,
        isAvailable: remaining > 0
      };
    });

    res.json({ success: true, date: bounds.dayKey, slots });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function createAppointment(req, res) {
  try {
    const { vehicle, service, appointmentDate, problemDescription, timeSlot, couponCode } = req.body;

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

    const bounds = getIstDayBounds(parsedDate);
    if (!bounds) {
      return res.status(400).json({ success: false, message: "Invalid appointmentDate" });
    }

    const existingBooking = await Appointment.findOne({
      vehicle,
      appointmentDate: { $gte: bounds.start, $lte: bounds.end },
      status: { $nin: TERMINAL_STATUSES }
    });
    if (existingBooking) {
      return res.status(409).json({
        success: false,
        message: `This vehicle already has an active service booked on ${bounds.dayKey}. Only one service per car per day is allowed.`
      });
    }

    const resolvedSlot = timeSlot ? String(timeSlot).trim() : TIME_SLOTS[0];
    if (!TIME_SLOTS.includes(resolvedSlot)) {
      return res.status(400).json({ success: false, message: "Invalid timeSlot selected" });
    }
    const slotCount = await Appointment.countDocuments({
      appointmentDate: { $gte: bounds.start, $lte: bounds.end },
      timeSlot: resolvedSlot,
      status: { $nin: TERMINAL_STATUSES }
    });
    if (slotCount >= MAX_BAYS_PER_SLOT) {
      return res.status(409).json({
        success: false,
        message: `Selected time slot (${resolvedSlot}) is full on ${bounds.dayKey}. Please choose another slot.`
      });
    }

    let discountAmount = 0;
    let appliedCouponCode = "";
    if (typeof couponCode === "string" && couponCode.trim()) {
      const couponResult = await calculateCouponDiscount(couponCode, serviceData.price);
      if (!couponResult.valid) {
        return res.status(400).json({ success: false, message: couponResult.message });
      }
      discountAmount = couponResult.discount;
      appliedCouponCode = couponResult.coupon.code;
    }

    const appointment = await Appointment.create({
      customer: req.user._id,
      vehicle,
      service,
      appointmentDate: parsedDate,
      timeSlot: resolvedSlot,
      problemDescription: problemDescription ? problemDescription.trim() : "",
      estimatedCost: Math.max(1, serviceData.price - discountAmount),
      discountAmount,
      couponCode: appliedCouponCode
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

  if (IMMUTABLE_STATUSES.includes(appointment.status)) {
    return res.status(400).json({ success: false, message: `Cannot modify an appointment that is already ${appointment.status}` });
  }
  if (appointment.status === "COMPLETED" && req.body.status !== "HANDED_OVER") {
    return res.status(400).json({ success: false, message: "Completed booking can only be marked as HANDED_OVER" });
  }

  let allowedFields = [];
  if (req.user.role === "USER") {
    if (appointment.customer.toString() !== req.user._id.toString()) {
      return res.status(403).json({ success: false, message: "Access denied" });
    }
    if (appointment.mechanic || !["PENDING", "CONFIRMED"].includes(appointment.status)) {
      return res.status(400).json({
        success: false,
        message: "Cannot modify or cancel booking because a mechanic has already been assigned or servicing has started."
      });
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
    if (req.body.status && !["ACCEPTED", "REJECTED", "IN_PROGRESS", "COMPLETED", "HANDED_OVER"].includes(req.body.status)) {
      return res.status(403).json({
        success: false,
        message: "Mechanic can only update status to ACCEPTED, REJECTED, IN_PROGRESS, COMPLETED, or HANDED_OVER"
      });
    }
    if (req.body.status === "ACCEPTED" && appointment.status !== "ASSIGNED") {
      return res.status(400).json({ success: false, message: "Only ASSIGNED bookings can be accepted by mechanic" });
    }
    if (req.body.status === "REJECTED" && !["ASSIGNED", "ACCEPTED"].includes(appointment.status)) {
      return res.status(400).json({ success: false, message: "Only ASSIGNED or ACCEPTED bookings can be rejected" });
    }
    if (req.body.status === "IN_PROGRESS") {
      if (appointment.status !== "ACCEPTED") {
        return res.status(400).json({ success: false, message: "Please accept the assigned job before starting servicing" });
      }
      const apptDay = getIstDayKey(appointment.appointmentDate);
      const todayDay = getTodayIstKey();
      if (apptDay !== todayDay) {
        return res.status(400).json({
          success: false,
          message: `Work can only start on the scheduled appointment date (${apptDay}). Today is ${todayDay}.`
        });
      }
    }
    if (req.body.status === "COMPLETED" && appointment.status !== "IN_PROGRESS") {
      return res.status(400).json({ success: false, message: "Job must be IN_PROGRESS before completing" });
    }
    if (req.body.status === "HANDED_OVER" && appointment.status !== "COMPLETED") {
      return res.status(400).json({ success: false, message: "Car can only be handed over after repairs are COMPLETED" });
    }
    allowedFields = ["status", "mechanicNotes", "finalCost"];
  } else {
    if (req.body.status === "HANDED_OVER" && appointment.status !== "COMPLETED") {
      return res.status(400).json({ success: false, message: "Car can only be handed over after repairs are COMPLETED" });
    }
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

  let checklistUpdated = false;
  if (req.body.inspectionChecklist !== undefined && (req.user.role === "MECHANIC" || req.user.role === "ADMIN")) {
    if (!Array.isArray(req.body.inspectionChecklist)) {
      return res.status(400).json({ success: false, message: "inspectionChecklist must be an array" });
    }
    const cleanedChecklist = [];
    for (const entry of req.body.inspectionChecklist) {
      if (!entry || typeof entry.item !== "string" || !entry.item.trim()) continue;
      const st = ALLOWED_INSPECTION_STATUSES.includes(entry.status) ? entry.status : "GOOD";
      cleanedChecklist.push({
        item: entry.item.trim().slice(0, 80),
        status: st,
        notes: typeof entry.notes === "string" ? entry.notes.trim().slice(0, 200) : ""
      });
    }
    appointment.inspectionChecklist = cleanedChecklist;
    checklistUpdated = true;
  }

  const previousStatus = appointment.status;
  if (req.body.status !== undefined && allowedFields.includes("status")) {
    appointment.status = req.body.status;
    if (req.body.status === "HANDED_OVER" && !appointment.handedOverAt) {
      appointment.handedOverAt = new Date();
    }
  }

  await appointment.save();
  await appointment.populate(populate);

  if (appointment.status !== previousStatus) {
    const vehicleLabel = appointment.vehicle?.vehicleNumber || "your vehicle";
    const serviceLabel = appointment.service?.name || "service";
    const statusMessages = {
      CONFIRMED: `Your ${serviceLabel} booking for ${vehicleLabel} is confirmed.`,
      ASSIGNED: `A workshop technician has been assigned for ${vehicleLabel}.`,
      ACCEPTED: `Mechanic ${appointment.mechanic?.name || ""} accepted your ${serviceLabel} booking for ${vehicleLabel}.`,
      IN_PROGRESS: `Mechanic has started working on ${vehicleLabel}.`,
      COMPLETED: `${serviceLabel} for ${vehicleLabel} is completed! Ready for pickup.`,
      HANDED_OVER: `Your vehicle (${vehicleLabel}) has been handed over after ${serviceLabel}. Thank you for choosing GarejX!`,
      CANCELLED: `Your ${serviceLabel} booking for ${vehicleLabel} was cancelled.`,
      REJECTED: `Mechanic declined your ${serviceLabel} booking for ${vehicleLabel}${appointment.mechanicNotes ? ` (${appointment.mechanicNotes})` : ""}.`
    };
    await createNotification({
      userId: appointment.customer?._id || appointment.customer,
      title: `Service ${appointment.status.replace("_", " ")}`,
      message: statusMessages[appointment.status] || `Status updated to ${appointment.status} for ${vehicleLabel}.`,
      type: "BOOKING",
      referenceId: appointment._id
    });
    if (appointment.status === "REJECTED") {
      const admins = await User.find({ role: "ADMIN" }).select("_id");
      await Promise.all(
        admins.map((admin) =>
          createNotification({
            userId: admin._id,
            title: "Mechanic Rejected Job",
            message: `${appointment.mechanic?.name || "Mechanic"} rejected ${serviceLabel} for ${vehicleLabel}.`,
            type: "JOB",
            referenceId: appointment._id
          })
        )
      );
    }
  } else if (checklistUpdated) {
    await createNotification({
      userId: appointment.customer?._id || appointment.customer,
      title: "Vehicle Inspection Report Ready",
      message: `Mechanic uploaded the digital health inspection checklist for ${appointment.vehicle?.vehicleNumber || "your car"}.`,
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

  const apptDay = getIstDayKey(existing.appointmentDate);
  const todayDay = getTodayIstKey();
  if (apptDay < todayDay) {
    return res.status(400).json({
      success: false,
      message: `Cannot assign mechanic to a past-date appointment (${apptDay}).`
    });
  }
  if (ASSIGN_BLOCKED_STATUSES.includes(existing.status)) {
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
  if (req.user.role === "USER" && (appointment.mechanic || !["PENDING", "CONFIRMED"].includes(appointment.status))) {
    return res.status(400).json({
      success: false,
      message: "Cannot cancel booking because a mechanic has already been assigned or servicing has started."
    });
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

async function deleteAppointment(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) {
    return res.status(400).json({ success: false, message: "Invalid appointment ID" });
  }
  const appointment = await Appointment.findById(req.params.id).populate("vehicle service");
  if (!appointment) {
    return res.status(404).json({ success: false, message: "Appointment not found" });
  }

  await Bill.deleteMany({ appointment: appointment._id });
  await Appointment.findByIdAndDelete(appointment._id);

  await createNotification({
    userId: appointment.customer,
    title: "Booking Deleted by Admin",
    message: `Your ${appointment.service?.name || "service"} booking for ${appointment.vehicle?.vehicleNumber || "vehicle"} was removed by workshop admin.`,
    type: "BOOKING",
    referenceId: appointment._id
  });

  res.json({ success: true, message: "Appointment deleted permanently" });
}

async function submitReview(req, res) {
  try {
    if (!mongoose.isValidObjectId(req.params.id)) {
      return res.status(400).json({ success: false, message: "Invalid appointment ID" });
    }
    const appointment = await Appointment.findById(req.params.id).populate(populate);
    if (!appointment) {
      return res.status(404).json({ success: false, message: "Appointment not found" });
    }
    if (appointment.customer._id.toString() !== req.user._id.toString()) {
      return res.status(403).json({ success: false, message: "You can only review your own booking" });
    }
    if (!["COMPLETED", "HANDED_OVER"].includes(appointment.status)) {
      return res.status(400).json({ success: false, message: "You can rate a service only after repairs are completed" });
    }
    const parsedRating = toFiniteNumber(req.body.rating);
    if (!Number.isInteger(parsedRating) || parsedRating < 1 || parsedRating > 5) {
      return res.status(400).json({ success: false, message: "Rating must be an integer between 1 and 5" });
    }
    const comment = typeof req.body.reviewComment === "string" ? req.body.reviewComment.trim().slice(0, 500) : "";
    appointment.rating = parsedRating;
    appointment.reviewComment = comment;
    appointment.reviewedAt = new Date();
    await appointment.save();

    if (appointment.mechanic?._id) {
      await createNotification({
        userId: appointment.mechanic._id,
        title: `New ${parsedRating}★ Service Review`,
        message: `${req.user.name || "Customer"} rated your work ${parsedRating}/5${comment ? `: "${comment}"` : "."}`,
        type: "JOB",
        referenceId: appointment._id
      });
    }

    res.json({ success: true, message: "Thank you for your review!", appointment });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

module.exports = {
  getAvailableSlots,
  createAppointment,
  getAppointments,
  getAppointment,
  updateAppointment,
  assignMechanic,
  cancelAppointment,
  deleteAppointment,
  submitReview
};
