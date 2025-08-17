package com.example.bramvberlo.dedicatedsensorsystemtodatabase;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import java.util.ArrayList;

/*

This class has been created with help of the following tutorials:

https://github.com/codepath/android_guides/wiki/Using-an-ArrayAdapter-with-ListView
https://www.youtube.com/watch?v=nOdSARCVYic

*/

public class customListViewAdapter extends ArrayAdapter<BLEobject>{

    public customListViewAdapter(Context context, ArrayList<BLEobject> bleObjects) {
        super(context, R.layout.bledeviceslayout ,bleObjects);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        BLEobject currentObject = getItem(position);

        LayoutInflater inflater = LayoutInflater.from(getContext());
        View view = inflater.inflate(R.layout.bledeviceslayout, parent, false);

        TextView title = (TextView) view.findViewById(R.id.deviceTitle);
        TextView addr = (TextView) view.findViewById(R.id.deviceAddr);
        TextView rssi = (TextView) view.findViewById(R.id.rssiInformation);
        TextView hashcode = (TextView) view.findViewById(R.id.hashCode);

        title.setText(currentObject.name);
        addr.setText(currentObject.addr);
        rssi.setText("Rssi: "+String.valueOf(currentObject.rssi));
        hashcode.setText(String.valueOf(currentObject.hashcode));

        return view;
    }
}
