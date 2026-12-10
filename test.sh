#!/bin/sh
set -eu
mkdir -p out
javac -d out src/main/java/example/marketplace/MarketplaceJob.java src/main/java/example/marketplace/InfraiErrorReporter.java src/test/java/example/marketplace/MarketplaceJobTest.java
java -cp out example.marketplace.MarketplaceJobTest
