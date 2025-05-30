if [ "$#" -ne 4 ]; then
	echo "Usage: $0 <grid-size> <num-blue-agents> <num-red-agents> <flag-placement-type>";
	exit 1;
fi;

curl "http://localhost:8000/capturetheflag?gridSize=$1&numBlueAgents=$2&numRedAgents=$3&flagPlacementType=$4"
