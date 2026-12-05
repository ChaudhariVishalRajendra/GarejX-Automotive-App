export const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
export const INDIAN_PHONE_REGEX = /^(\+91|91|0)?[6-9]\d{9}$/;
export const TIME_HHMM_REGEX = /^([01]\d|2[0-3]):([0-5]\d)$/;

export function isValidEmail(email) {
  return typeof email === "string" && EMAIL_REGEX.test(email.trim());
}

export function isValidIndianPhone(phone) {
  if (typeof phone !== "string") return false;
  const cleaned = phone.replace(/[\s\-()]/g, "");
  return INDIAN_PHONE_REGEX.test(cleaned);
}

export function isValidTimeHHMM(t) {
  return typeof t === "string" && TIME_HHMM_REGEX.test(t.trim());
}

export function parseFiniteNumber(val) {
  if (val === null || val === undefined || String(val).trim() === "") return NaN;
  const n = Number(val);
  return Number.isFinite(n) ? n : NaN;
}
