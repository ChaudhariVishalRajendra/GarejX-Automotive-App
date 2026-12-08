const crypto = require("crypto");
const Razorpay = require("razorpay");
const Payment = require("../models/Payment");
const Bill = require("../models/Bill");
const Appointment = require("../models/Appointment");
const Vehicle = require("../models/Vehicle");
const Service = require("../models/Service");
const User = require("../models/User");
const WalletTransaction = require("../models/WalletTransaction");
const StoreOrder = require("../models/StoreOrder");
const { calculateCouponDiscount } = require("./couponController");
const {
  isValidObjectId,
  isStartOfTodayOrLater,
  isNonEmptyString,
  toFiniteNumber,
  getIstDayBounds
} = require("../utils/validators");
const { createNotification } = require("../utils/notify");

const TIME_SLOTS = [
  "09:00 AM - 11:00 AM",
  "11:00 AM - 01:00 PM",
  "02:00 PM - 04:00 PM",
  "04:00 PM - 06:00 PM"
];

const PURPOSES = ["BILL", "WALLET", "BOOKING", "GOSTORE"];
const BOOKING_TERMINAL_STATUSES = ["COMPLETED", "CANCELLED", "REJECTED"];

async function hasExistingActiveBookingOnDay(vehicleId, dateInput) {
  const bounds = getIstDayBounds(dateInput);
  if (!bounds) return { conflict: false, dayKey: "" };
  const existing = await Appointment.findOne({
    vehicle: vehicleId,
    appointmentDate: { $gte: bounds.start, $lte: bounds.end },
    status: { $nin: BOOKING_TERMINAL_STATUSES }
  });
  return { conflict: Boolean(existing), dayKey: bounds.dayKey };
}

function getRazorpayClient() {
  const keyId = (process.env.RAZORPAY_KEY_ID || "").trim();
  const keySecret = (process.env.RAZORPAY_KEY_SECRET || "").trim();
  if (!keyId || !keySecret) {
    const err = new Error("Razorpay keys are not configured on the server yet. Please set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.");
    err.code = "RAZORPAY_NOT_CONFIGURED";
    throw err;
  }
  return { client: new Razorpay({ key_id: keyId, key_secret: keySecret }), keyId, keySecret };
}

function normalizeStoreItems(items) {
  if (!Array.isArray(items) || items.length === 0) return null;
  const cleaned = [];
  for (const item of items) {
    if (!item || !isNonEmptyString(item.name, 1, 140)) return null;
    const qty = toFiniteNumber(item.quantity ?? 1);
    const price = toFiniteNumber(item.price);
    if (!Number.isInteger(qty) || qty < 1 || Number.isNaN(price) || price <= 0) return null;
    cleaned.push({
      name: item.name.trim(),
      category: typeof item.category === "string" && item.category.trim() ? item.category.trim() : "Accessories",
      price,
      quantity: qty,
      total: qty * price
    });
  }
  return cleaned;
}

async function getConfig(req, res) {
  const keyId = (process.env.RAZORPAY_KEY_ID || "").trim();
  const keySecret = (process.env.RAZORPAY_KEY_SECRET || "").trim();
  res.json({
    success: true,
    configured: Boolean(keyId && keySecret),
    keyId
  });
}

async function createOrder(req, res) {
  try {
    const { purpose, referenceId = "", amount, items, booking, couponCode = "" } = req.body;
    if (!PURPOSES.includes(purpose)) {
      return res.status(400).json({ success: false, message: "Invalid payment purpose" });
    }

    let finalAmount = 0;
    let resolvedRef = typeof referenceId === "string" ? referenceId.trim() : "";
    let metadata = {};

    if (purpose === "BILL") {
      if (!isValidObjectId(resolvedRef)) {
        return res.status(400).json({ success: false, message: "Valid bill referenceId is required" });
      }
      const bill = await Bill.findById(resolvedRef);
      if (!bill) return res.status(404).json({ success: false, message: "Bill not found" });
      if (req.user.role === "USER" && bill.customer.toString() !== req.user._id.toString()) {
        return res.status(403).json({ success: false, message: "Access denied" });
      }
      if (bill.paymentStatus === "PAID") {
        return res.status(400).json({ success: false, message: "Bill is already paid" });
      }
      if (bill.grandTotal <= 0) {
        return res.status(400).json({ success: false, message: "Bill amount must be greater than ₹0" });
      }
      finalAmount = bill.grandTotal;
    } else if (purpose === "WALLET") {
      const parsed = toFiniteNumber(amount);
      if (Number.isNaN(parsed) || parsed < 1 || parsed > 50000) {
        return res.status(400).json({ success: false, message: "Wallet top-up amount must be between ₹1 and ₹50,000" });
      }
      finalAmount = parsed;
    } else if (purpose === "BOOKING") {
      if (resolvedRef) {
        if (!isValidObjectId(resolvedRef)) return res.status(400).json({ success: false, message: "Invalid appointment ID" });
        const appt = await Appointment.findOne({ _id: resolvedRef, customer: req.user._id });
        if (!appt) return res.status(404).json({ success: false, message: "Appointment not found" });
        if (appt.paymentStatus === "PAID") return res.status(400).json({ success: false, message: "Booking is already paid" });
        finalAmount = appt.estimatedCost > 0 ? appt.estimatedCost : toFiniteNumber(amount);
      } else if (booking && typeof booking === "object") {
        const { vehicle, service, appointmentDate, problemDescription = "", timeSlot } = booking;
        const resolvedSlot = timeSlot && TIME_SLOTS.includes(String(timeSlot).trim()) ? String(timeSlot).trim() : TIME_SLOTS[0];
        if (!isValidObjectId(vehicle) || !isValidObjectId(service)) {
          return res.status(400).json({ success: false, message: "Valid vehicle and service IDs are required" });
        }
        const parsedDate = new Date(appointmentDate);
        if (Number.isNaN(parsedDate.getTime()) || !isStartOfTodayOrLater(parsedDate)) {
          return res.status(400).json({ success: false, message: "Appointment date must be today or a future date" });
        }
        const veh = await Vehicle.findOne({ _id: vehicle, user: req.user._id });
        if (!veh) return res.status(400).json({ success: false, message: "Vehicle not found for this user" });
        const svc = await Service.findOne({ _id: service, isActive: true });
        if (!svc) return res.status(400).json({ success: false, message: "Active service not found" });
        const dupCheck = await hasExistingActiveBookingOnDay(vehicle, parsedDate);
        if (dupCheck.conflict) {
          return res.status(409).json({
            success: false,
            message: `This vehicle already has an active service booked on ${dupCheck.dayKey}. Only one service per car per day is allowed.`
          });
        }
        finalAmount = svc.price;
        let discountAmount = 0;
        let appliedCoupon = "";
        if (typeof couponCode === "string" && couponCode.trim()) {
          const disc = await calculateCouponDiscount(couponCode, finalAmount);
          if (!disc.valid) return res.status(400).json({ success: false, message: disc.message });
          discountAmount = disc.discount;
          appliedCoupon = disc.coupon.code;
          finalAmount = Math.max(1, finalAmount - discountAmount);
        }
        metadata = {
          booking: {
            vehicle,
            service,
            appointmentDate: parsedDate.toISOString(),
            timeSlot: resolvedSlot,
            discountAmount,
            couponCode: appliedCoupon,
            problemDescription: typeof problemDescription === "string" ? problemDescription.trim().slice(0, 500) : ""
          }
        };
      } else {
        return res.status(400).json({ success: false, message: "Booking details or appointment referenceId required" });
      }
      if (Number.isNaN(finalAmount) || finalAmount <= 0) {
        return res.status(400).json({ success: false, message: "Booking payment amount must be greater than ₹0" });
      }
    } else if (purpose === "GOSTORE") {
      const normalized = normalizeStoreItems(items);
      if (!normalized) {
        return res.status(400).json({ success: false, message: "Valid GoStore items with positive quantity and price are required" });
      }
      finalAmount = normalized.reduce((sum, item) => sum + item.total, 0);
      if (typeof couponCode === "string" && couponCode.trim()) {
        const disc = await calculateCouponDiscount(couponCode, finalAmount);
        if (!disc.valid) return res.status(400).json({ success: false, message: disc.message });
        finalAmount = Math.max(1, finalAmount - disc.discount);
      }
      metadata = { items: normalized };
    }

    const { client, keyId } = getRazorpayClient();
    const order = await client.orders.create({
      amount: Math.round(finalAmount * 100),
      currency: "INR",
      receipt: `gx_${purpose.toLowerCase()}_${Date.now()}`.slice(0, 40),
      notes: { purpose, userId: req.user._id.toString(), referenceId: resolvedRef }
    });

    const paymentDoc = await Payment.create({
      user: req.user._id,
      purpose,
      referenceId: resolvedRef,
      amount: finalAmount,
      currency: "INR",
      provider: "RAZORPAY",
      razorpayOrderId: order.id,
      status: "CREATED",
      metadata
    });

    res.status(201).json({
      success: true,
      keyId,
      orderId: order.id,
      amount: order.amount,
      amountInRupees: finalAmount,
      currency: order.currency,
      paymentId: paymentDoc._id
    });
  } catch (error) {
    if (error.code === "RAZORPAY_NOT_CONFIGURED") {
      return res.status(503).json({ success: false, message: error.message });
    }
    res.status(500).json({ success: false, message: error.error?.description || error.message });
  }
}

async function applyFulfillment({ payment, userId, provider, razorpayPaymentId = "" }) {
  if (payment.purpose === "BILL") {
    await Bill.findByIdAndUpdate(payment.referenceId, {
      paymentStatus: "PAID",
      paymentMethod: provider === "WALLET" ? "WALLET" : "RAZORPAY"
    });
    await createNotification({
      userId,
      title: "Bill Payment Successful",
      message: `Rs. ${payment.amount} paid successfully via ${provider === "WALLET" ? "GarejX Money" : "Razorpay"}.`,
      type: "PAYMENT",
      referenceId: payment.referenceId
    });
    return { referenceId: payment.referenceId };
  }

  if (payment.purpose === "WALLET") {
    const updatedUser = await User.findByIdAndUpdate(
      userId,
      { $inc: { walletBalance: payment.amount } },
      { new: true }
    );
    await WalletTransaction.create({
      user: userId,
      amount: payment.amount,
      type: "CREDIT",
      description: "Wallet Top-up via Razorpay",
      referenceId: razorpayPaymentId || payment.razorpayOrderId
    });
    await createNotification({
      userId,
      title: "GarejX Money Added",
      message: `Rs. ${payment.amount} added to your GarejX Money wallet. Updated balance: Rs. ${updatedUser?.walletBalance ?? 0}.`,
      type: "PAYMENT",
      referenceId: payment._id
    });
    return { walletBalance: updatedUser?.walletBalance ?? 0 };
  }

  if (payment.purpose === "BOOKING") {
    if (payment.referenceId) {
      const appt = await Appointment.findById(payment.referenceId);
      if (appt) {
        appt.paymentStatus = "PAID";
        appt.paidAmount = payment.amount;
        appt.paymentId = razorpayPaymentId || payment._id.toString();
        if (appt.status === "PENDING") appt.status = "CONFIRMED";
        await appt.save();
        await createNotification({
          userId,
          title: "Booking Confirmed & Paid",
          message: `Your service booking payment of Rs. ${payment.amount} is confirmed.`,
          type: "BOOKING",
          referenceId: appt._id
        });
        return { appointmentId: appt._id };
      }
    }
    const b = payment.metadata?.booking;
    if (b) {
      const appt = await Appointment.create({
        customer: userId,
        vehicle: b.vehicle,
        service: b.service,
        appointmentDate: new Date(b.appointmentDate),
        timeSlot: b.timeSlot || TIME_SLOTS[0],
        problemDescription: b.problemDescription || "",
        status: "CONFIRMED",
        estimatedCost: payment.amount,
        discountAmount: b.discountAmount || 0,
        couponCode: b.couponCode || "",
        paymentStatus: "PAID",
        paidAmount: payment.amount,
        paymentId: razorpayPaymentId || payment._id.toString()
      });
      payment.referenceId = appt._id.toString();
      await payment.save();
      await createNotification({
        userId,
        title: "Booking Confirmed & Paid",
        message: `Your service booking (Rs. ${payment.amount}) is confirmed via ${provider === "WALLET" ? "GarejX Money" : "Razorpay"}.`,
        type: "BOOKING",
        referenceId: appt._id
      });
      return { appointmentId: appt._id };
    }
    return {};
  }

  if (payment.purpose === "GOSTORE") {
    const items = payment.metadata?.items || [];
    const storeOrder = await StoreOrder.create({
      user: userId,
      items,
      totalAmount: payment.amount,
      paymentStatus: "PAID",
      paymentMethod: provider === "WALLET" ? "WALLET" : "RAZORPAY",
      razorpayPaymentId
    });
    payment.referenceId = storeOrder._id.toString();
    await payment.save();
    await createNotification({
      userId,
      title: "GoStore Order Confirmed",
      message: `Your GoStore order of Rs. ${payment.amount} (${items.length} item${items.length > 1 ? "s" : ""}) is confirmed.`,
      type: "PAYMENT",
      referenceId: storeOrder._id
    });
    return { storeOrderId: storeOrder._id };
  }

  return {};
}

async function verifyPayment(req, res) {
  try {
    const { razorpay_order_id, razorpay_payment_id, razorpay_signature, paymentId } = req.body;
    if (!razorpay_order_id || !razorpay_payment_id || !razorpay_signature) {
      return res.status(400).json({ success: false, message: "Incomplete Razorpay verification payload" });
    }

    const { keySecret } = getRazorpayClient();
    const expectedSig = crypto
      .createHmac("sha256", keySecret)
      .update(`${razorpay_order_id}|${razorpay_payment_id}`)
      .digest("hex");

    const sigBuf = Buffer.from(razorpay_signature, "utf8");
    const expectedBuf = Buffer.from(expectedSig, "utf8");
    if (sigBuf.length !== expectedBuf.length || !crypto.timingSafeEqual(sigBuf, expectedBuf)) {
      return res.status(400).json({ success: false, message: "Invalid Razorpay payment signature" });
    }

    const query = isValidObjectId(paymentId)
      ? { _id: paymentId, user: req.user._id }
      : { razorpayOrderId: razorpay_order_id, user: req.user._id };

    const payment = await Payment.findOne(query);
    if (!payment) {
      return res.status(404).json({ success: false, message: "Payment record not found" });
    }
    if (payment.razorpayOrderId !== razorpay_order_id) {
      return res.status(400).json({ success: false, message: "Order ID mismatch" });
    }
    if (payment.status === "PAID") {
      return res.json({ success: true, message: "Payment already verified", payment });
    }

    payment.status = "PAID";
    payment.razorpayPaymentId = razorpay_payment_id;
    payment.razorpaySignature = razorpay_signature;
    await payment.save();

    const fulfillment = await applyFulfillment({
      payment,
      userId: req.user._id,
      provider: "RAZORPAY",
      razorpayPaymentId: razorpay_payment_id
    });

    res.json({
      success: true,
      message: "Payment verified successfully",
      payment,
      ...fulfillment
    });
  } catch (error) {
    if (error.code === "RAZORPAY_NOT_CONFIGURED") {
      return res.status(503).json({ success: false, message: error.message });
    }
    res.status(500).json({ success: false, message: error.message });
  }
}

async function payWithWallet(req, res) {
  try {
    const { purpose, referenceId = "", items, booking, couponCode = "" } = req.body;
    if (!["BILL", "BOOKING", "GOSTORE"].includes(purpose)) {
      return res.status(400).json({ success: false, message: "Wallet payment is supported for BILL, BOOKING, and GOSTORE" });
    }

    let finalAmount = 0;
    let resolvedRef = typeof referenceId === "string" ? referenceId.trim() : "";
    let metadata = {};

    if (purpose === "BILL") {
      if (!isValidObjectId(resolvedRef)) return res.status(400).json({ success: false, message: "Valid bill ID required" });
      const bill = await Bill.findOne({ _id: resolvedRef, customer: req.user._id });
      if (!bill) return res.status(404).json({ success: false, message: "Bill not found" });
      if (bill.paymentStatus === "PAID") return res.status(400).json({ success: false, message: "Bill is already paid" });
      finalAmount = bill.grandTotal;
    } else if (purpose === "BOOKING") {
      if (!booking || typeof booking !== "object") {
        return res.status(400).json({ success: false, message: "Booking details required" });
      }
      const { vehicle, service, appointmentDate, problemDescription = "", timeSlot } = booking;
      const resolvedSlot = timeSlot && TIME_SLOTS.includes(String(timeSlot).trim()) ? String(timeSlot).trim() : TIME_SLOTS[0];
      if (!isValidObjectId(vehicle) || !isValidObjectId(service)) {
        return res.status(400).json({ success: false, message: "Valid vehicle and service IDs required" });
      }
      const parsedDate = new Date(appointmentDate);
      if (Number.isNaN(parsedDate.getTime()) || !isStartOfTodayOrLater(parsedDate)) {
        return res.status(400).json({ success: false, message: "Appointment date cannot be in the past" });
      }
      const veh = await Vehicle.findOne({ _id: vehicle, user: req.user._id });
      if (!veh) return res.status(400).json({ success: false, message: "Vehicle not found for this user" });
      const svc = await Service.findOne({ _id: service, isActive: true });
      if (!svc) return res.status(400).json({ success: false, message: "Active service not found" });
      const dupCheck = await hasExistingActiveBookingOnDay(vehicle, parsedDate);
      if (dupCheck.conflict) {
        return res.status(409).json({
          success: false,
          message: `This vehicle already has an active service booked on ${dupCheck.dayKey}. Only one service per car per day is allowed.`
        });
      }
      finalAmount = svc.price;
      let discountAmount = 0;
      let appliedCoupon = "";
      if (typeof couponCode === "string" && couponCode.trim()) {
        const disc = await calculateCouponDiscount(couponCode, finalAmount);
        if (!disc.valid) return res.status(400).json({ success: false, message: disc.message });
        discountAmount = disc.discount;
        appliedCoupon = disc.coupon.code;
        finalAmount = Math.max(1, finalAmount - discountAmount);
      }
      metadata = {
        booking: {
          vehicle,
          service,
          appointmentDate: parsedDate.toISOString(),
          timeSlot: resolvedSlot,
          discountAmount,
          couponCode: appliedCoupon,
          problemDescription: typeof problemDescription === "string" ? problemDescription.trim().slice(0, 500) : ""
        }
      };
    } else if (purpose === "GOSTORE") {
      const normalized = normalizeStoreItems(items);
      if (!normalized) return res.status(400).json({ success: false, message: "Valid store items required" });
      finalAmount = normalized.reduce((sum, item) => sum + item.total, 0);
      if (typeof couponCode === "string" && couponCode.trim()) {
        const disc = await calculateCouponDiscount(couponCode, finalAmount);
        if (!disc.valid) return res.status(400).json({ success: false, message: disc.message });
        finalAmount = Math.max(1, finalAmount - disc.discount);
      }
      metadata = { items: normalized };
    }

    if (finalAmount <= 0) {
      return res.status(400).json({ success: false, message: "Payable amount must be greater than ₹0" });
    }

    const updatedUser = await User.findOneAndUpdate(
      { _id: req.user._id, walletBalance: { $gte: finalAmount } },
      { $inc: { walletBalance: -finalAmount } },
      { new: true }
    );
    if (!updatedUser) {
      return res.status(400).json({ success: false, message: "Insufficient GarejX Money wallet balance" });
    }

    const payment = await Payment.create({
      user: req.user._id,
      purpose,
      referenceId: resolvedRef,
      amount: finalAmount,
      currency: "INR",
      provider: "WALLET",
      status: "PAID",
      metadata
    });

    await WalletTransaction.create({
      user: req.user._id,
      amount: finalAmount,
      type: "DEBIT",
      description: `Paid via GarejX Money (${purpose})`,
      referenceId: payment._id.toString()
    });

    const fulfillment = await applyFulfillment({ payment, userId: req.user._id, provider: "WALLET" });

    res.json({
      success: true,
      message: "Paid successfully using GarejX Money",
      walletBalance: updatedUser.walletBalance,
      payment,
      ...fulfillment
    });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function getStoreOrders(req, res) {
  try {
    const orders = await StoreOrder.find({ user: req.user._id }).sort({ createdAt: -1 });
    res.json({ success: true, count: orders.length, orders });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function getAllStoreOrders(req, res) {
  try {
    const orders = await StoreOrder.find()
      .populate("user", "name email phone")
      .sort({ createdAt: -1 });
    res.json({ success: true, count: orders.length, orders });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function updateStoreOrderStatus(req, res) {
  try {
    if (!isValidObjectId(req.params.id)) {
      return res.status(400).json({ success: false, message: "Invalid order ID" });
    }
    const { status } = req.body;
    if (!["PLACED", "SHIPPED", "DELIVERED", "CANCELLED"].includes(status)) {
      return res.status(400).json({ success: false, message: "Invalid store order status" });
    }
    const order = await StoreOrder.findByIdAndUpdate(
      req.params.id,
      { status },
      { new: true }
    ).populate("user", "name email phone");
    if (!order) {
      return res.status(404).json({ success: false, message: "Store order not found" });
    }
    await createNotification({
      userId: order.user?._id || order.user,
      title: `GoStore Order ${status}`,
      message: `Your GoStore accessories order (#${order._id.toString().slice(-6).toUpperCase()}) is now ${status}.`,
      type: "PAYMENT",
      referenceId: order._id
    });
    res.json({ success: true, order });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

module.exports = {
  getConfig,
  createOrder,
  verifyPayment,
  payWithWallet,
  getStoreOrders,
  getAllStoreOrders,
  updateStoreOrderStatus
};
