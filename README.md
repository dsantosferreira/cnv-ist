## Games@Cloud

This project contains three sub-projects:

1. `capturetheflag` - the Capture the Flag workload
2. `fifteenpuzzle` - the 15-Puzzle Solver workload
3. `gameoflife` - the Conway's Game of Life workload
4. `webserver` - the web server exposing the functionality of the workloads

Refer to the `README.md` files of the sub-projects to get more details about each specific sub-project.

### How to build everything

1. Make sure your `JAVA_HOME` environment variable is set to Java 11+ distribution
2. Run `mvn clean package`

### Structure of the first submission

For the first submission this system contains the structure developed during lab2. The load balancer and auto scaler contain the same exact configurations so that it is easy to showcase that the instrumentation and the deployment is working as intended. That is, the autoscaler adds one EC2 instance when the CPU usage is above 50% for a period of 30 seconds and removes one instance whenever the CPU usage is below 25% for a period of 30 seconds