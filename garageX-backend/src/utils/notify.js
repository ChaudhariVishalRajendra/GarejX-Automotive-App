const Notification = require("../models/Notification");

async function createNotification({
  userId,
  title,
  message,
  type = "SYSTEM",
  referenceId = ""
}) {
  try {
    if (!userId || !title || !message) return null;
    return await Notification.create({
      user: userId,
      title: String(title).trim().slice(0, 140),
      message: String(message).trim().slice(0, 500),
      type,
      referenceId: referenceId ? String(referenceId) : ""
    });
  } catch (err) {
    console.error("Notification creation failed:", err.message);
    return null;
  }
}

module.exports = { createNotification };
