/*

Created with help of the following tutorials:
- Mongoose documentation: http://mongoosejs.com/docs/guide.html

*/

//Dependencies
var mongoose = require('mongoose');

//Objects
var Schema = mongoose.Schema;
var sensorDataSchema = new Schema({
	accData: [{}],
	oriData: [{}],
	gpsData: [{}]
});

//Export
module.exports = mongoose.model('sensorDataDocument', sensorDataSchema);
