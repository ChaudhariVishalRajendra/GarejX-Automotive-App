const https = require("https");
const nodemailer = require("nodemailer");

function isEmailConfigured() {
  return Boolean(
    process.env.BREVO_API_KEY ||
      process.env.RESEND_API_KEY ||
      process.env.EMAIL_WEBHOOK_URL ||
      (process.env.SMTP_EMAIL && process.env.SMTP_PASS)
  );
}

function postJsonHttps(urlString, headers, payload) {
  return new Promise((resolve, reject) => {
    const url = new URL(urlString);
    const body = JSON.stringify(payload);
    const req = https.request(
      {
        hostname: url.hostname,
        port: url.port || 443,
        path: url.pathname + url.search,
        method: "POST",
        timeout: 10000,
        headers: {
          "Content-Type": "application/json",
          "Content-Length": Buffer.byteLength(body),
          ...headers
        }
      },
      (res) => {
        let raw = "";
        res.on("data", (c) => (raw += c));
        res.on("end", () => {
          if (res.statusCode >= 200 && res.statusCode < 400) {
            return resolve(raw);
          }
          reject(new Error(`Email API error (${res.statusCode}): ${raw.slice(0, 200)}`));
        });
      }
    );
    req.on("timeout", () => {
      req.destroy(new Error("Email API request timed out"));
    });
    req.on("error", reject);
    req.write(body);
    req.end();
  });
}

function buildOtpHtml({ otp, recipientName }) {
  return `
    <div style="font-family: Arial, sans-serif; max-width: 480px; margin: 0 auto; border: 1px solid #E5D6C8; border-radius: 12px; overflow: hidden;">
      <div style="background: #6B1D2F; padding: 20px; text-align: center; color: #FDFBF7;">
        <h2 style="margin: 0;">GarejX Automotive</h2>
        <p style="margin: 4px 0 0; font-size: 13px;">One-Time Login Verification</p>
      </div>
      <div style="padding: 24px; background: #FFFFFF; color: #2B231E;">
        <p style="margin-top: 0;">Hello ${recipientName},</p>
        <p>Use the verification code below to sign in to your GarejX account. This code expires in <strong>5 minutes</strong>.</p>
        <div style="background: #FDFBF7; border: 1px dashed #6B1D2F; border-radius: 8px; padding: 14px; text-align: center; margin: 20px 0;">
          <span style="font-size: 28px; font-weight: bold; letter-spacing: 6px; color: #6B1D2F;">${otp}</span>
        </div>
        <p style="font-size: 12px; color: #6B625C; margin-bottom: 0;">If you did not request this code, please ignore this email.</p>
      </div>
    </div>
  `;
}

async function sendOtpEmail({ toEmail, otp, recipientName = "GarejX User" }) {
  if (!isEmailConfigured()) {
    const err = new Error("Email OTP is not configured on the server. Set BREVO_API_KEY, RESEND_API_KEY, or EMAIL_WEBHOOK_URL.");
    err.code = "SMTP_NOT_CONFIGURED";
    throw err;
  }

  const subject = `${otp} is your GarejX Login OTP`;
  const html = buildOtpHtml({ otp, recipientName });
  const senderEmail = process.env.SMTP_EMAIL || "noreply@garejx.com";

  // 1. Brevo HTTP API (Port 443 - Works 100% on Render Free Tier)
  if (process.env.BREVO_API_KEY) {
    await postJsonHttps(
      "https://api.brevo.com/v3/smtp/email",
      { "api-key": process.env.BREVO_API_KEY.trim() },
      {
        sender: { name: "GarejX Automotive", email: senderEmail },
        to: [{ email: toEmail, name: recipientName }],
        subject,
        htmlContent: html
      }
    );
    return;
  }

  // 2. Resend HTTP API (Port 443 - Works 100% on Render Free Tier)
  if (process.env.RESEND_API_KEY) {
    await postJsonHttps(
      "https://api.resend.com/emails",
      { Authorization: `Bearer ${process.env.RESEND_API_KEY.trim()}` },
      {
        from: process.env.RESEND_FROM || "GarejX Automotive <onboarding@resend.dev>",
        to: [toEmail],
        subject,
        html
      }
    );
    return;
  }

  // 3. Google Apps Script / Custom HTTPS Webhook (Port 443 - 100% Free Gmail relay)
  if (process.env.EMAIL_WEBHOOK_URL) {
    await postJsonHttps(
      process.env.EMAIL_WEBHOOK_URL.trim(),
      {},
      { to: toEmail, subject, html, otp, recipientName }
    );
    return;
  }

  // 4. SMTP fallback (Note: Render Free Tier blocks ports 25/465/587; fail fast in 8s instead of hanging)
  const transporter = nodemailer.createTransport({
    host: process.env.SMTP_HOST || "smtp.gmail.com",
    port: Number(process.env.SMTP_PORT || 465),
    secure: process.env.SMTP_PORT ? Number(process.env.SMTP_PORT) === 465 : true,
    connectionTimeout: 8000,
    greetingTimeout: 8000,
    socketTimeout: 10000,
    auth: {
      user: process.env.SMTP_EMAIL,
      pass: process.env.SMTP_PASS
    }
  });

  try {
    await transporter.sendMail({
      from: `"GarejX Automotive" <${process.env.SMTP_EMAIL}>`,
      to: toEmail,
      subject,
      html
    });
  } catch (err) {
    if (err.code === "ETIMEDOUT" || /timeout/i.test(err.message || "")) {
      const wrapped = new Error("SMTP ports (465/587) are blocked on Render Free Tier. Add BREVO_API_KEY or EMAIL_WEBHOOK_URL in Render Environment Variables.");
      wrapped.code = "SMTP_NOT_CONFIGURED";
      throw wrapped;
    }
    throw err;
  }
}

module.exports = { isSmtpConfigured: isEmailConfigured, sendOtpEmail };
