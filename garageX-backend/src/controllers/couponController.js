const mongoose = require("mongoose");
const Coupon = require("../models/Coupon");
const { isNonEmptyString, toFiniteNumber } = require("../utils/validators");

async function ensureDefaultCoupons() {
  const count = await Coupon.countDocuments();
  if (count === 0) {
    await Coupon.insertMany([
      {
        code: "WELCOME200",
        description: "Flat Rs. 200 off on bookings or GoStore orders above Rs. 999",
        discountType: "FLAT",
        discountValue: 200,
        minOrderAmount: 999,
        maxDiscount: 200,
        isActive: true
      },
      {
        code: "MONSOON15",
        description: "15% off up to Rs. 500 on car servicing",
        discountType: "PERCENT",
        discountValue: 15,
        minOrderAmount: 500,
        maxDiscount: 500,
        isActive: true
      }
    ]);
  }
}

async function calculateCouponDiscount(code, orderAmount) {
  if (!code || typeof code !== "string" || !code.trim()) {
    return { valid: false, discount: 0, message: "Coupon code is required" };
  }
  await ensureDefaultCoupons();
  const cleanCode = code.trim().toUpperCase();
  const coupon = await Coupon.findOne({ code: cleanCode, isActive: true });
  if (!coupon) {
    return { valid: false, discount: 0, message: "Invalid or inactive coupon code" };
  }
  if (coupon.expiresAt && new Date(coupon.expiresAt).getTime() < Date.now()) {
    return { valid: false, discount: 0, message: "This coupon has expired" };
  }
  if (orderAmount < coupon.minOrderAmount) {
    return {
      valid: false,
      discount: 0,
      message: `Minimum order of Rs. ${coupon.minOrderAmount} required for ${cleanCode}`
    };
  }
  let discount = 0;
  if (coupon.discountType === "PERCENT") {
    discount = Math.round((orderAmount * coupon.discountValue) / 100);
    if (coupon.maxDiscount > 0) {
      discount = Math.min(discount, coupon.maxDiscount);
    }
  } else {
    discount = coupon.discountValue;
  }
  discount = Math.max(0, Math.min(discount, Math.max(0, orderAmount - 1)));
  return { valid: true, discount, coupon, message: `Coupon ${cleanCode} applied (-Rs. ${discount})` };
}

async function listCoupons(req, res) {
  try {
    await ensureDefaultCoupons();
    const filter = req.user.role === "ADMIN" ? {} : { isActive: true };
    const coupons = await Coupon.find(filter).sort({ createdAt: -1 });
    res.json({ success: true, count: coupons.length, coupons });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function validateCoupon(req, res) {
  try {
    const code = req.query.code || req.body.code;
    const amount = toFiniteNumber(req.query.amount ?? req.body.amount ?? 0);
    if (Number.isNaN(amount) || amount <= 0) {
      return res.status(400).json({ success: false, message: "Valid order amount is required" });
    }
    const result = await calculateCouponDiscount(code, amount);
    if (!result.valid) {
      return res.status(400).json({ success: false, message: result.message });
    }
    res.json({
      success: true,
      code: result.coupon.code,
      discount: result.discount,
      finalAmount: Math.max(1, amount - result.discount),
      message: result.message
    });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function createCoupon(req, res) {
  try {
    const { code, description = "", discountType = "FLAT", discountValue, minOrderAmount = 0, maxDiscount = 0, expiresAt } = req.body;
    if (!isNonEmptyString(code, 3, 24)) {
      return res.status(400).json({ success: false, message: "Coupon code must be 3-24 characters" });
    }
    if (!["FLAT", "PERCENT"].includes(discountType)) {
      return res.status(400).json({ success: false, message: "discountType must be FLAT or PERCENT" });
    }
    const val = toFiniteNumber(discountValue);
    if (Number.isNaN(val) || val <= 0 || (discountType === "PERCENT" && val > 90)) {
      return res.status(400).json({ success: false, message: "Enter a valid discountValue" });
    }
    const minAmt = toFiniteNumber(minOrderAmount);
    const maxDisc = toFiniteNumber(maxDiscount);
    const coupon = await Coupon.create({
      code: code.trim().toUpperCase(),
      description: String(description).trim().slice(0, 200),
      discountType,
      discountValue: val,
      minOrderAmount: Number.isNaN(minAmt) || minAmt < 0 ? 0 : minAmt,
      maxDiscount: Number.isNaN(maxDisc) || maxDisc < 0 ? 0 : maxDisc,
      expiresAt: expiresAt ? new Date(expiresAt) : null,
      isActive: true
    });
    res.status(201).json({ success: true, message: "Coupon created", coupon });
  } catch (error) {
    if (error.code === 11000) return res.status(409).json({ success: false, message: "Coupon code already exists" });
    res.status(400).json({ success: false, message: error.message });
  }
}

async function toggleCoupon(req, res) {
  try {
    if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid coupon ID" });
    const coupon = await Coupon.findById(req.params.id);
    if (!coupon) return res.status(404).json({ success: false, message: "Coupon not found" });
    coupon.isActive = !coupon.isActive;
    await coupon.save();
    res.json({ success: true, coupon });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

async function deleteCoupon(req, res) {
  try {
    if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid coupon ID" });
    const deleted = await Coupon.findByIdAndDelete(req.params.id);
    if (!deleted) return res.status(404).json({ success: false, message: "Coupon not found" });
    res.json({ success: true, message: "Coupon deleted" });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
  }
}

module.exports = {
  calculateCouponDiscount,
  listCoupons,
  validateCoupon,
  createCoupon,
  toggleCoupon,
  deleteCoupon
};
