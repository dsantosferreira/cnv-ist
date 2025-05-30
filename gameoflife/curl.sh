if [ "$#" -ne 2 ]; then
	echo "Usage: $0 <map-filename> <iterations>";
	exit 1;
fi;

curl "http://localhost:8000/gameoflife?mapFilename=$1&iterations=$2"
