#!/bin/sh
# Project Reality - run locally (needs Java 17+ and Maven)
cd "$(dirname "$0")"
mvn spring-boot:run
