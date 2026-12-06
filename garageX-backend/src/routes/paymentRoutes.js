const express = require("express");
const protect = require("../middleware/authMiddleware");
const { getConfig, createOrder, verifyPayment, payWithWallet, getStoreOrders } = require("../controllers/paymentController");

const router = express.Router();
router.use(protect);

router.get("/config", getConfig);
router.post("/create-order", createOrder);
router.post("/verify", verifyPayment);
router.post("/wallet-pay", payWithWallet);
router.get("/store-orders", getStoreOrders);

module.exports = router;
