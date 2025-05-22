if [ "$#" -ne 0 ]; then
	echo "Usage: $0";
	exit 1;
fi;

java -cp target/webserver-1.0.0-SNAPSHOT-jar-with-dependencies.jar pt.ulisboa.tecnico.cnv.webserver.WebServer
