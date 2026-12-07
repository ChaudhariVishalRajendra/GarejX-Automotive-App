const express = require("express");
const protect = require("../middleware/authMiddleware");
const {
  getNotifications,
  getPendingNotifications,
  markAsRead,
  markAllAsRead
} = require("../controllers/notificationController");

const router = express.Router();

router.use(protect);
router.get("/", getNotifications);
router.get("/pending", getPendingNotifications);
router.patch("/read-all", markAllAsRead);
router.patch("/:id/read", markAsRead);

module.exports = router;
