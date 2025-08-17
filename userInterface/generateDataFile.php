<?php
	if ($_SERVER['REQUEST_METHOD'] === 'POST') {
		if (isset($_POST['selectedData'], $_POST['filename'], $_POST['fileextension'])) {
		
			$selectedData = $_POST['selectedData'];
			$filename = xssEscape($_POST['filename']);
			$fileextension = xssEscape($_POST['fileextension']);
			$baseUrl = ""; //This url needs to be changed for every server this code will be placed on
		
			switch ($fileextension) {
				case "json":
				
					$json_content = json_encode($selectedData);
					$complete_name = $filename . ".json";
					$newfile = fopen($complete_name, 'w');
					fwrite($newfile, $json_content);
					fclose($newfile);
					echo $baseUrl . $complete_name;
					die();
					
					break;
				case "csv":
				
					$complete_name = $filename . ".csv";
					$newfile = fopen($complete_name, 'w');	
					$csvheaders = array('Lat','Long','Iri');
					fputcsv($newfile, $csvheaders);
					foreach ($selectedData as $currentObject) {
						$csvdataelements = array();
						foreach ($currentObject as $currentValue) {
							array_push($csvdataelements, $currentValue);
						}
						fputcsv($newfile, $csvdataelements);
					}
					fclose($newfile);
					echo $baseUrl . $complete_name;
					die();
					
					break;
			}
		
		}
		else {
			http_response_code(400);
			die();
		}
	}
	else {
		http_response_code(405);
		die();
	}
	
	//XSS protection
	function xssEscape($value) {
		return htmlspecialchars($value, ENT_QUOTES, 'UTF-8');
	}
?>