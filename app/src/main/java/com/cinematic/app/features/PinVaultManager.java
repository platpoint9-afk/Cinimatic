package com.cinematic.app.features;

import android.content.Context;
import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class PinVaultManager {
    private final SharedPreferences prefs;

    public PinVaultManager(Context context) {
        this.prefs = context.getSharedPreferences("cinematic_pin_vault", Context.MODE_PRIVATE);
    }

    public void setPin(String pin) {
        prefs.edit().putString("pin_hash", sha256(pin)).apply();
    }

    public boolean verifyPin(String pin) {
        String saved = prefs.getString("pin_hash", null);
        return saved != null && saved.equals(sha256(pin));
    }

    public boolean hasPin() {
        return prefs.contains("pin_hash");
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
