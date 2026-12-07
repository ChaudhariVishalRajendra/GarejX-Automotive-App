const bcrypt = require("bcryptjs");
const mongoose = require("mongoose");
const User = require("../models/User");
const Appointment = require("../models/Appointment");
const { isNonEmptyString, isValidEmail, isValidIndianPhone, isValidHttpUrl } = require("../utils/validators");

const ROLES = ["ADMIN", "MECHANIC", "USER"];

async function getUsers(req, res) {
  const users = await User.find().select("-password").sort({ createdAt: -1 });
  res.json({ success: true, count: users.length, users });
}

async function getUser(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid user ID" });
  const user = await User.findById(req.params.id).select("-password");
  if (!user) return res.status(404).json({ success: false, message: "User not found" });
  res.json({ success: true, user });
}

async function createStaff(req, res) {
  try {
    const { name, email, phone, password, role } = req.body;
    if (!isNonEmptyString(name, 2, 100)) {
      return res.status(400).json({ success: false, message: "Name must be at least 2 characters" });
    }
    if (!isValidEmail(email)) {
      return res.status(400).json({ success: false, message: "Please enter a valid email address" });
    }
    if (!isValidIndianPhone(phone)) {
      return res.status(400).json({ success: false, message: "Please enter a valid 10-digit Indian phone number" });
    }
    if (!isNonEmptyString(password, 6, 100)) {
      return res.status(400).json({ success: false, message: "Password must be at least 6 non-whitespace characters" });
    }
    if (!["ADMIN", "MECHANIC"].includes(role)) {
      return res.status(400).json({ success: false, message: "Role must be ADMIN or MECHANIC" });
    }

    const cleanEmail = email.trim().toLowerCase();
    const exists = await User.findOne({ email: cleanEmail });
    if (exists) return res.status(409).json({ success: false, message: "Email already registered" });

    const user = await User.create({
      name: name.trim(),
      email: cleanEmail,
      phone: phone.trim(),
      password: await bcrypt.hash(password, 10),
      role
    });
    res.status(201).json({ success: true, message: `${role} created`, user: { ...user.toObject(), password: undefined } });
  } catch (error) {
    res.status(400).json({ success: false, message: error.message });
  }
}

async function updateUser(req, res) {
  try {
    if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid user ID" });
    const user = await User.findById(req.params.id);
    if (!user) return res.status(404).json({ success: false, message: "User not found" });

    if (req.body.name !== undefined) {
      if (!isNonEmptyString(req.body.name, 2, 100)) return res.status(400).json({ success: false, message: "Name must be at least 2 characters" });
      user.name = req.body.name.trim();
    }
    if (req.body.phone !== undefined) {
      if (!isValidIndianPhone(req.body.phone)) return res.status(400).json({ success: false, message: "Invalid Indian phone number" });
      user.phone = req.body.phone.trim();
    }
    if (req.body.address !== undefined) {
      if (typeof req.body.address !== "string" || req.body.address.trim().length > 300) {
        return res.status(400).json({ success: false, message: "Address must be text up to 300 characters" });
      }
      user.address = req.body.address.trim();
    }
    if (req.body.profileImage !== undefined) {
      if (req.body.profileImage && !isValidHttpUrl(req.body.profileImage)) {
        return res.status(400).json({ success: false, message: "profileImage must be a valid http/https URL" });
      }
      user.profileImage = typeof req.body.profileImage === "string" ? req.body.profileImage.trim() : "";
    }
    if (req.body.role !== undefined && req.body.role !== user.role) {
      if (!ROLES.includes(req.body.role)) return res.status(400).json({ success: false, message: "Invalid role" });
      if (user.role === "USER") {
        return res.status(403).json({
          success: false,
          message: "A customer registered as USER cannot become a Mechanic or Admin. Admin must create a dedicated Mechanic account."
        });
      }
      if (req.params.id === req.user._id.toString()) {
        return res.status(400).json({ success: false, message: "You cannot change your own role" });
      }
      return res.status(403).json({
        success: false,
        message: "Account roles cannot be changed once created. Add a new staff account instead."
      });
    }

    await user.save();
    res.json({ success: true, message: "User updated", user: { ...user.toObject(), password: undefined } });
  } catch (error) {
    res.status(400).json({ success: false, message: error.message });
  }
}

async function deleteUser(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid user ID" });
  if (req.params.id === req.user._id.toString()) return res.status(400).json({ success: false, message: "You cannot delete your own account" });

  const activeAppt = await Appointment.findOne({
    $or: [{ customer: req.params.id }, { mechanic: req.params.id }],
    status: { $in: ["PENDING", "CONFIRMED", "ASSIGNED", "IN_PROGRESS"] }
  });
  if (activeAppt) {
    return res.status(409).json({ success: false, message: "Cannot delete a user with active appointments" });
  }

  const user = await User.findByIdAndDelete(req.params.id);
  if (!user) return res.status(404).json({ success: false, message: "User not found" });
  res.json({ success: true, message: "User deleted" });
}

async function createMechanic(req, res) {
  req.body = { ...req.body, role: "MECHANIC" };
  return createStaff(req, res);
}

module.exports = { getUsers, getUser, createStaff, createMechanic, updateUser, deleteUser };
