package com.example.runtrack;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.SimpleCursorAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/**
 * Course sur un défi :
 * - GPS (LocationManager) : mesure la distance parcourue et le point de départ,
 * - Timer (CountDownTimer) : décompte du temps limite du défi,
 * - ProgressBar : distance parcourue / distance du défi.
 * Le défi est réussi si la distance est atteinte avant la fin du temps.
 */
public class CourseActivity extends AppCompatActivity implements LocationListener {

    private static final int CODE_PERMISSION_GPS = 1;
    private static final float PRECISION_MAX_M = 30;   // positions plus imprécises ignorées

    private SQLiteDatabase bdd;
    private String email;
    private LocationManager locationManager;
    private Spinner spDefi;
    private TextView tvTemps, tvDistance, tvGps;
    private ProgressBar pbDistance;
    private Button btnDemarrer, btnArreter;
    private SimpleCursorAdapter adapterDefis;

    private CountDownTimer timer;
    private boolean enCours;
    private String defiUuid;
    private int objectifM;
    private int limiteS;
    private long debutMs;
    private float distanceM;
    private Location derniere;
    private Double latDepart, lngDepart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_course);
        bdd = DatabaseHelper.getBdd(this);
        email = Session.getEmail(this);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        spDefi = (Spinner) findViewById(R.id.spDefi);
        tvTemps = (TextView) findViewById(R.id.tvTemps);
        tvDistance = (TextView) findViewById(R.id.tvDistance);
        tvGps = (TextView) findViewById(R.id.tvGps);
        pbDistance = (ProgressBar) findViewById(R.id.pbDistance);
        btnDemarrer = (Button) findViewById(R.id.btnDemarrer);
        btnArreter = (Button) findViewById(R.id.btnArreter);

        adapterDefis = new SimpleCursorAdapter(this,
                android.R.layout.simple_spinner_item,
                TableDefis.getAll(bdd),
                new String[]{"nom"},
                new int[]{android.R.id.text1}, 0);
        adapterDefis.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDefi.setAdapter(adapterDefis);
        spDefi.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                choisirDefi((Cursor) spDefi.getSelectedItem());
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnDemarrer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                demarrer();
            }
        });
        btnArreter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                terminer(false);   // abandon : enregistré comme non réussi
            }
        });

        setEnCours(false);
    }

    /** Affiche le défi choisi avant le départ. */
    private void choisirDefi(Cursor defi) {
        defiUuid = defi.getString(defi.getColumnIndexOrThrow("uuid"));
        objectifM = defi.getInt(defi.getColumnIndexOrThrow("distance_m"));
        limiteS = defi.getInt(defi.getColumnIndexOrThrow("duree_min")) * 60;
        distanceM = 0;
        pbDistance.setMax(objectifM);
        pbDistance.setProgress(0);
        afficherTemps(limiteS * 1000L);
        afficherDistance();
    }

    @SuppressLint("MissingPermission")   // permission vérifiée juste avant
    private void demarrer() {
        if (spDefi.getSelectedItem() == null) {
            Toast.makeText(this, R.string.aucun_defi, Toast.LENGTH_LONG).show();
            return;
        }
        // 1. Permission GPS (demandée à l'exécution depuis Android 6)
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, CODE_PERMISSION_GPS);
            return;
        }
        // 2. Localisation activée ? Sinon on ouvre les paramètres (intent implicite)
        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            Toast.makeText(this, R.string.activer_gps, Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
            return;
        }

        choisirDefi((Cursor) spDefi.getSelectedItem());
        derniere = null;
        latDepart = null;
        lngDepart = null;
        debutMs = System.currentTimeMillis();
        tvGps.setText(R.string.gps_recherche);
        setEnCours(true);

        // Une position par seconde au plus, ou tous les 2 mètres
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 2, this);

        timer = new CountDownTimer(limiteS * 1000L, 1000) {
            @Override
            public void onTick(long resteMs) {
                afficherTemps(resteMs);
            }

            @Override
            public void onFinish() {
                afficherTemps(0);
                terminer(false);   // temps écoulé avant la distance
            }
        }.start();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CODE_PERMISSION_GPS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                demarrer();
            } else {
                Toast.makeText(this, R.string.permission_refusee, Toast.LENGTH_LONG).show();
            }
        }
    }

    // ---- GPS : LocationListener ----

    @Override
    public void onLocationChanged(Location position) {
        if (!enCours || position.getAccuracy() > PRECISION_MAX_M) return;
        if (derniere == null) {
            latDepart = position.getLatitude();
            lngDepart = position.getLongitude();
            tvGps.setText(R.string.gps_ok);
        } else {
            distanceM += derniere.distanceTo(position);
        }
        derniere = position;
        pbDistance.setProgress((int) Math.min(distanceM, objectifM));
        afficherDistance();
        if (distanceM >= objectifM) {
            terminer(true);
        }
    }

    @Override
    public void onProviderDisabled(String provider) {
        if (enCours) tvGps.setText(R.string.gps_coupe);
    }

    @Override
    public void onProviderEnabled(String provider) {
        if (enCours) tvGps.setText(R.string.gps_recherche);
    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {
        // obligatoire sur Android 10 et moins
    }

    // ---- Fin de course ----

    private void terminer(boolean reussie) {
        if (!enCours) return;
        timer.cancel();
        locationManager.removeUpdates(this);
        setEnCours(false);

        int dureeS = (int) Math.min((System.currentTimeMillis() - debutMs) / 1000, limiteS);
        TableCourses.insert(bdd, email, defiUuid, (int) distanceM, dureeS, reussie,
                latDepart, lngDepart, System.currentTimeMillis());

        tvGps.setText(reussie ? R.string.defi_reussi : R.string.defi_rate);
        Toast.makeText(this, getString(R.string.course_enregistree, distanceM / 1000.0,
                dureeS / 60, dureeS % 60), Toast.LENGTH_LONG).show();
    }

    private void afficherTemps(long ms) {
        long secondes = (ms + 999) / 1000;
        tvTemps.setText(String.format(Locale.FRANCE, "%02d:%02d", secondes / 60, secondes % 60));
    }

    private void afficherDistance() {
        tvDistance.setText(getString(R.string.distance_progres, distanceM / 1000.0, objectifM / 1000.0));
    }

    private void setEnCours(boolean enCours) {
        this.enCours = enCours;
        spDefi.setEnabled(!enCours);
        btnDemarrer.setEnabled(!enCours);
        btnArreter.setEnabled(enCours);
    }

    @Override
    protected void onDestroy() {
        if (enCours) {
            timer.cancel();
            locationManager.removeUpdates(this);
        }
        adapterDefis.changeCursor(null);   // ferme le curseur
        super.onDestroy();
    }
}
