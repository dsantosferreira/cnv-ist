if [ "$#" -ne 4 ]; then
	echo "Usage: $0 <grid-size> <num-blue-agents> <num-red-agents> <flag-placement-type>";
	exit 1;
fi;

java -cp target/capturetheflag-1.0.0-SNAPSHOT-jar-with-dependencies.jar pt.ulisboa.tecnico.cnv.capturetheflag.CaptureTheFlagHandler $1 $2 $3 $4;
