if [ "$#" -ne 2 ]; then
	echo "Usage: $0 <size> <num-of-shuffles>";
	exit 1;
fi;

curl "http://localhost:8000/fifteenpuzzle?size=$1&shuffles=$2"
