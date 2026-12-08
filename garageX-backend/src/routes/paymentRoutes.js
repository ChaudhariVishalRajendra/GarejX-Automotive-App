const express = require("express");
const protect = require("../middleware/authMiddleware");
const allowRoles = require("../middleware/roleMiddleware");
const {
  getConfig,
  createOrder,
  verifyPayment,
  payWithWallet,
  getStoreOrders,
  getAllStoreOrders,
  updateStoreOrderStatus
} = require("../controllers/paymentController");

const router = express.Router();
router.use(protect);

router.get("/config", getConfig);
router.post("/create-order", createOrder);
router.post("/verify", verifyPayment);
router.post("/wallet-pay", payWithWallet);
router.get("/store-orders", getStoreOrders);
router.get("/all-store-orders", allowRoles("ADMIN"), getAllStoreOrders);
router.patch("/store-orders/:id/status", allowRoles("ADMIN"), updateStoreOrderStatus);

module.exports = router;
