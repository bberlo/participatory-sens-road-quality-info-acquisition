#include <TinyGPS++.h>
#include <AltSoftSerial.h>

AltSoftSerial altSerial;
TinyGPSPlus gps;

void setup() {
  // put your setup code here, to run once:
  altSerial.begin(9600);
  Serial.begin(9600);
}

void loop() {
  // put your main code here, to run repeatedly:
  while (altSerial.available() > 0)
  gps.encode(altSerial.read());

  if (gps.speed.isValid() && gps.speed.isUpdated()) {
    Serial.println(gps.speed.kmph(), 3);
  }
}
