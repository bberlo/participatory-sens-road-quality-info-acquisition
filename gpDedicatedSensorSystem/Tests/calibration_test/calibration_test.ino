#include <I2Cdev.h>
#include <MPU6050.h>
#include <Statistic.h>

// Arduino Wire library is required if I2Cdev I2CDEV_ARDUINO_WIRE implementation
// is used in I2Cdev.h
#if I2CDEV_IMPLEMENTATION == I2CDEV_ARDUINO_WIRE
  #include <Wire.h>  
#endif

MPU6050 accelgyro;

Statistic accXvalues;
Statistic accYvalues;
Statistic accZvalues;
Statistic gyrXvalues;
Statistic gyrYvalues;
Statistic gyrZvalues;

unsigned long currentTime;

void setup() {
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

  sensorCalibration();
}

void loop() {
  currentTime = millis();
  Serial.println(accData()+String(currentTime));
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

    /*
    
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
    
    //Orientation of the MPU6050: Xaxis up/down, Yaxis left/right and Zaxis front/back
    int accXoffset = (16384-accZvalues.average())/8;
    int accYoffset = -accYvalues.average()/8;
    int accZoffset = -accYvalues.average()/8;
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

    Serial.println("Calibration has been completed");

    */
  }
}

String accData() {
  int16_t AccX, AccY, AccZ;
  accelgyro.getAcceleration(&AccZ, &AccY, &AccX);
  
  float AccXadjusted = ((float)AccX / 16384.0)*9.80665; //Acceleration conversion from raw values to m/s2
  float AccYadjusted = ((float)AccY / 16384.0)*9.80665;
  float AccZadjusted = (((float)AccZ / 16384.0)*9.80665)+9.80665;
  
  return String(AccXadjusted)+","+String(AccYadjusted)+","+String(AccZadjusted)+",";
}

String gyrData() {
  int16_t GyrX, GyrY, GyrZ;
  accelgyro.getRotation(&GyrX, &GyrY, &GyrZ);
  
  float GyrXadjusted = (float)GyrX / (131.0*57.29577951); //Orientation conversion from raw values to rad/s
  float GyrYadjusted = (float)GyrY / (131.0*57.29577951);
  float GyrZadjusted = (float)GyrZ / (131.0*57.29577951);
  
  return String(GyrXadjusted)+","+String(GyrYadjusted)+","+String(GyrZadjusted)+",";
}

