package com.example.runtrack;

public class Utilisateur {
    public final String nom;
    public final String email;
    public final String role;
    public final int objectif;

    public Utilisateur(String nom, String email, String role, int objectif) {
        this.nom = nom;
        this.email = email;
        this.role = role;
        this.objectif = objectif;
    }

    public boolean estAdmin() {
        return "admin".equals(role);
    }
}
