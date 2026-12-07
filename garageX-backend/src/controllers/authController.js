const crypto = require("crypto");
const bcrypt = require("bcryptjs");
const User = require("../models/User");
const Vehicle = require("../models/Vehicle");
const OtpVerification = require("../models/OtpVerification");
const generateToken = require("../utils/generateToken");
const { verifyFirebaseIdToken } = require("../utils/firebaseAuth");
const { sendOtpEmail } = require("../utils/mailer");
const { isNonEmptyString, isValidEmail, isValidIndianPhone, isValidObjectId, escapeRegex } = require("../utils/validators");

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
    const { name, email, phone, password } = req.body;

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
      password: hashedPassword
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

async function sendEmailOtp(req, res) {
  try {
    const { email, purpose = "LOGIN" } = req.body;
    if (!isValidEmail(email)) {
      return res.status(400).json({ success: false, message: "Please enter a valid email address" });
    }

    const cleanEmail = email.trim().toLowerCase();
    const existingOtp = await OtpVerification.findOne({ email: cleanEmail });
    if (existingOtp && Date.now() - existingOtp.lastSentAt.getTime() < 30 * 1000) {
      const waitSec = Math.ceil((30 * 1000 - (Date.now() - existingOtp.lastSentAt.getTime())) / 1000);
      return res.status(429).json({ success: false, message: `Please wait ${waitSec}s before requesting another OTP` });
    }

    const user = await User.findOne({ email: cleanEmail });
    if (purpose === "REGISTER") {
      if (user) {
        return res.status(409).json({ success: false, message: "Email already registered. Please sign in instead." });
      }
    } else if (!user) {
      return res.status(404).json({ success: false, message: "No account found with this email. Please register first." });
    }

    const otp = crypto.randomInt(100000, 999999).toString();
    const otpHash = await bcrypt.hash(otp, 10);
    const expiresAt = new Date(Date.now() + 5 * 60 * 1000);

    await OtpVerification.findOneAndUpdate(
      { email: cleanEmail },
      { otpHash, attempts: 0, lastSentAt: new Date(), expiresAt },
      { upsert: true, new: true }
    );

    await sendOtpEmail({ toEmail: cleanEmail, otp, recipientName: user?.name || "GarejX Member" });
    res.json({ success: true, message: `6-digit OTP sent to ${cleanEmail}` });
  } catch (error) {
    if (error.code === "SMTP_NOT_CONFIGURED") {
      return res.status(503).json({ success: false, message: error.message });
    }
    res.status(500).json({ success: false, message: error.message || "Failed to send OTP email" });
  }
}

async function verifyEmailOtp(req, res) {
  try {
    const { email, otp, name, phone } = req.body;
    if (!isValidEmail(email) || typeof otp !== "string" || !/^\d{6}$/.test(otp.trim())) {
      return res.status(400).json({ success: false, message: "Valid email and 6-digit OTP are required" });
    }

    const cleanEmail = email.trim().toLowerCase();
    const record = await OtpVerification.findOne({ email: cleanEmail });
    if (!record || record.expiresAt.getTime() < Date.now()) {
      return res.status(400).json({ success: false, message: "OTP has expired or was not requested" });
    }
    if (record.attempts >= 5) {
      await record.deleteOne();
      return res.status(429).json({ success: false, message: "Too many failed attempts. Please request a new OTP." });
    }

    const match = await bcrypt.compare(otp.trim(), record.otpHash);
    if (!match) {
      record.attempts += 1;
      await record.save();
      return res.status(401).json({ success: false, message: "Invalid OTP code" });
    }

    let user = await User.findOne({ email: cleanEmail });
    let isNewRegistration = false;

    if (!user) {
      if (!isNonEmptyString(name, 2, 100)) {
        return res.status(400).json({ success: false, message: "Full name (at least 2 characters) is required to register" });
      }
      if (!isValidIndianPhone(phone)) {
        return res.status(400).json({ success: false, message: "Valid 10-digit Indian phone number is required to register" });
      }
      const randomPass = await bcrypt.hash(crypto.randomBytes(16).toString("hex"), 10);
      user = await User.create({
        name: name.trim(),
        email: cleanEmail,
        phone: phone.trim(),
        password: randomPass,
        role: "USER",
        walletBalance: 1500
      });
      isNewRegistration = true;
    }

    await record.deleteOne();
    res.status(isNewRegistration ? 201 : 200).json({
      success: true,
      message: isNewRegistration ? "Registration & OTP verification successful" : "OTP login successful",
      user: userResponse(user),
      token: generateToken(user)
    });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function firebasePhoneLogin(req, res) {
  try {
    const { idToken, name } = req.body;
    const decoded = await verifyFirebaseIdToken(idToken);
    const verifiedPhone = decoded.phone_number;
    if (!verifiedPhone) {
      return res.status(400).json({ success: false, message: "Firebase token does not contain a verified phone number" });
    }

    const digits10 = verifiedPhone.replace(/\D/g, "").slice(-10);
    if (!/^[6-9]\d{9}$/.test(digits10)) {
      return res.status(400).json({ success: false, message: "Verified phone must be a valid 10-digit Indian mobile number" });
    }

    let user = await User.findOne({ phone: new RegExp(`${escapeRegex(digits10)}$`) });
    if (!user) {
      const cleanName = isNonEmptyString(name, 2, 100) ? name.trim() : "GarejX Member";
      const randomPass = await bcrypt.hash(crypto.randomBytes(16).toString("hex"), 10);
      user = await User.create({
        name: cleanName,
        email: `user_${digits10}@phone.garejx.com`,
        phone: `+91 ${digits10}`,
        password: randomPass,
        role: "USER",
        walletBalance: 1500
      });
    }

    res.json({ success: true, message: "Phone OTP login successful", user: userResponse(user), token: generateToken(user) });
  } catch (error) {
    res.status(401).json({ success: false, message: error.message || "Phone verification failed" });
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
  sendEmailOtp,
  verifyEmailOtp,
  firebasePhoneLogin,
  me,
  changePassword,
  updateActiveVehicle
};
