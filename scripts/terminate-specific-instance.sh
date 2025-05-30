#!/bin/bash

source config.sh

aws ec2 terminate-instances --instance-ids $(cat instance.id)
