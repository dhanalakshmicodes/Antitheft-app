package com.example.antitheftsms;

import android.app.NotificationManager;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.telephony.SmsMessage;
import android.util.Log;

public class SmsReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        Bundle bundle = intent.getExtras();
        if (bundle == null) return;

        Object[] pdus = (Object[]) bundle.get("pdus");
        if (pdus == null) return;

        SharedPreferences prefs =
                context.getSharedPreferences("AntiTheftPrefs", Context.MODE_PRIVATE);

        String trustedNumber = prefs.getString("trusted_number", null);
        String secretCode = prefs.getString("secret_code", null);

        if (trustedNumber == null || secretCode == null) {
            Log.d("SMS", "Settings not configured");
            return;
        }

        // Normalize trusted number
        String[] trustedList = trustedNumber.split(",");
        for (Object pdu : pdus) {

            SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu);
            String sender = sms.getOriginatingAddress();
            String message = sms.getMessageBody();

            if (sender == null || message == null) continue;

            // Normalize sender
            String senderClean = sender.replaceAll("\\D", "");
            if (senderClean.length() > 10)
                senderClean = senderClean.substring(senderClean.length() - 10);
            boolean isTrusted = false;

            for (String t : trustedList) {
                String clean = t.replaceAll("\\D", "");
                if (clean.length() > 10)
                    clean = clean.substring(clean.length() - 10);

                if (senderClean.equals(clean)) {
                    isTrusted = true;
                    break;
                }
            }

            if (!isTrusted) {
                Log.d("SMS", "Untrusted sender: " + sender);
                continue;
            }

            message = message.trim().toLowerCase();
            secretCode = secretCode.toLowerCase();

            if (!message.contains(secretCode)) continue;

            String reply = "";

            /* 🔔 RING COMMAND */
            if (message.contains("ring")) {

                NotificationManager nm =
                        (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

                if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                    AudioManager am =
                            (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);

                    am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
                    reply = "✅ Silent mode overridden successfully";
                    Log.d("SMS", "Phone set to RING");
                } else {
                    reply = "❌ Permission missing: Do Not Disturb access";
                }
            }

            /* 🔒 LOCK COMMAND */
            else if (message.contains("lock")) {

                DevicePolicyManager dpm =
                        (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);

                ComponentName admin =
                        new ComponentName(context, MyDeviceAdminReceiver.class);

                if (dpm != null && dpm.isAdminActive(admin)) {
                    dpm.lockNow();
                    reply = "🔒 Device locked successfully";
                    Log.d("SMS", "Device locked");
                } else {
                    reply = "❌ Device admin not enabled";
                }
            }

            /* ℹ STATUS COMMAND */
            else if (message.contains("status")) {

                AudioManager am =
                        (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);

                String mode =
                        am.getRingerMode() == AudioManager.RINGER_MODE_NORMAL
                                ? "NORMAL"
                                : "SILENT";

                reply = "📱 Phone Status\n🔔 Ringer: " + mode;
            }

            /* 📩 AUTO REPLY */
            if (!reply.isEmpty()) {
                SmsManager smsManager = SmsManager.getDefault();
                smsManager.sendTextMessage(sender, null, reply, null, null);
            }
        }
    }
}