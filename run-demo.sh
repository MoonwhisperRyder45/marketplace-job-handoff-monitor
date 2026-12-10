#!/bin/sh
set -eu
mkdir -p out
javac -d out src/main/java/example/marketplace/MarketplaceJob.java src/main/java/example/marketplace/InfraiErrorReporter.java src/main/java/example/marketplace/MarketplaceDemo.java
java -cp out example.marketplace.MarketplaceDemo
