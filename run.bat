@echo off
REM Runs the app with Maven (needs JDK 17+ and Maven on PATH)
mvn -q compile exec:java
