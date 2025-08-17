- If trying to connect to the node.js application disable the AVG firewall component (AVG firewall blocks port communication)

- Initiate complete api by executing the startApi.bat file
(if internal ip address does not match the forwarded address in the router the forwarded ip in the router has to be changed)

- If all required data has been acquired, in order to get the data into proper shape, execute the code inside editMongoDB.js in the mongo shell

- To export all the data into a file please execute the following command in cmd.exe with directory 'D:\Programmas\MongoDB\bin' (without quotes):
'mongoexport --db sensordata --collection sensordatadocuments --out acquiredRoadData.json'
