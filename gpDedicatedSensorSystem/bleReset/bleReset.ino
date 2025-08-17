#include <SoftwareSerial.h>

SoftwareSerial mySerial(10, 11); // RX, TX

void setup()
{
  Serial.begin(9600);
  mySerial.begin(230400);
  if (mySerial) {
    delay(5000);
    mySerial.write("AT+CLEAR");
    delay(5000);
    mySerial.write("AT+RESET");
  }
}

void loop()
{
  if (mySerial.available())
    Serial.write(mySerial.read());
  if (Serial.available())
    mySerial.write(Serial.read());
}

