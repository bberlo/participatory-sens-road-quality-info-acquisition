package com.example.bramvberlo.dedicatedsensorsystemtodatabase;

import android.app.Activity;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.support.v7.app.AppCompatActivity;
import android.os.Bundle;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.bluetooth.BluetoothAdapter;
import android.util.Log;
import android.util.SparseArray;
import android.bluetooth.BluetoothDevice;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ViewFlipper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import com.example.bramvberlo.dedicatedsensorsystemtodatabase.GpsTimeService.gpsBinder;
import com.example.bramvberlo.dedicatedsensorsystemtodatabase.noSQLdatabaseService.localNoSQLbinder;

/*



*/

public class MainActivity extends AppCompatActivity {

    //Bluetooth low energy variables
    private static final UUID SERIAL_SERVICE = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb");
    private static final UUID SERIAL_SERVICE_CHAR_CONFIG = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    private final int BlUETOOTH_REQUEST = 1;

    //Bluetooth low energy items
    private BluetoothManager bleManager;
    private BluetoothAdapter bleAdapter;
    private BluetoothLeScanner scanner;
    private BluetoothGatt connectedGatt;
    private SparseArray<BluetoothDevice> locatedDevices;
    private ArrayList<BLEobject> bleItems;

    //Ui flipper
    private ViewFlipper UIchanger;

    //Items from first view
    private Handler handler;
    private customListViewAdapter customAdapter;
    private Button scanInitiated;
    private ListView foundDevices;

    //Items from second view
    private Button disconnectFromDevice;
    private TextView dataIncoming;

    //Gps service
    GpsTimeService gps;
    boolean isGpsBound = false;

    //noSQLdatabase service
    noSQLdatabaseService noSQLdatabase;
    boolean isNoSQLdatabaseBound = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        //Initializations

        //Bluetooth low energy items
        bleManager = (BluetoothManager)getSystemService(Context.BLUETOOTH_SERVICE);
        bleAdapter = bleManager.getAdapter();
        scanner = bleAdapter.getBluetoothLeScanner();
        locatedDevices = new SparseArray<BluetoothDevice>();
        bleItems = new ArrayList<BLEobject>();

        //Ui flipper
        UIchanger = (ViewFlipper) findViewById(R.id.UIflipper);

        //Items from first view
        scanInitiated = (Button) findViewById(R.id.initiateDeviceScan);
        foundDevices = (ListView) findViewById(R.id.discoveredBleDevices);
        handler = new Handler();
        customAdapter = new customListViewAdapter(this, bleItems);
        foundDevices.setAdapter(customAdapter);

        //Items from second view
        disconnectFromDevice = (Button) findViewById(R.id.connectionClose);
        dataIncoming = (TextView) findViewById(R.id.incomingData);

        //Gps service
        Intent gpsIntent = new Intent(this, GpsTimeService.class);
        bindService(gpsIntent, gpsConnection, Context.BIND_AUTO_CREATE);

        //NoSQL database service
        Intent noSQLdatabaseIntent = new Intent(this, noSQLdatabaseService.class);
        bindService(noSQLdatabaseIntent, noSQLdatabaseConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    protected void onResume() {
        super.onResume();

        //Check if bluetooth is enabled and enable if necessary
        if (bleAdapter == null || !bleAdapter.isEnabled()) {
            Intent enableBluetooth = new Intent(bleAdapter.ACTION_REQUEST_ENABLE);
            startActivityForResult(enableBluetooth, BlUETOOTH_REQUEST);
            return;
        }

        //Check for BLE support (used for debugging purposes)
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)) {
            Toast.makeText(this, "This smartphone does not support BLE. The app has been terminated", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        //Button click listeners

        //Scan for nearby devices and put them in listView when user clicks on 'Scan for devices' button
        scanInitiated.setOnClickListener(new View.OnClickListener(){
            public void onClick(View v){
                locatedDevices.clear();
                customAdapter.clear();
                if (scanner != null) {
                    startBleScan();
                }
            }
        });

        //Disconnect gatt connection when user presses 'Disconnect from device' button
        disconnectFromDevice.setOnClickListener(new View.OnClickListener(){
            public void onClick(View v){
                if (connectedGatt != null && bleAdapter != null) {
                    connectedGatt.disconnect();
                }
            }
        });

        //ListView item click listener

        //Find BLE device to connect with when user clicks on found BLE device in listView
        foundDevices.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                int hash = Integer.parseInt(((TextView) view.findViewById(R.id.hashCode)).getText().toString());
                BluetoothDevice chosenDevice = locatedDevices.get(hash);
                if (chosenDevice != null) {
                    connectedGatt = chosenDevice.connectGatt(MainActivity.this, false, gattCallBack);
                }
            }
        });
    }

    protected void onStop() {
        super.onStop();
        if (connectedGatt != null) {
            connectedGatt.disconnect();
        }
    }

    private Runnable stopRunnable = new Runnable() {
        @Override
        public void run() {
            stopBleScan();
        }
    };

    private void startBleScan() {
        Toast.makeText(getApplicationContext(), "Searching for ble devices...", Toast.LENGTH_SHORT).show();
        scanner.startScan(scanCallback);
        handler.postDelayed(stopRunnable, 5000); //The program will stop scanning for devices after 5 seconds in order to limit power consumption
    }

    private void stopBleScan() {
        Toast.makeText(getApplicationContext(), "Search has been stopped", Toast.LENGTH_SHORT).show();
        scanner.stopScan(scanCallback);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (scanner == null) {
            scanner = bleAdapter.getBluetoothLeScanner();
        }

        if (requestCode == BlUETOOTH_REQUEST && resultCode == RESULT_OK) {
            locatedDevices.clear();
            customAdapter.clear();
            if (scanner != null) {
                startBleScan();
            }
        }
        else if (requestCode == BlUETOOTH_REQUEST && resultCode == RESULT_CANCELED) {
            Toast.makeText(getApplicationContext(), "This app requires bluetooth to work. The app has been terminated", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            BluetoothDevice foundDevice = result.getDevice();

            boolean deviceAlreadyFound = false;
            for (int i=0; i<locatedDevices.size(); i++) {
                if (locatedDevices.valueAt(i).getAddress().equals(foundDevice.getAddress())) {
                    deviceAlreadyFound = true;
                }
            }

            if (foundDevice != null && !deviceAlreadyFound) {
                locatedDevices.append(foundDevice.hashCode(),foundDevice);
                BLEobject deviceFound = new BLEobject(foundDevice.getName(), foundDevice.getAddress(), foundDevice.hashCode(), result.getRssi());
                customAdapter.add(deviceFound);
            }
        }
    };

    private BluetoothGattCallback gattCallBack = new BluetoothGattCallback() {

        Activity mActivity = MainActivity.this;

        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) {
                mActivity.runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(getApplicationContext(), "Device connection established, discovering services...", Toast.LENGTH_SHORT).show();
                        UIchanger.showNext();
                    }
                });
                gatt.discoverServices();
            }
            else if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_DISCONNECTED) {
                try {
                    if (connectedGatt != null) {
                        connectedGatt.close();
                        connectedGatt = null;
                    }
                }
                catch (Exception e) {
                    e.printStackTrace();
                }
                mActivity.runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(getApplicationContext(), "Disconnected from device", Toast.LENGTH_SHORT).show();
                        UIchanger.showPrevious();
                    }
                });
            }
            else if (status != BluetoothGatt.GATT_SUCCESS) {
                mActivity.runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(getApplicationContext(), "A connection error has occurred", Toast.LENGTH_SHORT).show();
                        if (UIchanger.getDisplayedChild() == 1) {
                            UIchanger.showPrevious();
                        }
                    }
                });
            }
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            List<BluetoothGattService> services = gatt.getServices();
            System.out.println(services);
            for (BluetoothGattService service : services) {
                System.out.println(service.toString());
                List<BluetoothGattCharacteristic> characteristics = service.getCharacteristics();
                for (BluetoothGattCharacteristic characteristic : characteristics) {
                    UUID uuid = characteristic.getUuid();
                    if (uuid.equals(SERIAL_SERVICE)) {
                        gatt.setCharacteristicNotification(characteristic, true);
                        BluetoothGattDescriptor descriptor = characteristic.getDescriptor(SERIAL_SERVICE_CHAR_CONFIG);
                        descriptor.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                        gatt.writeDescriptor(descriptor);
                        mActivity.runOnUiThread(new Runnable() {
                            public void run() {
                                Toast.makeText(getApplicationContext(), "Service connection established, listening to incoming data...", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }
            }
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic) {
            super.onCharacteristicChanged(gatt, characteristic);
            if (connectedGatt != null) {

                String timeStamp = String.valueOf(System.currentTimeMillis() + gps.returnGpsTimeOffset());
                String incomingData = new String(characteristic.getValue());
                String[] splitResult = incomingData.split(",");

                List<String> finalResults = new ArrayList<String>();
                finalResults.addAll(Arrays.asList(splitResult));
                finalResults.add(timeStamp);

                switch (finalResults.get(0).trim()) {
                    case "gpsPls":
                        if (finalResults.size() == 2 && noSQLdatabase.accessCurrentUsedDocumentId() != null) {
                            String[] gpsData = gps.returnGpsData().split(",");
                            noSQLdatabase.addGpsData(gpsData[0], gpsData[1], gpsData[2]);
                        }
                        break;
                    case "2":
                        if (finalResults.size() == 5 && noSQLdatabase.accessCurrentUsedDocumentId() != null) {
                            noSQLdatabase.addAccData(finalResults.get(1).trim(), finalResults.get(2).trim(), finalResults.get(3).trim(), finalResults.get(4).trim());
                        }
                        break;
                    case "3":
                        if (finalResults.size() == 5 && noSQLdatabase.accessCurrentUsedDocumentId() != null) {
                            noSQLdatabase.addGyrData(finalResults.get(1).trim(), finalResults.get(2).trim(), finalResults.get(3).trim(), finalResults.get(4).trim());
                        }
                        break;
                    case "start":
                        if (finalResults.size() == 2) {
                            noSQLdatabase.startDataStream();
                        }
                        break;
                    case "stop":
                        if (finalResults.size() == 2) {
                            noSQLdatabase.stopDataStream();
                        }
                        break;
                    default:
                        break;
                }
            }
        }
    };

    private ServiceConnection gpsConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            gpsBinder binder = (gpsBinder) service;
            gps = binder.getService();
            isGpsBound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isGpsBound = false;
        }
    };

    private ServiceConnection noSQLdatabaseConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            localNoSQLbinder binder = (localNoSQLbinder) service;
            noSQLdatabase = binder.getService();
            isNoSQLdatabaseBound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isNoSQLdatabaseBound = false;
        }
    };
}
