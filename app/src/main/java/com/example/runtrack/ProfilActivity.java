package com.example.runtrack;

import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/** Profil et préférence (objectif en km par semaine) de l'utilisateur connecté. */
public class ProfilActivity extends AppCompatActivity {

    private static final int OBJECTIF_MAX = 500;    // km par semaine

    private SQLiteDatabase bdd;
    private String email;
    private EditText etNom, etObjectif;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profil);
        bdd = DatabaseHelper.getBdd(this);
        email = Session.getEmail(this);
        Utilisateur u = TableUtilisateurs.get(bdd, email);

        etNom = (EditText) findViewById(R.id.etNom);
        etObjectif = (EditText) findViewById(R.id.etObjectif);
        ((TextView) findViewById(R.id.tvEmail)).setText(u.email);
        ((TextView) findViewById(R.id.tvRole)).setText(u.estAdmin() ? R.string.role_admin : R.string.role_coureur);
        etNom.setText(u.nom);
        etObjectif.setText(String.valueOf(u.objectif));

        findViewById(R.id.btnEnregistrer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                enregistrer();
            }
        });
    }

    private void enregistrer() {
        String nom = etNom.getText().toString().trim();
        if (nom.isEmpty()) {
            etNom.setError(getString(R.string.erreur_champ_vide));
            return;
        }
        int objectif;
        try {
            objectif = Integer.parseInt(etObjectif.getText().toString());
        } catch (NumberFormatException e) {
            objectif = 0;
        }
        if (objectif < 1 || objectif > OBJECTIF_MAX) {
            etObjectif.setError(getString(R.string.erreur_objectif));
            return;
        }
        TableUtilisateurs.updateProfil(bdd, email, nom, objectif);
        Toast.makeText(this, R.string.profil_enregistre, Toast.LENGTH_SHORT).show();
        finish();
    }
}
