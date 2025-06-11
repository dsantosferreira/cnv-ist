#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" >/dev/null 2>&1 && pwd)"
source $SCRIPT_DIR/config.sh

aws lambda create-function \
	--function-name gameoflife-lambda \
	--zip-file fileb://../gameoflife/target/gameoflife-1.0.0-SNAPSHOT-jar-with-dependencies.jar \
	--handler pt.ulisboa.tecnico.cnv.gameoflife.GameOfLifeHandler \
	--runtime java11 \
	--timeout 5 \
	--memory-size 256 \
	--role arn:aws:iam::$AWS_ACCOUNT_ID:role/proj-lambda-role

aws lambda create-function \
        --function-name fifteenpuzzle-lambda \
        --zip-file fileb://../fifteenpuzzle/target/fifteenpuzzle-1.0.0-SNAPSHOT-jar-with-dependencies.jar \
        --handler pt.ulisboa.tecnico.cnv.fifteenpuzzle.FifteenPuzzleHandler \
        --runtime java11 \
        --timeout 5 \
        --memory-size 256 \
        --role arn:aws:iam::$AWS_ACCOUNT_ID:role/proj-lambda-role

aws lambda create-function \
        --function-name capturetheflag-lambda \
        --zip-file fileb://../capturetheflag/target/capturetheflag-1.0.0-SNAPSHOT-jar-with-dependencies.jar \
        --handler pt.ulisboa.tecnico.cnv.capturetheflag.CaptureTheFlagHandler \
        --runtime java11 \
        --timeout 5 \
        --memory-size 256 \
        --role arn:aws:iam::$AWS_ACCOUNT_ID:role/proj-lambda-role
