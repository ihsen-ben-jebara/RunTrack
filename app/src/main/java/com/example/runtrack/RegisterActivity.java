package com.example.runtrack;

import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    private static final int MDP_MIN = 6;

    private SQLiteDatabase bdd;
    private EditText etNom, etEmail, etMdp, etMdp2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        bdd = DatabaseHelper.getBdd(this);

        etNom = (EditText) findViewById(R.id.etNom);
        etEmail = (EditText) findViewById(R.id.etEmail);
        etMdp = (EditText) findViewById(R.id.etMdp);
        etMdp2 = (EditText) findViewById(R.id.etMdp2);

        findViewById(R.id.btnInscrire).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                inscrire();
            }
        });
    }

    private void inscrire() {
        String nom = etNom.getText().toString().trim();
        String email = etEmail.getText().toString().trim().toLowerCase();
        String mdp = etMdp.getText().toString();

        if (nom.isEmpty()) {
            etNom.setError(getString(R.string.erreur_champ_vide));
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.erreur_email));
            return;
        }
        if (mdp.length() < MDP_MIN) {
            etMdp.setError(getString(R.string.erreur_mdp_court));
            return;
        }
        if (!mdp.equals(etMdp2.getText().toString())) {
            etMdp2.setError(getString(R.string.erreur_mdp_different));
            return;
        }
        if (TableUtilisateurs.existe(bdd, email)) {
            etEmail.setError(getString(R.string.erreur_email_pris));
            return;
        }

        // Nouveau compte = rôle coureur, objectif 10 km par semaine. Envoyé au serveur à la prochaine synchronisation.
        TableUtilisateurs.insert(bdd, nom, email, Securite.sha256(mdp), "coureur", 10, false);
        Session.connecter(this, email);
        Toast.makeText(this, R.string.compte_cree, Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
