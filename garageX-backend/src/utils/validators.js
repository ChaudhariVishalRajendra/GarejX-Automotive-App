const mongoose = require("mongoose");

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const INDIAN_PHONE_REGEX = /^(\+91|91|0)?[6-9]\d{9}$/;
const INDIAN_PLATE_REGEX = /^([A-Z]{2}[0-9]{1,2}[A-Z]{1,3}[0-9]{4}|[0-9]{2}BH[0-9]{4}[A-Z]{1,2})$/;
const TIME_HHMM_REGEX = /^([01]\d|2[0-3]):([0-5]\d)$/;

function isNonEmptyString(value, minLength = 1, maxLength = 500) {
  if (typeof value !== "string") return false;
  const trimmed = value.trim();
  return trimmed.length >= minLength && trimmed.length <= maxLength;
}

function isValidEmail(email) {
  return typeof email === "string" && EMAIL_REGEX.test(email.trim());
}

function normalizePhone(phone) {
  if (typeof phone !== "string") return "";
  return phone.replace(/[\s\-()]/g, "");
}

function isValidIndianPhone(phone) {
  const cleaned = normalizePhone(phone);
  return INDIAN_PHONE_REGEX.test(cleaned);
}

function normalizeVehicleNumber(plate) {
  if (typeof plate !== "string") return "";
  return plate.trim().toUpperCase().replace(/[\s\-]/g, "");
}

function isValidVehicleNumber(plate) {
  const cleaned = normalizeVehicleNumber(plate);
  return INDIAN_PLATE_REGEX.test(cleaned);
}

function isValidManufacturingYear(year) {
  const num = Number(year);
  const maxYear = new Date().getFullYear() + 1;
  return Number.isInteger(num) && num >= 1980 && num <= maxYear;
}

function isValidTimeHHMM(time) {
  return typeof time === "string" && TIME_HHMM_REGEX.test(time.trim());
}

function isValidHttpUrl(url) {
  if (typeof url !== "string" || !url.trim()) return false;
  try {
    const parsed = new URL(url.trim());
    return parsed.protocol === "http:" || parsed.protocol === "https:";
  } catch {
    return false;
  }
}

function toFiniteNumber(value) {
  if (value === null || value === undefined || value === "") return NaN;
  const num = Number(value);
  return Number.isFinite(num) ? num : NaN;
}

function isValidObjectId(id) {
  return typeof id === "string" && mongoose.isValidObjectId(id);
}

function escapeRegex(str) {
  return String(str).replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

const IST_OFFSET_MS = 5.5 * 60 * 60 * 1000;

function getIstDayKey(dateInput) {
  const d = new Date(dateInput);
  if (Number.isNaN(d.getTime())) return "";
  return new Date(d.getTime() + IST_OFFSET_MS).toISOString().slice(0, 10);
}

function getTodayIstKey() {
  return getIstDayKey(new Date());
}

function getIstDayBounds(dateInput) {
  const key = getIstDayKey(dateInput);
  if (!key) return null;
  const startUtcMs = Date.parse(`${key}T00:00:00.000Z`) - IST_OFFSET_MS;
  const endUtcMs = startUtcMs + 24 * 60 * 60 * 1000 - 1;
  return {
    dayKey: key,
    start: new Date(startUtcMs),
    end: new Date(endUtcMs)
  };
}

function isStartOfTodayOrLater(dateInput) {
  const key = getIstDayKey(dateInput);
  if (!key) return false;
  return key >= getTodayIstKey();
}

module.exports = {
  EMAIL_REGEX,
  INDIAN_PHONE_REGEX,
  INDIAN_PLATE_REGEX,
  TIME_HHMM_REGEX,
  isNonEmptyString,
  isValidEmail,
  normalizePhone,
  isValidIndianPhone,
  normalizeVehicleNumber,
  isValidVehicleNumber,
  isValidManufacturingYear,
  isValidTimeHHMM,
  isValidHttpUrl,
  toFiniteNumber,
  isValidObjectId,
  escapeRegex,
  getIstDayKey,
  getTodayIstKey,
  getIstDayBounds,
  isStartOfTodayOrLater
};
