package com.example.bramvberlo.dedicatedsensorsystemtodatabase;

/*

This class has been created with help of the following tutorials:

https://github.com/codepath/android_guides/wiki/Using-an-ArrayAdapter-with-ListView

*/

public class BLEobject {

    public String name, addr;
    public int hashcode, rssi;

    public BLEobject(String name, String addr, int hashcode, int rssi) {
        this.name = name;
        this.addr = addr;
        this.hashcode = hashcode;
        this.rssi = rssi;
    }
}
