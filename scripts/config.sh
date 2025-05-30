#!/bin/bash

DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" &> /dev/null && pwd )"

export PATH=~/aws-cli-bin:$PATH
export AWS_DEFAULT_REGION=eu-west-2
export AWS_ACCOUNT_ID=762595429080
export AWS_ACCESS_KEY_ID=AKIA3DDR2ZLMNPJTGAN7
export AWS_SECRET_ACCESS_KEY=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
export AWS_EC2_SSH_KEYPAR_PATH=/home/dsferreira/ist/cnv/aws-lab-keypair.pem
export AWS_SECURITY_GROUP=MySecurityGroup
export AWS_SECURITY_GROUP_ID=sg-095f276b9f115b4aa
export AWS_KEYPAIR_NAME=aws-lab-keypair
