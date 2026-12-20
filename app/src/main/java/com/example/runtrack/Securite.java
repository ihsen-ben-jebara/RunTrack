package com.example.runtrack;

import java.security.MessageDigest;

public class Securite {

    /** Empreinte SHA-256 en hexadécimal : on ne stocke jamais un mot de passe en clair. */
    public static String sha256(String texte) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(texte.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
