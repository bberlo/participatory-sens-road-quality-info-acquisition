/*

Dedicated sensor system sketch
Created by: Bram van Berlo
The sketch is created as part of a bachelor end assignment about creating a participatory sensing system for road quality data acquisition

Notes:

Created with help of the following tutorials and libraries:

*/

#include <TinyGPS++.h>
#include <I2Cdev.h>
#include <MPU6050.h>
#include <Time.h>
#include <TimeLib.h>
#include <Timezone.h>
#include <SoftwareSerial.h>
#include <AltSoftSerial.h>

// Arduino Wire library is required if I2Cdev I2CDEV_ARDUINO_WIRE implementation
// is used in I2Cdev.h
#if I2CDEV_IMPLEMENTATION == I2CDEV_ARDUINO_WIRE
  #include <Wire.h>  
#endif

#define CAR_IS_INITIALIZING 0
#define CAR_IS_NOT_DRIVING 1
#define CAR_IS_DRIVING 2

AltSoftSerial altSerial; //standard pins rx, tx are 8, 9.
SoftwareSerial mySerial2(10, 11); // RX, TX

TinyGPSPlus gps;

MPU6050 accelgyro;

//Dutch timezone definition
TimeChangeRule euCEST = {"CEST", Last, Sun, Mar, 2, +120};  //UTC + 2 hours
TimeChangeRule euCET = {"CET", Last, Sun, Oct, 3, +60};   //UTC + 1 hour
Timezone ned(euCEST,euCET);

double speedThreshold = 0.05;
int currentDriveState = CAR_IS_NOT_DRIVING;

unsigned long previousTime;
unsigned long previousTime2;
unsigned long currentTime;

int timeLog;
int storeOnce;

unsigned long millisecondStore;
unsigned long millisecondStore_prev;
unsigned long gpstime_prev;

void setup() {
  //Initialize serial(UART) ports
  altSerial.begin(9600);
  mySerial2.begin(115200);
  Serial.begin(115200);

  //MPU6050 setup section
  // join I2C bus (I2Cdev library doesn't do this automatically)
  #if I2CDEV_IMPLEMENTATION == I2CDEV_ARDUINO_WIRE
      Wire.begin();
  #elif I2CDEV_IMPLEMENTATION == I2CDEV_BUILTIN_FASTWIRE
      Fastwire::setup(400, true);
  #endif
  accelgyro.initialize();
  //Setting accelerometer and gyroscope offsets
  

  //Initialize sync process between internal clock time and GPS time
  setSyncInterval(5);
  setSyncProvider(getGPSsyncTime);
  if (timeStatus() == timeSet) {
    timeLog = millis() % 1000; 
    storeOnce = timeLog;
  }
}

void loop() {
  //Gps object data feed
  while (altSerial.available() > 0)
  gps.encode(altSerial.read());

  //Initialize timer
  currentTime = millis();

  millisecondStore = (unsigned long)((millis()-storeOnce)*0.99918)%1000;

  //Data integrity check
  if (timeStatus() == timeSet && gps.date.isValid() && gps.time.isValid() && gps.speed.isValid() && gps.location.isValid() && accelgyro.testConnection()) { 
    switch (currentDriveState) {
      case CAR_IS_INITIALIZING:
        {
          sensorCalibration();
        }
        break;
      case CAR_IS_NOT_DRIVING:
        {
          double currentSpeed = gps.speed.kmph();
          if (currentSpeed > speedThreshold) {
            currentDriveState = CAR_IS_DRIVING;
          }
        }
        break;
      case CAR_IS_DRIVING:
        {
          locationData();
          accData();
          gyrData();
          double currentSpeed = gps.speed.kmph();
          if (currentSpeed < speedThreshold) {
            currentDriveState = CAR_IS_NOT_DRIVING;
          }
        }      
        break;
      default:
        break;
    }
  }
}

time_t getGPSsyncTime() {
  tmElements_t tm;
  tm.Second = gps.time.second();
  tm.Minute = gps.time.minute();
  tm.Hour = gps.time.hour();
  tm.Day = gps.date.day();
  tm.Month = gps.date.month();
  tm.Year = gps.date.year()-1970;
  return ned.toLocal(makeTime(tm));
}

void sensorCalibration() {
  currentDriveState = CAR_IS_NOT_DRIVING; 
}

void locationData() {  
  if (gps.location.isUpdated() && gps.location.isValid()) {
    String dataWindowString = String(String(1)+","+String(gps.location.lat())+","+String(gps.location.lng()));
    long interval = 600;  
    if (currentTime - previousTime > interval) {
      //mySerial2.println(dataWindowString);
      //Serial.println(dataWindowString);
      previousTime = currentTime;
    }
  }
}

void accData() {
  int16_t AccX, AccY, AccZ;
  accelgyro.getAcceleration(&AccX, &AccY, &AccZ);
  String dataWindowString = String(String(2)+","+String(AccX)+","+String(AccY)+","+String(AccZ));
  //Serial.println(dataWindowString);     
  //mySerial2.println(dataWindowString);
}

void gyrData() {
  int16_t GyrX, GyrY, GyrZ;
  accelgyro.getRotation(&GyrX, &GyrY, &GyrZ);
  String dataWindowString = String(String(3)+","+String(GyrX)+","+String(GyrY)+","+String(GyrZ));
  //mySerial2.println(dataWindowString);
  //Serial.println(dataWindowString);
}

