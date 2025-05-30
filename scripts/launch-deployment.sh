#!/bin/bash

source config.sh

# Create load balancer and configure health check.
aws elb create-load-balancer \
	--load-balancer-name CNV-LoadBalancer \
	--listeners "Protocol=HTTP,LoadBalancerPort=80,InstanceProtocol=HTTP,InstancePort=8000" \
	--availability-zones eu-west-2a

aws elb configure-health-check \
	--load-balancer-name CNV-LoadBalancer \
	--health-check Target=HTTP:8000/test,Interval=30,UnhealthyThreshold=2,HealthyThreshold=10,Timeout=5

# Create launch configuration.
aws ec2 create-launch-template \
	--launch-template-name CNV-LaunchTemplate \
	--launch-template-data "{
		\"ImageId\": \"$(cat image.id)\",
		\"InstanceType\": \"t2.micro\",
		\"SecurityGroupIds\": [\"$AWS_SECURITY_GROUP_ID\"],
		\"KeyName\": \"$AWS_KEYPAIR_NAME\",
		\"Monitoring\": {\"Enabled\": true}
	}"

# Create auto scaling group.
aws autoscaling create-auto-scaling-group \
	--auto-scaling-group-name CNV-AutoScalingGroup \
	--launch-template "LaunchTemplateName=CNV-LaunchTemplate" \
	--load-balancer-names CNV-LoadBalancer \
	--availability-zones eu-west-2a \
	--health-check-type ELB \
	--health-check-grace-period 60 \
	--min-size 1 \
	--max-size 3 \
	--desired-capacity 1

aws autoscaling put-scaling-policy \
  --auto-scaling-group-name CNV-AutoScalingGroup \
  --policy-name IncreaseGroupSize \
  --policy-type StepScaling \
  --adjustment-type ChangeInCapacity \
  --metric-aggregation-type Average \
  --step-adjustments MetricIntervalLowerBound=0.0,ScalingAdjustment=1 | jq -r .PolicyARN > policyarn

aws cloudwatch put-metric-alarm --alarm-name Step-Scaling-AlarmHigh-AddCapacity \
  --metric-name CPUUtilization --namespace AWS/EC2 --statistic Average \
  --period 60 --evaluation-periods 1 --threshold 50 \
  --comparison-operator GreaterThanThreshold \
  --dimensions "Name=AutoScalingGroupName,Value=CNV-AutoScalingGroup" \
  --alarm-actions $(cat policyarn)

aws autoscaling put-scaling-policy \
  --auto-scaling-group-name CNV-AutoScalingGroup \
  --policy-name DecreaseGroupSize \
  --policy-type StepScaling \
  --adjustment-type ChangeInCapacity \
  --metric-aggregation-type Average \
  --step-adjustments MetricIntervalUpperBound=0.0,ScalingAdjustment=-1 | jq -r .PolicyARN > policyarn

aws cloudwatch put-metric-alarm --alarm-name Step-Scaling-AlarmHigh-SubtractCapacity \
  --metric-name CPUUtilization --namespace AWS/EC2 --statistic Average \
  --period 60 --evaluation-periods 1 --threshold 25 \
  --comparison-operator LessThanThreshold \
  --dimensions "Name=AutoScalingGroupName,Value=CNV-AutoScalingGroup" \
  --alarm-actions $(cat policyarn)