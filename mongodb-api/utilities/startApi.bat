::internal ip check
start cmd.exe /k "ipconfig"

::start MongoDB database
start cmd.exe /k "cd /d D:\Programmas\MongoDB\bin && mongod --dbpath D:\Programmas\MongoDB\data\db"

::forced wait for the MongoDB database to initialize
timeout /t 4 /nobreak > NUL

::start Node.js HTTP web server
start cmd.exe /k "cd /d D:\BachelorGPprototype\mongodb-api && node centralEventController"