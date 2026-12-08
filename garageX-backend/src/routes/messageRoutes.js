const express = require("express");
const protect = require("../middleware/authMiddleware");
const { getMessages, sendMessage } = require("../controllers/messageController");

const router = express.Router();
router.use(protect);
router.get("/:appointmentId", getMessages);
router.post("/:appointmentId", sendMessage);

module.exports = router;
