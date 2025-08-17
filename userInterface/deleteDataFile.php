<?php
	if ($_SERVER['REQUEST_METHOD'] === 'POST') {
		if (isset($_POST['fileToDelete'])) {
		
			$filePath = xssEscape($_POST['fileToDelete']);
			if(unlink($filePath)) {
				die();
			}
			else {
				http_response_code(400);
				die();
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