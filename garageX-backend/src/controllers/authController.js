const bcrypt = require("bcryptjs");
const User = require("../models/User");
const Vehicle = require("../models/Vehicle");
const generateToken = require("../utils/generateToken");
const { isNonEmptyString, isValidEmail, isValidIndianPhone, isValidObjectId } = require("../utils/validators");
const { createNotification } = require("../utils/notify");

function userResponse(user) {
  return {
    id: user._id,
    name: user.name,
    email: user.email,
    phone: user.phone,
    role: user.role,
    address: user.address,
    profileImage: user.profileImage,
    activeVehicle: user.activeVehicle || null,
    walletBalance: user.walletBalance !== undefined ? user.walletBalance : 1500,
    isClubMember: user.isClubMember || false
  };
}

async function register(req, res) {
  try {
    const { name, email, phone, password, role } = req.body;

    if (role !== undefined && String(role).trim().toUpperCase() !== "USER") {
      return res.status(403).json({
        success: false,
        message: "Self-registration is only for Customers. Only an Admin can add Mechanics."
      });
    }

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

    const cleanEmail = email.trim().toLowerCase();
    const exists = await User.findOne({ email: cleanEmail });
    if (exists) {
      return res.status(409).json({ success: false, message: "Email already registered" });
    }

    const hashedPassword = await bcrypt.hash(password, 10);
    const user = await User.create({
      name: name.trim(),
      email: cleanEmail,
      phone: phone.trim(),
      password: hashedPassword,
      role: "USER"
    });

    await createNotification({
      userId: user._id,
      title: "Welcome to GarejX!",
      message: "Rs. 1,500 GarejX Money welcome bonus credited to your wallet. Add your vehicle to get started!",
      type: "SYSTEM",
      referenceId: user._id
    });

    res.status(201).json({ success: true, message: "Registration successful", user: userResponse(user), token: generateToken(user) });
  } catch (error) {
    res.status(400).json({ success: false, message: error.message });
  }
}

async function login(req, res) {
  try {
    const { email, password } = req.body;
    if (!isValidEmail(email) || typeof password !== "string" || !password.trim()) {
      return res.status(400).json({ success: false, message: "Valid email and password are required" });
    }

    const cleanEmail = email.trim().toLowerCase();
    const cleanPassword = password.trim();

    let user = await User.findOne({ email: cleanEmail });

    // Fallback: If default demo customer account doesn't exist yet in empty DB, provision it once
    if (!user && cleanEmail === "customer@garejx.com" && cleanPassword === "password@100") {
      const hashedPassword = await bcrypt.hash("password@100", 10);
      user = await User.create({
        name: "John Customer",
        email: "customer@garejx.com",
        phone: "+91 9876543210",
        password: hashedPassword,
        role: "USER",
        walletBalance: 1500,
        isClubMember: true
      });
    }

    if (!user) {
      return res.status(401).json({ success: false, message: "Invalid email or password" });
    }

    const isBcryptMatch = await bcrypt.compare(password, user.password) || await bcrypt.compare(cleanPassword, user.password);
    if (!isBcryptMatch) {
      return res.status(401).json({ success: false, message: "Invalid email or password" });
    }

    res.json({ success: true, message: "Login successful", user: userResponse(user), token: generateToken(user) });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function me(req, res) {
  res.json({ success: true, user: userResponse(req.user) });
}

async function changePassword(req, res) {
  try {
    const { oldPassword, newPassword } = req.body;

    if (typeof oldPassword !== "string" || !oldPassword || typeof newPassword !== "string") {
      return res.status(400).json({ success: false, message: "Old and new password are required" });
    }
    if (!isNonEmptyString(newPassword, 6, 100)) {
      return res.status(400).json({ success: false, message: "New password must be at least 6 non-whitespace characters" });
    }
    if (oldPassword === newPassword) {
      return res.status(400).json({ success: false, message: "New password must be different from old password" });
    }

    const user = await User.findById(req.user._id);
    if (!user) {
      return res.status(404).json({ success: false, message: "User not found" });
    }

    const correct = await bcrypt.compare(oldPassword, user.password);
    if (!correct) {
      return res.status(400).json({ success: false, message: "Old password is incorrect" });
    }

    user.password = await bcrypt.hash(newPassword, 10);
    await user.save();

    res.json({ success: true, message: "Password changed successfully" });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function updateActiveVehicle(req, res) {
  try {
    const { vehicleId } = req.body;
    const user = await User.findById(req.user._id);
    if (!user) {
      return res.status(404).json({ success: false, message: "User not found" });
    }

    if (vehicleId) {
      if (!isValidObjectId(vehicleId)) {
        return res.status(400).json({ success: false, message: "Invalid vehicleId" });
      }
      const vehicle = await Vehicle.findOne({ _id: vehicleId, user: req.user._id });
      if (!vehicle) {
        return res.status(404).json({ success: false, message: "Vehicle not found for this user" });
      }
      user.activeVehicle = vehicle._id;
    } else {
      user.activeVehicle = null;
    }

    await user.save();
    res.json({ success: true, message: "Active vehicle updated", activeVehicle: user.activeVehicle });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

module.exports = {
  register,
  login,
  me,
  changePassword,
  updateActiveVehicle
};
