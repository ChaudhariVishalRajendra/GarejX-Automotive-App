const SOSRequest = require("../models/SOSRequest");
const { isValidIndianPhone, toFiniteNumber } = require("../utils/validators");
const { createNotification } = require("../utils/notify");

const ISSUE_TYPES = ["TOWING", "FLAT_TYRE", "BATTERY_JUMPSTART", "EMERGENCY_FUEL", "OTHER"];

exports.createSOS = async (req, res) => {
  try {
    const { phone, latitude, longitude, locationName, issueType, notes } = req.body;

    if (!isValidIndianPhone(phone)) {
      return res.status(400).json({ success: false, message: "Valid 10-digit Indian emergency phone number is required" });
    }

    const lat = toFiniteNumber(latitude);
    const lng = toFiniteNumber(longitude);
    if (Number.isNaN(lat) || lat < -90 || lat > 90) {
      return res.status(400).json({ success: false, message: "Latitude must be between -90 and 90" });
    }
    if (Number.isNaN(lng) || lng < -180 || lng > 180) {
      return res.status(400).json({ success: false, message: "Longitude must be between -180 and 180" });
    }

    const resolvedIssueType = issueType || "TOWING";
    if (!ISSUE_TYPES.includes(resolvedIssueType)) {
      return res.status(400).json({ success: false, message: "Invalid SOS issueType" });
    }

    const cleanNotes = typeof notes === "string" ? notes.trim() : "";
    if (cleanNotes.length > 500) {
      return res.status(400).json({ success: false, message: "Notes cannot exceed 500 characters" });
    }

    const sos = await SOSRequest.create({
      user: req.user.id,
      phone: phone.trim(),
      latitude: lat,
      longitude: lng,
      locationName: typeof locationName === "string" && locationName.trim() ? locationName.trim().slice(0, 200) : "Current Roadside Location",
      issueType: resolvedIssueType,
      notes: cleanNotes
    });

    await createNotification({
      userId: req.user._id || req.user.id,
      title: "Emergency SOS Dispatched",
      message: `Roadside assistance (${resolvedIssueType.replace("_", " ")}) dispatched. Support will call ${phone.trim()}.`,
      type: "SOS",
      referenceId: sos._id
    });

    res.status(201).json({
      success: true,
      message: "Emergency Roadside Assistance dispatched. A technician is on the way.",
      sos
    });
  } catch (err) {
    res.status(400).json({ success: false, message: err.message });
  }
};

exports.getSOSRequests = async (req, res) => {
  try {
    let query = {};
    if (req.user.role !== "ADMIN") {
      query = { user: req.user.id };
    }
    const list = await SOSRequest.find(query).populate("user", "name email phone").sort({ createdAt: -1 });
    res.json({ success: true, count: list.length, sosRequests: list });
  } catch (err) {
    res.status(500).json({ success: false, message: err.message });
  }
};

exports.updateSOSStatus = async (req, res) => {
  try {
    const { status } = req.body;
    if (!["OPEN", "DISPATCHED", "RESOLVED", "CANCELLED"].includes(status)) {
      return res.status(400).json({ success: false, message: "Invalid SOS status" });
    }
    const sos = await SOSRequest.findByIdAndUpdate(
      req.params.id,
      { status },
      { new: true }
    );
    if (!sos) return res.status(404).json({ success: false, message: "SOS request not found" });
    await createNotification({
      userId: sos.user,
      title: `SOS Request ${status}`,
      message: `Your emergency roadside assistance request is now ${status}.`,
      type: "SOS",
      referenceId: sos._id
    });
    res.json({ success: true, sos });
  } catch (err) {
    res.status(500).json({ success: false, message: err.message });
  }
};
