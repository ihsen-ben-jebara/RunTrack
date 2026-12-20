package com.example.runtrack;

import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

/** Accueil : objectif de la semaine en km (ProgressBar), menu, synchronisation. */
public class MainActivity extends AppCompatActivity {

    private SQLiteDatabase bdd;
    private String email;
    private TextView tvBienvenue, tvObjectif, tvSync;
    private ProgressBar pbObjectif, pbSync;
    private Button btnSync;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        bdd = DatabaseHelper.getBdd(this);
        email = Session.getEmail(this);
        Utilisateur utilisateur = TableUtilisateurs.get(bdd, email);
        if (utilisateur == null) {
            deconnecter();
            return;
        }

        setContentView(R.layout.activity_main);
        tvBienvenue = (TextView) findViewById(R.id.tvBienvenue);
        tvObjectif = (TextView) findViewById(R.id.tvObjectif);
        tvSync = (TextView) findViewById(R.id.tvSync);
        pbObjectif = (ProgressBar) findViewById(R.id.pbObjectif);
        pbSync = (ProgressBar) findViewById(R.id.pbSync);
        btnSync = (Button) findViewById(R.id.btnSync);

        // Privilège coach (admin) : seul le coach voit la gestion des défis
        findViewById(R.id.btnDefis).setVisibility(utilisateur.estAdmin() ? View.VISIBLE : View.GONE);

        ouvrirSur(R.id.btnCourse, CourseActivity.class);
        ouvrirSur(R.id.btnHistorique, HistoriqueActivity.class);
        ouvrirSur(R.id.btnDefis, DefisActivity.class);
        ouvrirSur(R.id.btnProfil, ProfilActivity.class);

        btnSync.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                synchroniser();
            }
        });
        findViewById(R.id.btnDeconnexion).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deconnecter();
            }
        });

        synchroniser();   // synchronisation automatique à l'ouverture
    }

    @Override
    protected void onResume() {
        super.onResume();
        afficher();       // au retour d'une course ou du profil
    }

    private void ouvrirSur(int idBouton, final Class<?> activite) {
        findViewById(idBouton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, activite));
            }
        });
    }

    private void afficher() {
        Utilisateur u = TableUtilisateurs.get(bdd, email);
        tvBienvenue.setText(getString(u.estAdmin() ? R.string.bonjour_admin : R.string.bonjour, u.nom));

        int metres = TableCourses.metresDepuis(bdd, email, debutDeSemaine());
        int objectifM = u.objectif * 1000;
        pbObjectif.setMax(objectifM);
        pbObjectif.setProgress(Math.min(metres, objectifM));
        tvObjectif.setText(getString(metres >= objectifM ? R.string.objectif_atteint : R.string.objectif_progres,
                metres / 1000.0, u.objectif));
    }

    /** Lundi 00:00 de la semaine en cours. */
    private static long debutDeSemaine() {
        Calendar c = Calendar.getInstance();
        c.setFirstDayOfWeek(Calendar.MONDAY);
        c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private void synchroniser() {
        btnSync.setEnabled(false);
        pbSync.setVisibility(View.VISIBLE);
        tvSync.setText(R.string.sync_en_cours);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String resultat;
                try {
                    resultat = Synchro.executer(bdd, email);
                } catch (Exception e) {
                    resultat = getString(R.string.sync_echec);
                }
                final String message = resultat;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        pbSync.setVisibility(View.GONE);
                        btnSync.setEnabled(true);
                        tvSync.setText(message);
                        afficher();   // des courses ont pu arriver du serveur
                    }
                });
            }
        }).start();
    }

    private void deconnecter() {
        Session.deconnecter(this);
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
