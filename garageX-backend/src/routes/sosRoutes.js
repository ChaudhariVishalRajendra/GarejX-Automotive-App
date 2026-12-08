const express = require("express");
const { createSOS, getSOSRequests, updateSOSStatus } = require("../controllers/sosController");
const protect = require("../middleware/authMiddleware");
const allowRoles = require("../middleware/roleMiddleware");

const router = express.Router();
router.use(protect);

router.post("/", createSOS);
router.get("/", getSOSRequests);
router.patch("/:id", allowRoles("ADMIN"), updateSOSStatus);

module.exports = router;
