//After all road quality data has been gathered execute the code below in the MongoDB shell to:
//Turn string values into integer and float values and to order every array based on the timestamp of every object

use sensordata
db.sensordatadocuments.find().forEach(function(currentDocument){
	currentDocument.accData.forEach(function(object){
			object.ax = parseFloat(object.ax);
			object.ay = parseFloat(object.ay);
			object.az = parseFloat(object.az);
			object.ts = parseFloat(object.ts);
		});
	currentDocument.accData.sort(function(a,b){
		return a.ts - b.ts;
	});
	
	currentDocument.oriData.forEach(function(object){
		object.ox = parseFloat(object.ox);
		object.oy = parseFloat(object.oy);
		object.oz = parseFloat(object.oz);
		object.ts =	parseFloat(object.ts);
	});
	currentDocument.oriData.sort(function(a,b){
		return a.ts - b.ts;
	});
	
	currentDocument.gpsData.forEach(function(object){
		object.lat = parseFloat(object.lat);
		object.long = parseFloat(object.long);
		object.ts = parseFloat(object.ts);
	});
	currentDocument.gpsData.sort(function(a,b){
		return a.ts - b.ts;
	});
	
	db.sensordatadocuments.save(currentDocument);
});