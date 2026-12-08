const mongoose = require("mongoose");
const Bill = require("../models/Bill");
const Appointment = require("../models/Appointment");
const { isNonEmptyString, isValidObjectId, toFiniteNumber } = require("../utils/validators");
const { createNotification } = require("../utils/notify");

const PAYMENT_STATUSES = ["PENDING", "PAID"];
const PAYMENT_METHODS = ["CASH", "UPI", "CARD", "RAZORPAY", "WALLET", "OTHER"];

async function createBill(req, res) {
  try {
    const { appointment, items, tax = 0, discount = 0, paymentMethod = "CASH" } = req.body;
    if (!isValidObjectId(appointment)) {
      return res.status(400).json({ success: false, message: "Valid appointment ID is required" });
    }
    if (!Array.isArray(items) || items.length === 0) {
      return res.status(400).json({ success: false, message: "At least one bill item is required" });
    }
    if (!PAYMENT_METHODS.includes(paymentMethod)) {
      return res.status(400).json({ success: false, message: "Invalid paymentMethod" });
    }

    const parsedTax = toFiniteNumber(tax);
    const parsedDiscount = toFiniteNumber(discount);
    if (Number.isNaN(parsedTax) || parsedTax < 0) {
      return res.status(400).json({ success: false, message: "Tax must be a non-negative number" });
    }
    if (Number.isNaN(parsedDiscount) || parsedDiscount < 0) {
      return res.status(400).json({ success: false, message: "Discount must be a non-negative number" });
    }

    const billItems = [];
    for (const item of items) {
      if (!item || !isNonEmptyString(item.name, 1, 120)) {
        return res.status(400).json({ success: false, message: "Each bill item must have a valid name" });
      }
      const qty = toFiniteNumber(item.quantity);
      const price = toFiniteNumber(item.price);
      if (!Number.isInteger(qty) || qty < 1) {
        return res.status(400).json({ success: false, message: `Item "${item.name}" quantity must be an integer >= 1` });
      }
      if (Number.isNaN(price) || price < 0) {
        return res.status(400).json({ success: false, message: `Item "${item.name}" price must be >= 0` });
      }
      billItems.push({
        name: item.name.trim(),
        quantity: qty,
        price,
        total: qty * price
      });
    }

    const appointmentData = await Appointment.findById(appointment);
    if (!appointmentData) return res.status(404).json({ success: false, message: "Appointment not found" });

    if (["CANCELLED", "REJECTED"].includes(appointmentData.status)) {
      return res.status(400).json({ success: false, message: `Cannot generate bill for a ${appointmentData.status} appointment` });
    }
    if (req.user.role === "MECHANIC" && appointmentData.mechanic?.toString() !== req.user._id.toString()) {
      return res.status(403).json({ success: false, message: "You can only bill appointments assigned to you" });
    }

    const subtotal = billItems.reduce((sum, item) => sum + item.total, 0);
    if (parsedDiscount > subtotal + parsedTax) {
      return res.status(400).json({ success: false, message: "Discount cannot exceed subtotal plus tax" });
    }
    const grandTotal = subtotal + parsedTax - parsedDiscount;

    const bill = await Bill.create({
      appointment,
      customer: appointmentData.customer,
      items: billItems,
      subtotal,
      tax: parsedTax,
      discount: parsedDiscount,
      grandTotal,
      paymentMethod
    });

    await bill.populate([
      { path: "customer", select: "name email phone" },
      {
        path: "appointment",
        populate: [
          { path: "vehicle" },
          { path: "service" },
          { path: "customer", select: "name email phone" },
          { path: "mechanic", select: "name email phone" }
        ]
      }
    ]);
    await createNotification({
      userId: appointmentData.customer,
      title: "New Invoice Ready",
      message: `Invoice of Rs. ${grandTotal} generated for your service. Pay via Razorpay or GarejX Money.`,
      type: "BILL",
      referenceId: bill._id
    });
    res.status(201).json({ success: true, message: "Bill created", bill });
  } catch (error) {
    if (error.code === 11000) return res.status(409).json({ success: false, message: "Bill already exists for this appointment" });
    res.status(500).json({ success: false, message: error.message });
  }
}

async function getBills(req, res) {
  const filter = req.user.role === "USER" ? { customer: req.user._id } : {};
  const bills = await Bill.find(filter)
    .populate("customer", "name email phone")
    .populate({
      path: "appointment",
      populate: [
        { path: "vehicle" },
        { path: "service" },
        { path: "customer", select: "name email phone" },
        { path: "mechanic", select: "name email phone" }
      ]
    })
    .sort({ createdAt: -1 });
  res.json({ success: true, count: bills.length, bills });
}

async function getBill(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid bill ID" });
  const bill = await Bill.findById(req.params.id)
    .populate("customer", "name email phone")
    .populate({
      path: "appointment",
      populate: [
        { path: "vehicle" },
        { path: "service" },
        { path: "customer", select: "name email phone" },
        { path: "mechanic", select: "name email phone" }
      ]
    });
  if (!bill) return res.status(404).json({ success: false, message: "Bill not found" });
  if (req.user.role === "USER" && bill.customer._id.toString() !== req.user._id.toString()) return res.status(403).json({ success: false, message: "Access denied" });
  res.json({ success: true, bill });
}

async function updatePayment(req, res) {
  if (!mongoose.isValidObjectId(req.params.id)) return res.status(400).json({ success: false, message: "Invalid bill ID" });
  const { paymentStatus, paymentMethod } = req.body;
  if (!paymentStatus && !paymentMethod) {
    return res.status(400).json({ success: false, message: "Payment status or method is required" });
  }
  if (paymentStatus && !PAYMENT_STATUSES.includes(paymentStatus)) {
    return res.status(400).json({ success: false, message: "Invalid paymentStatus" });
  }
  if (paymentMethod && !PAYMENT_METHODS.includes(paymentMethod)) {
    return res.status(400).json({ success: false, message: "Invalid paymentMethod" });
  }

  const bill = await Bill.findById(req.params.id);
  if (!bill) return res.status(404).json({ success: false, message: "Bill not found" });

  if (bill.paymentStatus === "PAID") {
    if (paymentStatus === "PENDING") {
      return res.status(400).json({ success: false, message: "A PAID bill cannot be reverted to PENDING" });
    }
    if (paymentStatus === "PAID") {
      return res.status(400).json({ success: false, message: "This bill is already paid" });
    }
  }

  const wasPaid = bill.paymentStatus === "PAID";
  if (paymentStatus) bill.paymentStatus = paymentStatus;
  if (paymentMethod) bill.paymentMethod = paymentMethod;
  await bill.save();
  await bill.populate("customer", "name email phone");

  if (!wasPaid && bill.paymentStatus === "PAID") {
    await createNotification({
      userId: bill.customer?._id || bill.customer,
      title: "Invoice Paid",
      message: `Payment of Rs. ${bill.grandTotal} received via ${bill.paymentMethod}.`,
      type: "PAYMENT",
      referenceId: bill._id
    });
  }

  res.json({ success: true, message: "Payment updated", bill });
}

module.exports = { createBill, getBills, getBill, updatePayment };
