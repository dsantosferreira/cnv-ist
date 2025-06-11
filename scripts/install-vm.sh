#!/bin/bash

source config.sh

# Install java.
cmd="sudo yum update -y; sudo yum install java-11-amazon-corretto.x86_64 -y;"
ssh -o StrictHostKeyChecking=no -i $AWS_EC2_SSH_KEYPAR_PATH ec2-user@$(cat instance.dns) $cmd

# Install maven
cmd="wget https://dlcdn.apache.org/maven/maven-3/3.8.8/binaries/apache-maven-3.8.8-bin.tar.gz; tar xzvf /home/ec2-user/apache-maven-3.8.8-bin.tar.gz; mkdir /home/ec2-user/stats"
ssh -o StrictHostKeyChecking=no -i $AWS_EC2_SSH_KEYPAR_PATH ec2-user@$(cat instance.dns) $cmd

# Install web server.
scp -o StrictHostKeyChecking=no -i $AWS_EC2_SSH_KEYPAR_PATH -r ../pom.xml ../webserver ../capturetheflag ../fifteenpuzzle ../gameoflife ../javassist ../loadbalancer /home/dsferreira/ist/cnv/aws-lab-keypair.pem ./prod-config.sh ec2-user@$(cat instance.dns):

# Build web server.
cmd="export PATH=$PATH:/usr/bin/java"
ssh -o StrictHostKeyChecking=no -i $AWS_EC2_SSH_KEYPAR_PATH ec2-user@$(cat instance.dns) $cmd 

# Setup web server to start on instance launch.
cmd="sudo touch /tmp/webserver.log; sudo chown ec2-user:ec2-user /tmp/webserver.log; sudo sh -c 'echo \"#!/bin/bash -e\" > /etc/rc.local'; sudo sh -c 'echo \"sudo chmod +x /home/ec2-user/prod-config.sh;\" >> /etc/rc.local'; sudo sh -c 'echo \"source /home/ec2-user/prod-config.sh\" >> /etc/rc.local'; sudo sh -c 'echo \"java -cp /home/ec2-user/webserver/target/webserver-1.0.0-SNAPSHOT-jar-with-dependencies.jar -Xbootclasspath/a:/home/ec2-user/javassist/target/JavassistWrapper-1.0-jar-with-dependencies.jar -javaagent:/home/ec2-user/webserver/target/webserver-1.0.0-SNAPSHOT-jar-with-dependencies.jar=ICount:pt.ulisboa.tecnico.cnv.capturetheflag,pt.ulisboa.tecnico.cnv.fifteenpuzzle,pt.ulisboa.tecnico.cnv.gameoflife:output pt.ulisboa.tecnico.cnv.webserver.WebServer &> /tmp/webserver.log &\" >> /etc/rc.local'; sudo sh -c 'echo \"exit 0\" >> /etc/rc.local'; sudo chmod +x /etc/rc.local;"
ssh -o StrictHostKeyChecking=no -i $AWS_EC2_SSH_KEYPAR_PATH ec2-user@$(cat instance.dns) $cmd

# Give execute permissions to run.sh and finish autostart startup
cmd="sudo touch /etc/systemd/system/rc-local.service; sudo sh -c 'printf \"[Unit]\n Description=/etc/rc.local Compatibility\n ConditionPathExists=/etc/rc.local\n\n[Service]\n Type=forking\n ExecStart=/etc/rc.local start\n TimeoutSec=0\n StandardOutput=tty\n RemainAfterExit=yes\n SysVStartPriority=99\n\n[Install]\n WantedBy=multi-user.target\" > /etc/systemd/system/rc-local.service'; sudo systemctl enable rc-local.service; sudo systemctl status rc-local.service; sudo systemctl start rc-local.service"
ssh -o StrictHostKeyChecking=no -i $AWS_EC2_SSH_KEYPAR_PATH ec2-user@$(cat instance.dns) $cmd
