package com.example.bramvberlo.dedicatedsensorsystemtodatabase;

import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Binder;
import android.os.Looper;
import android.widget.Toast;

/*



*/

public class GpsTimeService extends Service {

    private final IBinder gpsClientBinder = new gpsBinder();

    public GpsTimeService() {
    }

    @Override
    public IBinder onBind(Intent intent) {
        return gpsClientBinder;
    }

    private long currentOffset;
    private String timeStamp;
    private String latitude;
    private String longitude;


    Context context;
    Handler handler;
    private LocationManager gpsManager;
    private LocationListener gpsListener;

    //noSQLdatabase service
    noSQLdatabaseService noSQLdatabase;
    boolean isNoSQLdatabaseBound = false;

    public void onCreate() {
        currentOffset = 0;
        context = getBaseContext();
        handler = new Handler(Looper.getMainLooper());

        //NoSQL database service
        Intent noSQLdatabaseIntent = new Intent(this, noSQLdatabaseService.class);
        bindService(noSQLdatabaseIntent, noSQLdatabaseConnection, Context.BIND_AUTO_CREATE);

        gpsManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        gpsListener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                currentOffset = location.getTime()-System.currentTimeMillis();
                timeStamp = String.valueOf(System.currentTimeMillis() + currentOffset);
                latitude = String.valueOf(location.getLatitude());
                longitude = String.valueOf(location.getLongitude());
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {

            }

            @Override
            public void onProviderEnabled(String provider) {

            }

            @Override
            public void onProviderDisabled(String provider) {
                if (context != null) {
                    handler.post(new Runnable() {
                        public void run() {
                            Toast.makeText(getApplicationContext(), "GPS services disabled, please enable gps", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
                Intent gpsOptionsIntent = new Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                startActivity(gpsOptionsIntent);
            }
        };
        gpsManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1, 0, gpsListener);
    }

    long returnGpsTimeOffset() {
        return currentOffset;
    }

    String returnGpsData() {
        return latitude.concat(",").concat(longitude).concat(",").concat(timeStamp);
    }

    private ServiceConnection noSQLdatabaseConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            noSQLdatabaseService.localNoSQLbinder binder = (noSQLdatabaseService.localNoSQLbinder) service;
            noSQLdatabase = binder.getService();
            isNoSQLdatabaseBound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isNoSQLdatabaseBound = false;
        }
    };

    public class gpsBinder extends Binder {
        GpsTimeService getService() {
            return GpsTimeService.this;
        }
    }
}
