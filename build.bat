@echo off
set "JAVA_HOME=E:\Drone-Java Lang\jdk1.8.0_202"
set "PATH=%JAVA_HOME%\bin;%PATH%"
mvn -f java-backend\pom.xml clean package -DskipTests
