if [ "$#" -ne 2 ]; then
	echo "Usage: $0 <size> <num-of-shuffles>";
	exit 1;
fi;

java -cp target/fifteenpuzzle-1.0.0-SNAPSHOT-jar-with-dependencies.jar pt.ulisboa.tecnico.cnv.fifteenpuzzle.FifteenPuzzleHandler $1 $2;
