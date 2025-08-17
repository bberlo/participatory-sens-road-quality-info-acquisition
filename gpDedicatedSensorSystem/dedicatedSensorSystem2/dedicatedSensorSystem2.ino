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
#include <SoftwareSerial.h>
#include <AltSoftSerial.h>
#include <Statistic.h>

// Arduino Wire library is required if I2Cdev I2CDEV_ARDUINO_WIRE implementation
// is used in I2Cdev.h
#if I2CDEV_IMPLEMENTATION == I2CDEV_ARDUINO_WIRE
  #include <Wire.h>  
#endif

#define CAR_IS_INITIALIZING 0
#define CAR_IS_NOT_DRIVING 1
#define CAR_IS_DRIVING 2

#define TYPE_LOCATION_DATA 1
#define TYPE_ACCELERATION_DATA 2
#define TYPE_ORIENTATION_DATA 3

AltSoftSerial altSerial; //standard pins rx, tx are 8, 9.
SoftwareSerial mySerial2(10, 11); // RX, TX

TinyGPSPlus gps;
MPU6050 accelgyro;

Statistic accXvalues;
Statistic accYvalues;
Statistic accZvalues;
Statistic gyrXvalues;
Statistic gyrYvalues;
Statistic gyrZvalues;

double speedThreshold = 4.04;
int currentDriveState = CAR_IS_INITIALIZING;

bool startValueStream = false;
bool stopValueStream = false;

unsigned long currentTime;
unsigned long previousTime;

void setup() {
  //Initialize serial(UART) ports
  altSerial.begin(9600);
  mySerial2.begin(230400);
  Serial.begin(9600);

  //MPU6050 setup section
  // join I2C bus (I2Cdev library doesn't do this automatically)
  #if I2CDEV_IMPLEMENTATION == I2CDEV_ARDUINO_WIRE
      Wire.begin();
  #elif I2CDEV_IMPLEMENTATION == I2CDEV_BUILTIN_FASTWIRE
      Fastwire::setup(400, true);
  #endif
  accelgyro.initialize();

  //Clear data buffers needed for MPU6050 calibration
  accXvalues.clear();
  accYvalues.clear();
  accZvalues.clear();
  gyrXvalues.clear();
  gyrYvalues.clear();
  gyrZvalues.clear();
}

void loop() {
  //Gps object data feed
  while (altSerial.available() > 0)
  gps.encode(altSerial.read());

  //Initialize timer
  currentTime = millis();

  //ValueStream control logic
  if (startValueStream == true) {
    mySerial2.println((String)"start");
    Serial.println("&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&");
    startValueStream = false;
  }
  else if (stopValueStream == true) {
    mySerial2.println((String)"stop");
    Serial.println("%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%");
    stopValueStream = false;
  }

  switch (currentDriveState) {
    case CAR_IS_INITIALIZING:
      {
        sensorCalibration();
      }
      break;
    case CAR_IS_NOT_DRIVING:
      {
        if (gps.speed.isValid() && gps.location.isValid() && accelgyro.testConnection()) {
          double currentSpeed = gps.speed.kmph();
          if (currentSpeed > speedThreshold) {
            startValueStream = true;
            currentDriveState = CAR_IS_DRIVING;
          }
        }
      }
      break;
    case CAR_IS_DRIVING:
      {
        if (gps.speed.isValid() && gps.location.isValid() && accelgyro.testConnection()) {
          locationData();
          accData();
          gyrData();
          double currentSpeed = gps.speed.kmph();
          if (currentSpeed < speedThreshold) {
            stopValueStream = true;
            currentDriveState = CAR_IS_NOT_DRIVING;
          }
        }
      }      
      break;
    default:
      break;
  }
}

void sensorCalibration() {
  const int calibrationSampleSize = 2000; //Since MPU6050 works at a standard sampling rate of 1000Hz this calibration process will take approx. 2 seconds to complete
  const int errorValues = 100; //The amount of first values unreliable due to the MPU6050 not having stabilized yet
  int16_t AccX, AccY, AccZ;
  int16_t GyrX, GyrY, GyrZ;
  
  if (accelgyro.testConnection()) {
    //Reset current offsets
    accelgyro.setXAccelOffset(0);
    accelgyro.setYAccelOffset(0);
    accelgyro.setZAccelOffset(0);
    accelgyro.setXGyroOffset(0);
    accelgyro.setYGyroOffset(0);
    accelgyro.setZGyroOffset(0);
    
    //Accumulate MPU6050 data
    for (int i=0; i<calibrationSampleSize; i++) {
      accelgyro.getMotion6(&AccX, &AccY, &AccZ, &GyrX, &GyrY, &GyrZ);
      if (i<errorValues) {
        continue;
      }
      accXvalues.add(AccX);
      accYvalues.add(AccY);
      accZvalues.add(AccZ);
      gyrXvalues.add(GyrX);
      gyrYvalues.add(GyrY);
      gyrZvalues.add(GyrZ); 
    }

    int accXoffset = -accXvalues.average()/8;
    int accYoffset = -accYvalues.average()/8;
    int accZoffset = (16384-accZvalues.average())/8;
    int gyrXoffset = -gyrXvalues.average()/4;
    int gyrYoffset = -gyrYvalues.average()/4;
    int gyrZoffset = -gyrZvalues.average()/4;

    //Set offsets
    accelgyro.setXAccelOffset(accXoffset);
    accelgyro.setYAccelOffset(accYoffset);
    accelgyro.setZAccelOffset(accZoffset);
    accelgyro.setXGyroOffset(gyrXoffset);
    accelgyro.setYGyroOffset(gyrYoffset);
    accelgyro.setZGyroOffset(gyrZoffset);
    
    Serial.println("done calibrating");
    currentDriveState = CAR_IS_NOT_DRIVING;
  }
}

void locationData() {
  if (gps.location.isUpdated() && gps.location.isValid() && gps.speed.isUpdated() && gps.speed.isValid()) {
    String dataWindowString = String(String(TYPE_LOCATION_DATA)+","+String(gps.location.lat(), 6)+","+String(gps.location.lng(), 6)+","+String(gps.speed.kmph()));

    long interval = 600;
    if (currentTime - previousTime > interval) {
      mySerial2.println(dataWindowString);
      Serial.println(dataWindowString);
      previousTime = currentTime;
    }
  }
}

void accData() {
  int16_t AccX, AccY, AccZ;
  accelgyro.getAcceleration(&AccX, &AccY, &AccZ);
  
  float AccXadjusted = ((float)AccX / 16384.0)*9.80665; //Acceleration conversion from raw values to m/s2
  float AccYadjusted = ((float)AccY / 16384.0)*9.80665;
  float AccZadjusted = ((float)AccZ / 16384.0)*9.80665;
  
  String dataWindowString = String(String(TYPE_ACCELERATION_DATA)+","+String(AccXadjusted)+","+String(AccYadjusted)+","+String(AccZadjusted));

  mySerial2.println(dataWindowString);
  Serial.println(dataWindowString);
}

void gyrData() {
  int16_t GyrX, GyrY, GyrZ;
  accelgyro.getRotation(&GyrX, &GyrY, &GyrZ);
  
  float GyrXadjusted = (float)GyrX / (131.0*57.29577951); //Orientation conversion from raw values to rad/s
  float GyrYadjusted = (float)GyrY / (131.0*57.29577951);
  float GyrZadjusted = (float)GyrZ / (131.0*57.29577951);
  
  String dataWindowString = String(String(TYPE_ORIENTATION_DATA)+","+String(GyrXadjusted)+","+String(GyrYadjusted)+","+String(GyrZadjusted));

  mySerial2.println(dataWindowString);
  Serial.println(dataWindowString);
}

