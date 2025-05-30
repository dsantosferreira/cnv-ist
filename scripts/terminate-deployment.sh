#!/bin/bash

source config.sh

# Step 1: delete auto scaling group.
aws autoscaling delete-auto-scaling-group \
	--auto-scaling-group-name CNV-AutoScalingGroup \
	--force-delete

# Step 2: delete launch configuration.
aws ec2 delete-launch-template \
	--launch-template-name CNV-LaunchTemplate

aws autoscaling delete-policy \
	--auto-scaling-group-name CNV-AutoScalingGroup \
	--policy-name IncreaseGroupSize

aws autoscaling delete-policy \
	--auto-scaling-group-name CNV-AutoScalingGroup \
	--policy-name DecreaseGroupSize

# Step 3: delete load balancer.
aws elb delete-load-balancer \
	--load-balancer-name CNV-LoadBalancer

aws cloudwatch delete-alarms \
  --alarm-names Step-Scaling-AlarmHigh-AddCapacity Step-Scaling-AlarmHigh-SubtractCapacity
