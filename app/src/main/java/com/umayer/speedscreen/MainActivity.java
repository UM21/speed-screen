package com.umayer.speedscreen;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.*;
import android.os.*;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

public class MainActivity extends Activity implements LocationListener {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView text;
    private LocationManager manager;
    private SharedPreferences prefs;
    private float speed = -1; // m/s
    private int step = 0;

    private final String[] titles = {"লেখার সাইজ", "রঙ", "ব্রাইটনেস", "একক", "স্পিড সতর্কতা", "HUD মোড"};
    private final String[] keys = {"size", "color", "bright", "unit", "limit", "hud"};
    private final String[][] options = {
            {"ছোট", "মাঝারি", "বড়", "অনেক বড়"},
            {"ধূসর", "সবুজ", "লাল", "অ্যাম্বার"},
            {"খুব কম", "কম", "মাঝারি", "পূর্ণ"},
            {"km/h", "mph"},
            {"বন্ধ", "40", "50", "60", "80", "100", "120"},
            {"বন্ধ", "চালু"}
    };
    private final int[] defaults = {1, 0, 1, 0, 0, 0};

    private final Runnable stale = () -> { speed = -1; show(); };

    private final Runnable shift = new Runnable() {
        public void run() {
            int[][] p = {{0,0},{30,30},{-30,30},{-30,-30},{30,-30}};
            step = (step + 1) % p.length;
            text.setTranslationX(p[step][0]);
            text.setTranslationY(p[step][1]);
            handler.postDelayed(this, 60000);
        }
    };

    private int get(int i) { return prefs.getInt(keys[i], defaults[i]); }

    private void show() {
        int[] sizes = {100, 140, 180, 210};
        int[] colors = {Color.rgb(150,150,150), Color.rgb(0,200,80),
                Color.rgb(180,0,0), Color.rgb(255,170,0)};
        float[] levels = {0.01f, 0.1f, 0.4f, 1f};

        float value = speed * (get(3) == 0 ? 3.6f : 2.23694f);
        int limit = get(4) == 0 ? 0 : Integer.parseInt(options[4][get(4)]);
        boolean over = speed >= 0 && limit > 0 && Math.round(value) > limit;

        text.setText(speed < 0 ? "--" : String.valueOf(Math.round(value)));
        text.setTextSize(sizes[get(0)]);
        text.setTextColor(over ? Color.RED : colors[get(1)]);
        text.setScaleY(get(5) == 1 ? -1 : 1);

        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = levels[get(2)];
        getWindow().setAttributes(lp);
    }

    private void openSettings() {
        String[] rows = new String[titles.length];
        for (int i = 0; i < titles.length; i++) {
            rows[i] = titles[i] + ": " + options[i][get(i)];
        }
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("সেটিংস")
                .setItems(rows, (d, i) -> choose(i))
                .show();
    }

    private void choose(int i) {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(titles[i])
                .setSingleChoiceItems(options[i], get(i), (d, which) -> {
                    prefs.edit().putInt(keys[i], which).apply();
                    show();
                    d.dismiss();
                })
                .show();
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        text = new TextView(this);
        text.setSingleLine(true);
        text.setBackgroundColor(Color.BLACK);
        text.setGravity(Gravity.CENTER);
        text.setOnLongClickListener(v -> { openSettings(); return true; });
        setContentView(text);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        show();

        manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
        }
        handler.postDelayed(shift, 60000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        manager.removeUpdates(this);
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onLocationChanged(Location l) {
        if (!l.hasSpeed()) return;
        speed = l.getSpeed();
        show();
        handler.removeCallbacks(stale);
        handler.postDelayed(stale, 5000);
    }

    @Override public void onProviderEnabled(String p) {}
    @Override public void onProviderDisabled(String p) { speed = -1; show(); }
    @Override public void onStatusChanged(String p, int s, Bundle e) {}
}
