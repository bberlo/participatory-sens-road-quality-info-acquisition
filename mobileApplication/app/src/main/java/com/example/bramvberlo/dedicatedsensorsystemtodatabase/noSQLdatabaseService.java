package com.example.bramvberlo.dedicatedsensorsystemtodatabase;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import com.couchbase.lite.CouchbaseLiteException;
import com.couchbase.lite.Database;
import com.couchbase.lite.Document;
import com.couchbase.lite.Manager;
import com.couchbase.lite.Query;
import com.couchbase.lite.QueryEnumerator;
import com.couchbase.lite.QueryRow;
import com.couchbase.lite.UnsavedRevision;
import com.couchbase.lite.android.AndroidContext;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/*

 Developer: Bram van Berlo

 Context: CreaTe bachelor graduation project titled 'a participatory sensing system for road quality data acquisition'

 Description: The following service class implements a Couchbase lite NoSQL embedded database for Android that is used to buffer incoming sensor data through Bluetooth 4.0 when a user
 is driving around and does not have an active Wi-Fi connection. The service class also implements a listener that checks if it is possible to send the saved sensor data through
 a HTTP POST request to the main server.

 The class has been made with help of the following tutorials:
 - https://www.youtube.com/watch?v=mQZuHDUzGMI , Creation of the HTTP POST function 'transferJsonToMainDatabase'
 -

*/

public class noSQLdatabaseService extends Service {

    private final IBinder noSQLbinder = new localNoSQLbinder();

    public noSQLdatabaseService() {

    }

    @Override
    public IBinder onBind(Intent intent) {
        return noSQLbinder;
    }

    Manager databaseManager = null;
    Database noSQLdatabase = null;
    String currentUsedDocument = null;

    private Handler handler;
    final private int dataSendInterval = 5000; //send interval in milliseconds

    OkHttpClient httpClient;
    MediaType json;

    Gson gson;

    public void onCreate() {
        try {
            databaseManager = new Manager(new AndroidContext(getApplicationContext()), Manager.DEFAULT_OPTIONS);
        }
        catch (IOException e) {
            e.printStackTrace();
        }
        try {
            noSQLdatabase = databaseManager.getDatabase("sensor-data-buffer");
        }
        catch (CouchbaseLiteException e) {
            e.printStackTrace();
        }

        httpClient = new OkHttpClient();
        json = MediaType.parse("application/json; charset=utf-8");

        gson = new Gson();

        handler = new Handler();
        final Runnable runnable = new Runnable() {
            @Override
            public void run() {
                sendData();
                handler.postDelayed(this, dataSendInterval);
            }
        };
        handler.postDelayed(runnable, dataSendInterval);
    }

    //Database functions

    void startDataStream() {
        System.out.println("Data stream started");
        Map<String, Object> properties = new ConcurrentHashMap<String, Object>();
        properties.put("gps-data", new ConcurrentHashMap<>());
        properties.put("acceleration-data", new ConcurrentHashMap<String, Map<String,Object>>());
        properties.put("orientation-data", new ConcurrentHashMap<String, Map<String,Object>>());
        Document newDocument = noSQLdatabase.createDocument();
        try {
            newDocument.putProperties(properties);
        }
        catch (CouchbaseLiteException e) {
            e.printStackTrace();
        }
        currentUsedDocument = newDocument.getId();
    }

    void stopDataStream() {
        currentUsedDocument = null;
    }

    void sendData() {
        if (noSQLdatabase.getDocumentCount() != 0 && currentUsedDocument == null && isWifiConnected()) {
            Query query = noSQLdatabase.createAllDocumentsQuery();
            try {
                QueryEnumerator result = query.run();
                for (Iterator<QueryRow> it = result; it.hasNext();) {
                    QueryRow nextElement = it.next();
                    Document currentDocument = nextElement.getDocument();
                    Map<String, Object> properties = currentDocument.getProperties();

                    /*
                     Since Couchbase lite android does not support the required JSON framework a correct JSON object model is created
                     down below and afterwards send through a HTTP POST request to the Node.js server application connected to the main
                     MongoDB database
                    */

                    Map<String, Map<String, Object>> accData = (Map<String, Map<String, Object>>) properties.get("acceleration-data");
                    JsonArray parsedAccData = new JsonArray();
                    Iterator accit = accData.entrySet().iterator();
                    while (accit.hasNext()) {
                        Map.Entry entry = (Map.Entry) accit.next();
                        Map<String, Object> currentValue = (Map<String, Object>) entry.getValue();
                        String jsonString = gson.toJson(currentValue);
                        JsonObject jsonElement = new JsonParser().parse(jsonString).getAsJsonObject();
                        parsedAccData.add(jsonElement);
                        accit.remove();
                    }

                    Map<String, Map<String, Object>> oriData = (Map<String, Map<String, Object>>) properties.get("orientation-data");
                    JsonArray parsedOriData = new JsonArray();
                    Iterator oriit = oriData.entrySet().iterator();
                    while (oriit.hasNext()) {
                        Map.Entry entry = (Map.Entry) oriit.next();
                        Map<String, Object> currentValue = (Map<String, Object>) entry.getValue();
                        String jsonString = gson.toJson(currentValue);
                        JsonObject jsonElement = new JsonParser().parse(jsonString).getAsJsonObject();
                        parsedOriData.add(jsonElement);
                        oriit.remove();
                    }

                    Map<String, Map<String, Object>> gpsData = (Map<String, Map<String, Object>>) properties.get("gps-data");
                    JsonArray parsedGpsData = new JsonArray();
                    Iterator gpsit = gpsData.entrySet().iterator();
                    while (gpsit.hasNext()) {
                        Map.Entry entry = (Map.Entry) gpsit.next();
                        Map<String, Object> currentValue = (Map<String, Object>) entry.getValue();
                        String jsonString = gson.toJson(currentValue);
                        JsonObject jsonElement = new JsonParser().parse(jsonString).getAsJsonObject();
                        parsedGpsData.add(jsonElement);
                        gpsit.remove();
                    }

                    JsonObject parsedDocument = new JsonObject();
                    parsedDocument.add("accdata", parsedAccData);
                    parsedDocument.add("oridata", parsedOriData);
                    parsedDocument.add("gpsdata", parsedGpsData);
                    String mapToJson = gson.toJson(parsedDocument);
                    transferJsonToMainDatabase(mapToJson, "http://5.199.152.8:8083"); //Always recheck this ip and port for node.js application host
                    currentDocument.purge();
                }
            }
            catch (CouchbaseLiteException e) {
                e.printStackTrace();
            }
        }
    }

    void addAccData(String AccX, String AccY, String AccZ, String timestamp) {
        final Map<String, Object> dataBundle = new ConcurrentHashMap<String, Object>();
        dataBundle.put("ax", AccX);
        dataBundle.put("ay", AccY);
        dataBundle.put("az", AccZ);
        dataBundle.put("ts", timestamp);
        Document doc = noSQLdatabase.getDocument(currentUsedDocument);
        try {
            doc.update(new Document.DocumentUpdater() {
                @Override
                public boolean update(UnsavedRevision newRevision) {
                    Map<String, Object> properties = newRevision.getProperties();
                    Map<String, Map<String, Object>> currentSavedItems = (Map<String, Map<String, Object>>) properties.get("acceleration-data");
                    currentSavedItems.put(UUID.randomUUID().toString(), dataBundle);
                    properties.put("acceleration-data", currentSavedItems);
                    newRevision.setProperties(properties);
                    return true;
                }
            });
        }
        catch (CouchbaseLiteException e) {
            e.printStackTrace();
        }
    }

    void addGyrData(String GyrX, String GyrY, String GyrZ, String timestamp) {
        final Map<String, Object> dataBundle = new ConcurrentHashMap<String, Object>();
        dataBundle.put("ox", GyrX);
        dataBundle.put("oy", GyrY);
        dataBundle.put("oz", GyrZ);
        dataBundle.put("ts", timestamp);
        Document doc = noSQLdatabase.getDocument(currentUsedDocument);
        try {
            doc.update(new Document.DocumentUpdater() {
                @Override
                public boolean update(UnsavedRevision newRevision) {
                    Map<String, Object> properties = newRevision.getProperties();
                    Map<String, Map<String, Object>> currentSavedItems = (Map<String, Map<String, Object>>) properties.get("orientation-data");
                    currentSavedItems.put(UUID.randomUUID().toString(), dataBundle);
                    properties.put("orientation-data", currentSavedItems);
                    newRevision.setProperties(properties);
                    return true;
                }
            });
        }
        catch (CouchbaseLiteException e) {
            e.printStackTrace();
        }
    }

    void addGpsData(String Lat, String Lng, String timestamp) {
        final Map<String, Object> dataBundle = new ConcurrentHashMap<String, Object>();
        dataBundle.put("lat", Lat);
        dataBundle.put("long", Lng);
        dataBundle.put("ts", timestamp);
        Document doc = noSQLdatabase.getDocument(currentUsedDocument);
        try {
            doc.update(new Document.DocumentUpdater() {
                @Override
                public boolean update(UnsavedRevision newRevision) {
                    Map<String, Object> properties = newRevision.getProperties();
                    Map<String, Map<String, Object>> currentSavedItems = (Map<String, Map<String, Object>>) properties.get("gps-data");
                    currentSavedItems.put(UUID.randomUUID().toString(), dataBundle);
                    properties.put("gps-data", currentSavedItems);
                    newRevision.setProperties(properties);
                    return true;
                }
            });
        }
        catch (CouchbaseLiteException e) {
            e.printStackTrace();
        }
    }

    String accessCurrentUsedDocumentId () {
        return currentUsedDocument;
    }

    //Utility function that can be used to empty out database at start of application if necessary

    void emptyDatabase() {
        if (noSQLdatabase.getDocumentCount() != 0) {
            Query query = noSQLdatabase.createAllDocumentsQuery();
            try {
                QueryEnumerator result = query.run();
                for (Iterator<QueryRow> it = result; it.hasNext();) {
                    QueryRow nextElement = it.next();
                    Document currentDocument = nextElement.getDocument();
                    currentDocument.purge();
                }
            }
            catch (CouchbaseLiteException e) {
                e.printStackTrace();
            }
            System.out.println("Current stored documents have been removed");
        }
        System.out.println("No documents were found");
    }

    //Network functions

    boolean isWifiConnected() {
        ConnectivityManager connectionManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo currentConnections = connectionManager.getActiveNetworkInfo();
        if (currentConnections != null && currentConnections.isConnected() && currentConnections.getType() == ConnectivityManager.TYPE_WIFI) {
            return true;
        }
        else {
            return false;
        }
    }

    void transferJsonToMainDatabase(String jsonString, String destination) {
        RequestBody dataToBeSend = RequestBody.create(json, jsonString);
        Request request = new Request.Builder()
                .url(destination)
                .post(dataToBeSend)
                .addHeader("content-type", "application/json; charset=utf-8")
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                System.out.println(call.request().body().toString());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                System.out.println(response.body().string());
            }
        });
    }

    public class localNoSQLbinder extends Binder {
        noSQLdatabaseService getService() {
            return noSQLdatabaseService.this;
        }
    }
}
