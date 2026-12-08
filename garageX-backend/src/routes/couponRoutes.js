const express = require("express");
const protect = require("../middleware/authMiddleware");
const allowRoles = require("../middleware/roleMiddleware");
const { listCoupons, validateCoupon, createCoupon, toggleCoupon, deleteCoupon } = require("../controllers/couponController");

const router = express.Router();
router.use(protect);
router.get("/", listCoupons);
router.get("/validate", validateCoupon);
router.post("/validate", validateCoupon);
router.post("/", allowRoles("ADMIN"), createCoupon);
router.patch("/:id/toggle", allowRoles("ADMIN"), toggleCoupon);
router.delete("/:id", allowRoles("ADMIN"), deleteCoupon);

module.exports = router;
