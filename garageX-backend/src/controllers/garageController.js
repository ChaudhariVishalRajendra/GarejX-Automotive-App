const Garage = require("../models/Garage");
const { isNonEmptyString, isValidEmail, isValidIndianPhone, isValidTimeHHMM } = require("../utils/validators");

async function getGarage(req, res) {
  let garage = await Garage.findOne();
  if (!garage) garage = await Garage.create({});
  res.json({ success: true, garage });
}

async function updateGarage(req, res) {
  try {
    let garage = await Garage.findOne();
    if (!garage) garage = new Garage();

    const { name, phone, email, address, openingTime, closingTime } = req.body;

    if (name !== undefined) {
      if (!isNonEmptyString(name, 2, 120)) return res.status(400).json({ success: false, message: "Garage name must be at least 2 characters" });
      garage.name = name.trim();
    }
    if (phone !== undefined) {
      if (phone && !isValidIndianPhone(phone)) return res.status(400).json({ success: false, message: "Please enter a valid Indian phone number" });
      garage.phone = typeof phone === "string" ? phone.trim() : "";
    }
    if (email !== undefined) {
      if (email && !isValidEmail(email)) return res.status(400).json({ success: false, message: "Please enter a valid email address" });
      garage.email = typeof email === "string" ? email.trim().toLowerCase() : "";
    }
    if (address !== undefined) {
      if (typeof address !== "string" || address.trim().length > 300) {
        return res.status(400).json({ success: false, message: "Address must be text up to 300 characters" });
      }
      garage.address = address.trim();
    }
    if (openingTime !== undefined) {
      if (!isValidTimeHHMM(openingTime)) return res.status(400).json({ success: false, message: "Opening time must be in HH:MM format" });
      garage.openingTime = openingTime.trim();
    }
    if (closingTime !== undefined) {
      if (!isValidTimeHHMM(closingTime)) return res.status(400).json({ success: false, message: "Closing time must be in HH:MM format" });
      garage.closingTime = closingTime.trim();
    }

    if (garage.openingTime >= garage.closingTime) {
      return res.status(400).json({ success: false, message: "Closing time must be later than opening time" });
    }

    await garage.save();
    res.json({ success: true, message: "Garage settings updated", garage });
  } catch (error) {
    res.status(400).json({ success: false, message: error.message });
  }
}

module.exports = { getGarage, updateGarage };
