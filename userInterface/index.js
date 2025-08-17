/*
Author: Bram van Berlo

Description: 

The program has been created with help of the following code tutorials and samples:

- Javascript value map function by Alnitak: https://stackoverflow.com/questions/5649803/remap-or-map-function-in-javascript
- Color.js Javascript library by Matt Wiebe: https://github.com/Automattic/Color.js

*/

//Global variables
var map;
var mapData = [];

//jQuery code to execute once page has been loaded
$(document).ready(function() {
	$.getJSON("data/roadQualityData.json", function(data) {
		if (typeof google === 'object' && typeof google.maps === 'object') {
			for (x in data.qualityData) {
				mapData.push(data.qualityData[x]);
			}
		}
	});
	
	$('.popup-with-zoom-anim').magnificPopup({
		type: 'inline',

		fixedContentPos: false,
		fixedBgPos: true,

		overflowY: 'auto',

		closeBtnInside: true,
		preloader: false,
		
		midClick: true,
		removalDelay: 300,
		mainClass: 'my-mfp-zoom-in'
	});
});

//Init the Google map when the rest of the page is loaded
google.maps.event.addDomListener(window, 'load', initGoogleMap);

//Google map init function that is called in the html script tag for the google API
function initGoogleMap() {
	var startLocation = {
		lat: 51.45,
		lng: 5.47
	};
	map = new google.maps.Map(document.getElementById('googleMap'), {
		zoom: 12,
		center: startLocation,
		disableDefaultUI: true,
		mapTypeControlOptions: {
			mapTypeIds: ['roadmap', 'satellite', 'hybrid', 'terrain', 'styled_map']
		}
	});
	
	map.mapTypes.set('styled_map', styledMapType);
	map.setMapTypeId('styled_map');
	
	var maplegend = document.getElementById('mapLegend');
	map.controls[google.maps.ControlPosition.RIGHT_CENTER].push(maplegend);
	
	for (x=0; x<mapData.length; x++) {
		addDataPoint(mapData[x]);
	}
	
	var extractButton = document.getElementById("extractButton");
	google.maps.event.addDomListener(extractButton, 'click', initDataExtraction);
	
	var aboutButton = document.getElementById("aboutButton");
	google.maps.event.addDomListener(aboutButton, 'click', showInterfaceInformation);
}

function addDataPoint(dataInput) {
	var latlng = new google.maps.LatLng(dataInput.lat, dataInput.lng);
	var dataMapPlot = new google.maps.Circle({
		strokeColor: iriToHexColor(dataInput.iri),
		strokeOpacity: 0.8,
		strokeWeight: 2.0,
		fillColor: iriToHexColor(dataInput.iri),
		fillOpacity: 1.0,
		map: map,
		center: latlng,
		radius: 3,
		editable: false,
		draggable: false,
		clickable: false
	});
}

//The reason why this function works is that when scaling from red to green only the H(Hue) parameter is changed from 0 to 120 degrees, S(Saturation) and V(Value) are always 100%
function iriToHexColor(currentIri) {
	function mapToOtherValueRange(value, low1, high1, low2, high2) {
		return low2 + (high2 - low2) * (value - low1) / (high1 - low1);
	}
	
	var Hue = mapToOtherValueRange(currentIri, 0, 10, 120, 0);
	var hsv = {
		h: Hue,
		s: 100,
		v: 100
	};
	
	return Color().fromHsv(hsv).toString();
}

function showToast(message, duration) {
    var extractionMessageId = document.getElementById("dataExtractionMessage");
	extractionMessageId.innerHTML = message;
    extractionMessageId.className = "show";
    setTimeout(function(){ extractionMessageId.className = extractionMessageId.className.replace("show", ""); }, duration);
}

function initDataExtraction() {
	showToast("Please put the rectangle on the area of interest. Right click the rectangle when you are done.", 3000);
	
	var currentBounds = {
		north: 51.264,
		south: 51.333,
		east: 5.561,
		west: 5.397
	};
	
	var rectangle = new google.maps.Rectangle({
		map: map,
		bounds: currentBounds,
		editable: true,
		draggable: true,
		clickable: true
	});
	
	map.panToBounds(currentBounds);
	
	rectangle.addListener('rightclick', function() {
		var currentSelectedData = [];
		var selectedArea = rectangle.getBounds();
		
		for (x=0; x<mapData.length; x++) {
			var dataLocation = new google.maps.LatLng({
				lat: mapData[x].lat,
				lng: mapData[x].lng
			});
			
			if (selectedArea.contains(dataLocation)) {
				currentSelectedData.push(mapData[x]);
			}
		}
		rectangle.setMap(null);
		
		if (currentSelectedData.length == 0) {
			showToast("The selected area did not return any valid data. Please try again.", 3000);
		}
		else {
			$('#initiatePopup')[0].click();
			$("#submitButton").click(function() { 
			
				var filename = document.getElementById('filename').value;
				var fileextension = $('input[name="fileextension"]:checked').val();
			
				$.ajax({
					type: "POST",
					url: "generateDataFile.php",
					data: {
						'selectedData': currentSelectedData,
						'filename': filename,
						'fileextension': fileextension
					}
				})
				.success(function(res) {
					if (downloadFile(res)) {
						$.post("deleteDataFile.php", {'fileToDelete': res});
					}
					showToast("Data file was generated and saved successfully", 3000);
				})
				.error(function(xhr, textStatus) {
					var http_response = xhr.status;
					showToast(http_response.toString()+" "+textStatus, 3000);
				})
				return false;
			});
		}
	});
}

function showInterfaceInformation() {
	$('#initiatePopup2')[0].click();
}