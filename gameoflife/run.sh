if [ "$#" -ne 2 ]; then
	echo "Usage: $0 <map-filename> <iterations>";
	exit 1;
fi;

java -cp target/gameoflife-1.0.0-SNAPSHOT-jar-with-dependencies.jar pt.ulisboa.tecnico.cnv.gameoflife.GameOfLifeHandler $1 $2;
