const mongoose = require("mongoose");
const Appointment = require("../models/Appointment");
const Message = require("../models/Message");
const { isNonEmptyString } = require("../utils/validators");
const { createNotification } = require("../utils/notify");

async function authorizeParticipant(appointmentId, user) {
  if (!mongoose.isValidObjectId(appointmentId)) {
    return { errorStatus: 400, errorMessage: "Invalid appointment ID" };
  }
  const appt = await Appointment.findById(appointmentId).populate("vehicle service");
  if (!appt) {
    return { errorStatus: 404, errorMessage: "Appointment not found" };
  }
  const uid = user._id.toString();
  const isCustomer = appt.customer.toString() === uid;
  const isMechanic = appt.mechanic && appt.mechanic.toString() === uid;
  if (user.role !== "ADMIN" && !isCustomer && !isMechanic) {
    return { errorStatus: 403, errorMessage: "Access denied for this booking chat" };
  }
  return { appt };
}

async function getMessages(req, res) {
  try {
    const check = await authorizeParticipant(req.params.appointmentId, req.user);
    if (check.errorStatus) {
      return res.status(check.errorStatus).json({ success: false, message: check.errorMessage });
    }
    const messages = await Message.find({ appointment: req.params.appointmentId })
      .sort({ createdAt: 1 })
      .limit(200);
    res.json({ success: true, count: messages.length, messages });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function sendMessage(req, res) {
  try {
    const check = await authorizeParticipant(req.params.appointmentId, req.user);
    if (check.errorStatus) {
      return res.status(check.errorStatus).json({ success: false, message: check.errorMessage });
    }
    const { text } = req.body;
    if (!isNonEmptyString(text, 1, 1000)) {
      return res.status(400).json({ success: false, message: "Message text (1-1000 chars) is required" });
    }
    const msg = await Message.create({
      appointment: req.params.appointmentId,
      sender: req.user._id,
      senderName: req.user.name || "GarejX User",
      senderRole: req.user.role || "USER",
      text: text.trim()
    });

    const appt = check.appt;
    const senderId = req.user._id.toString();
    const targetUserId =
      senderId === appt.customer.toString()
        ? appt.mechanic
        : appt.customer;

    if (targetUserId) {
      await createNotification({
        userId: targetUserId,
        title: `New Message from ${req.user.name}`,
        message: `${appt.vehicle?.vehicleNumber || "Service Chat"}: ${text.trim().slice(0, 120)}`,
        type: "BOOKING",
        referenceId: appt._id
      });
    }

    res.status(201).json({ success: true, message: msg });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

module.exports = { getMessages, sendMessage };
