package com.umayer.speedscreen;

import android.Manifest;
import android.app.Activity;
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
    private int step = 0;

    private final Runnable stale = () -> text.setText("--");

    private final Runnable shift = new Runnable() {
        public void run() {
            int[][] p = {{0,0},{40,30},{-40,30},{-40,-30},{40,-30}};
            step = (step + 1) % p.length;
            text.setTranslationX(p[step][0]);
            text.setTranslationY(p[step][1]);
            handler.postDelayed(this, 60000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        text = new TextView(this);
        text.setText("--");
        text.setTextSize(140);
        text.setTextColor(Color.rgb(150, 150, 150));
        text.setBackgroundColor(Color.BLACK);
        text.setGravity(Gravity.CENTER);
        setContentView(text);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 0.1f;
        getWindow().setAttributes(lp);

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
        text.setText(String.valueOf(Math.round(l.getSpeed() * 3.6f)));
        handler.removeCallbacks(stale);
        handler.postDelayed(stale, 5000);
    }

    @Override public void onProviderEnabled(String p) {}
    @Override public void onProviderDisabled(String p) { text.setText("--"); }
    @Override public void onStatusChanged(String p, int s, Bundle e) {}
}
