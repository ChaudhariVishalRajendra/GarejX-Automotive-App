const mongoose = require("mongoose");
const Notification = require("../models/Notification");

async function getNotifications(req, res) {
  try {
    const [notifications, unreadCount] = await Promise.all([
      Notification.find({ user: req.user._id }).sort({ createdAt: -1 }).limit(50),
      Notification.countDocuments({ user: req.user._id, isRead: false })
    ]);
    res.json({ success: true, unreadCount, count: notifications.length, notifications });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function getPendingNotifications(req, res) {
  try {
    const markDelivered = req.query.markDelivered !== "false";
    const pending = await Notification.find({
      user: req.user._id,
      deliveredToDevice: false
    })
      .sort({ createdAt: 1 })
      .limit(20);

    if (markDelivered && pending.length > 0) {
      const ids = pending.map((item) => item._id);
      await Notification.updateMany(
        { _id: { $in: ids } },
        { $set: { deliveredToDevice: true } }
      );
    }

    const unreadCount = await Notification.countDocuments({
      user: req.user._id,
      isRead: false
    });

    res.json({
      success: true,
      unreadCount,
      count: pending.length,
      notifications: pending
    });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function markAsRead(req, res) {
  try {
    if (!mongoose.isValidObjectId(req.params.id)) {
      return res.status(400).json({ success: false, message: "Invalid notification ID" });
    }
    const notification = await Notification.findOneAndUpdate(
      { _id: req.params.id, user: req.user._id },
      { $set: { isRead: true, deliveredToDevice: true } },
      { new: true }
    );
    if (!notification) {
      return res.status(404).json({ success: false, message: "Notification not found" });
    }
    const unreadCount = await Notification.countDocuments({ user: req.user._id, isRead: false });
    res.json({ success: true, unreadCount, notification });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function markAllAsRead(req, res) {
  try {
    await Notification.updateMany(
      { user: req.user._id, isRead: false },
      { $set: { isRead: true, deliveredToDevice: true } }
    );
    res.json({ success: true, unreadCount: 0, message: "All notifications marked as read" });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

module.exports = {
  getNotifications,
  getPendingNotifications,
  markAsRead,
  markAllAsRead
};
