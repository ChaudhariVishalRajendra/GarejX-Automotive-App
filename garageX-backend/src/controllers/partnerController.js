const PartnerRequest = require("../models/PartnerRequest");
const { isNonEmptyString, isValidEmail, isValidIndianPhone, toFiniteNumber } = require("../utils/validators");

exports.applyPartner = async (req, res) => {
  try {
    const { fullName, phone, email, workshopName, city, experienceYears, servicesOffered } = req.body;

    if (!isNonEmptyString(fullName, 2, 100)) {
      return res.status(400).json({ success: false, message: "Full Name must be at least 2 characters" });
    }
    if (!isValidIndianPhone(phone)) {
      return res.status(400).json({ success: false, message: "Valid 10-digit Indian phone number is required" });
    }
    if (email && !isValidEmail(email)) {
      return res.status(400).json({ success: false, message: "Please enter a valid email address" });
    }
    if (!isNonEmptyString(workshopName, 2, 120)) {
      return res.status(400).json({ success: false, message: "Workshop Name must be at least 2 characters" });
    }
    if (!isNonEmptyString(city, 2, 80)) {
      return res.status(400).json({ success: false, message: "City must be at least 2 characters" });
    }

    let parsedExp = 1;
    if (experienceYears !== undefined && experienceYears !== null && experienceYears !== "") {
      parsedExp = toFiniteNumber(experienceYears);
      if (Number.isNaN(parsedExp) || parsedExp < 0 || parsedExp > 80) {
        return res.status(400).json({ success: false, message: "Experience years must be between 0 and 80" });
      }
    }

    const cleanedServices = Array.isArray(servicesOffered)
      ? servicesOffered.filter((s) => typeof s === "string" && s.trim().length > 0).map((s) => s.trim())
      : [];

    const application = await PartnerRequest.create({
      fullName: fullName.trim(),
      phone: phone.trim(),
      email: typeof email === "string" ? email.trim().toLowerCase() : "",
      workshopName: workshopName.trim(),
      city: city.trim(),
      experienceYears: parsedExp,
      servicesOffered: cleanedServices
    });

    res.status(201).json({
      success: true,
      message: "Partner application submitted successfully. Our team will contact you within 24 hours.",
      application
    });
  } catch (err) {
    res.status(400).json({ success: false, message: err.message });
  }
};

exports.getPartnerApplications = async (req, res) => {
  try {
    const applications = await PartnerRequest.find().sort({ createdAt: -1 });
    res.json({ success: true, count: applications.length, applications });
  } catch (err) {
    res.status(500).json({ success: false, message: err.message });
  }
};
