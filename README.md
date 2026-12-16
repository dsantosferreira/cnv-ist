## Overview

This repository holds the project I developed for the Cloud Computing and Virtualization course at Instituto Superior Técnico. It's main goal was to host a webserver capable of providing three different interactive experiences to users: a capture the flag simulation, a fifteen puzzle solver, and a Conway's game of life simulation, all of them customizable by the user. The webserver's workloads should be executed in the cloud, using AWS EC2 instances, Lambda functions and Dynamo. In addition to this, the solution should be able to dynamically scale-in and out depending on the current volume of clients' requests, by instrumenting the workloads' code and using a custom load balancer and auto scaler. This allows the system to answer clients' requests with low wait times while not wasting too many resources on unnecessary EC2 instances.

### Code Instrumentation

To obtain estimates that allow our system to choose the EC2 instance that is the most suitable to serve each request that is received, it was necessary to instrument the workloads' code to obtain information used to estimate the amount of work a request would take. We measured how the value of different metrics changed by tinkering with the parameters for requests of each of the three workloads to identify which metric grew as similarly as the workloads' execution time. The amount of data accesses performed in a request was the metric chosen since it fit the evolution of the execution time of all workloads' the best. Other metrics that were tested were the amount of executed instructions, the amount of executed code blocks and the amount of methods that were invoked.

The instrumentation of all workloads was performed with the aid of Javassist, which allowed us to collect the number of instructions that performed a memory access. On each request that was executed, this amount was fed to a DynamoDB database in the cloud to be used in the future by the auto scaler to perform an estimate of the execution time of a request given its parameters, based on the execution time of past requests.

### Load Balancer

The load balancer is responsible for choosing the most appropriate EC2 instance to handle each request that is received by the webserver. For each request, the load balancer iterates through every active EC2 instance and chooses the one that has the least work to perform. The amount of work reserved for an EC2 instance is calculated by the estimates of the auto scaler, from the data stored in DynamoDB.

In addition to this, when a new EC2 instance is getting started due to an increase of requests, AWS Lambda functions are temporarily used to avoid the down time of one to two minutes of the EC2 instance start up. This avoids overwhelming the existing EC2 instances and hides the new EC2 instance start up time since lambda functions start up quickly. 

Finally, the load balancer also makes sure that EC2 instances that fail are shutdown gracefully, that requests that were reserved for failed instances are redirected to other healthy instances, and that failed EC2 instances are not served additional requests when shutting down.

### Auto Scaler

The custom auto scaler is responsible for creating, removing and monitoring EC2 instances. Firstly, it periodically checks for the health of each instance that is running so that the load balancer always acts on correct assumptions. It also uses AWS CloudWatch to check the CPU utilization of all healthy machines. With this information, the auto scaler chooses to create a new EC2 instance whenever the average CPU utilization is over 80% and removes one whenever the average is below 15%. To remove an instance the auto scaler chooses to remove the one that is assigned the least work. That instance is marked and is only shutdown when it finishes the requests that it was assigned. At the end of each cycle, the auto scaler fetches the data that is stored in Dynamo and updates the mathematical models that are used to estimate the work of a request of each of the three available workloads.

To get more details on the three workloads refer to their respective `README.md` files

### How to build everything

1. Make sure your `JAVA_HOME` environment variable is set to Java 11+ distribution
2. Run `mvn clean package`
