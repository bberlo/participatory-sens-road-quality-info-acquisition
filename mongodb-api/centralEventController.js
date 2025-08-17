/*

Developer: Bram van Berlo

The following Node.js application has been created with help of the following tutorials:
- Node.js HTTP: https://nodejs.org/en/docs/guides/anatomy-of-an-http-transaction/
- 

*/

//Dependencies
var http = require('http');
var mongoose = require('mongoose');
var sensorDataDocument = require('./sensorDataModel.js');

//Application functions divided per category

//HTTP
function requestReceived(request, response) {
	switch(request.method) {
		case 'GET':
			console.log("GET request received successfully! Doing nothing with it.");
			postReturn(response, 200, "Ok");
			break;
		case 'POST':
			var bodyData = [];

			request
				.on('error', function(err) {
					console.error(err);
				})
				.on('data', function(chunk) {
					bodyData.push(chunk);
				})
				.on('end', function() {
					console.log("POST request received successfully!");
					var jsonString = Buffer.concat(bodyData).toString();						
					var newJsonDocument = JSON.parse(jsonString);
					var newDocument = new sensorDataDocument();
					
					newDocument.accData = newJsonDocument.accdata;
					newDocument.oriData = newJsonDocument.oridata;
					newDocument.gpsData = newJsonDocument.gpsdata;
					
					newDocument.save(function(err, savedDocument){
						if (err) {
							console.error(err);
							postReturn(response, 500, "Data was not saved successfully on the database");
						}
						else {
							console.log("Document from POST request succesfully saved on MongoDB server.");
							postReturn(response, 200, "Ok");
						}
					});
				});
			break;
		default:
	}
}

function postReturn(response, statusCode, text) {
	response.on('error', function(err) {
		console.error(err);
	});
	
	//Replying to the incoming request
	response.writeHead(statusCode, {"Content-Type":"text/plain"});
	response.write(text);
	response.end();
}

function getReturn() {

}

//Inits
mongoose.connect('localhost:27017/sensordata');
console.log("MongoDB database connected succesfully");

http.createServer(requestReceived).listen(8083);
console.log("HTTP server initiated and currently listening to port 8083...");
