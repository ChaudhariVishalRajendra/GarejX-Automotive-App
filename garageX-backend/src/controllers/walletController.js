const User = require("../models/User");
const WalletTransaction = require("../models/WalletTransaction");
const { toFiniteNumber } = require("../utils/validators");

exports.getWallet = async (req, res) => {
  try {
    const user = await User.findById(req.user.id).select("walletBalance isClubMember");
    if (!user) {
      return res.status(404).json({ success: false, message: "User not found" });
    }

    const transactions = await WalletTransaction.find({ user: req.user.id }).sort({ createdAt: -1 });

    res.json({
      success: true,
      balance: user.walletBalance ?? 1500,
      isClubMember: user.isClubMember || false,
      annualSavings: 19900,
      transactions
    });
  } catch (err) {
    res.status(500).json({ success: false, message: err.message });
  }
};

exports.addMoney = async (req, res) => {
  try {
    const { amount, description } = req.body;
    const addAmt = toFiniteNumber(amount);
    if (Number.isNaN(addAmt) || addAmt < 1 || addAmt > 50000) {
      return res.status(400).json({ success: false, message: "Top-up amount must be between ₹1 and ₹50,000" });
    }
    if (description !== undefined && (typeof description !== "string" || description.trim().length > 200)) {
      return res.status(400).json({ success: false, message: "Description must be text up to 200 characters" });
    }

    const user = await User.findByIdAndUpdate(
      req.user.id,
      { $inc: { walletBalance: addAmt } },
      { new: true }
    );
    if (!user) {
      return res.status(404).json({ success: false, message: "User not found" });
    }

    const txn = await WalletTransaction.create({
      user: req.user.id,
      amount: addAmt,
      type: "CREDIT",
      description: description && description.trim() ? description.trim() : "Wallet Top-up",
      referenceId: "TXN-" + Date.now()
    });

    res.json({
      success: true,
      balance: user.walletBalance,
      transaction: txn
    });
  } catch (err) {
    res.status(500).json({ success: false, message: err.message });
  }
};
