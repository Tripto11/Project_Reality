@echo off
rem Project Reality - run locally (needs Java 17+ and Maven)
cd /d %~dp0
mvn spring-boot:run
