package com.example.runtrack;

import android.content.ContentValues;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.IOException;

public class LoginActivity extends AppCompatActivity {

    private SQLiteDatabase bdd;
    private EditText etEmail, etMdp;
    private Button btnConnexion;
    private ProgressBar pbChargement;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        bdd = DatabaseHelper.getBdd(this);

        // Déjà connecté (SharedPreferences) : on va directement à l'accueil
        if (Session.getEmail(this) != null) {
            ouvrirAccueil();
            return;
        }

        setContentView(R.layout.activity_login);
        etEmail = (EditText) findViewById(R.id.etEmail);
        etMdp = (EditText) findViewById(R.id.etMdp);
        btnConnexion = (Button) findViewById(R.id.btnConnexion);
        pbChargement = (ProgressBar) findViewById(R.id.pbChargement);

        btnConnexion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                seConnecter();
            }
        });
        findViewById(R.id.tvInscription).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            }
        });
    }

    private void seConnecter() {
        final String email = etEmail.getText().toString().trim().toLowerCase();
        String mdp = etMdp.getText().toString();
        if (email.isEmpty()) {
            etEmail.setError(getString(R.string.erreur_champ_vide));
            return;
        }
        if (mdp.isEmpty()) {
            etMdp.setError(getString(R.string.erreur_champ_vide));
            return;
        }
        final String hash = Securite.sha256(mdp);

        // 1. Compte présent sur ce téléphone
        if (TableUtilisateurs.connexion(bdd, email, hash) != null) {
            Session.connecter(this, email);
            ouvrirAccueil();
            return;
        }

        // 2. Sinon on demande au serveur (compte créé sur un autre appareil)
        pbChargement.setVisibility(View.VISIBLE);
        btnConnexion.setEnabled(false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String erreur = null;
                try {
                    ContentValues params = new ContentValues();
                    params.put("email", email);
                    params.put("mdp", hash);
                    JSONObject u = Api.post("login.php", params);
                    TableUtilisateurs.insert(bdd, u.getString("nom"), email, hash,
                            u.getString("role"), u.getInt("objectif"), true);
                } catch (IOException e) {
                    erreur = getString(R.string.erreur_connexion_hors_ligne);
                } catch (Exception e) {
                    erreur = e.getMessage();
                }
                final String message = erreur;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        pbChargement.setVisibility(View.GONE);
                        btnConnexion.setEnabled(true);
                        if (message == null) {
                            Session.connecter(LoginActivity.this, email);
                            ouvrirAccueil();
                        } else {
                            Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    private void ouvrirAccueil() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
