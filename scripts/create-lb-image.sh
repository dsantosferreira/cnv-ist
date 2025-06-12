#!/bin/bash

source config.sh

# Step 1: launch a vm instance.
$DIR/launch-lb-vm.sh

# Step 2: install software in the VM instance.
$DIR/install-lb-vm.sh

# Step 4: create VM image (AIM).
#aws ec2 create-image --instance-id $(cat lbinstance.id) --name CNV-lb-Image | jq -r .ImageId > lbimage.id
#echo "New VM image with id $(cat lbimage.id)."

# Step 5: Wait for image to become available.
echo "Waiting for image to be ready... (this can take a couple of minutes)"
#aws ec2 wait image-available --filters Name=name,Values=CNV-lb-Image
echo "Waiting for image to be ready... done! \o/"

# Step 6: terminate the vm instance.
#aws ec2 terminate-instances --instance-ids $(cat lbinstance.id)
