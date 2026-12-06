const nodemailer = require("nodemailer");

function isSmtpConfigured() {
  return Boolean(process.env.SMTP_EMAIL && process.env.SMTP_PASS);
}

async function sendOtpEmail({ toEmail, otp, recipientName = "GarejX User" }) {
  if (!isSmtpConfigured()) {
    const err = new Error("Email OTP is not configured on the server yet. Please set SMTP_EMAIL and SMTP_PASS.");
    err.code = "SMTP_NOT_CONFIGURED";
    throw err;
  }

  const transporter = nodemailer.createTransport({
    host: process.env.SMTP_HOST || "smtp.gmail.com",
    port: Number(process.env.SMTP_PORT || 465),
    secure: process.env.SMTP_PORT ? Number(process.env.SMTP_PORT) === 465 : true,
    auth: {
      user: process.env.SMTP_EMAIL,
      pass: process.env.SMTP_PASS
    }
  });

  const html = `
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

  await transporter.sendMail({
    from: `"GarejX Automotive" <${process.env.SMTP_EMAIL}>`,
    to: toEmail,
    subject: `${otp} is your GarejX Login OTP`,
    html
  });
}

module.exports = { isSmtpConfigured, sendOtpEmail };
