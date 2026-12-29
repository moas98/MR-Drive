#!/bin/bash

# Change to the directory where .proto files are located
cd app/src/main/proto/

protoc common.proto --java_out=../java/
protoc control.proto --java_out=../java/
protoc input.proto --java_out=../java/
protoc media.proto --java_out=../java/
protoc navigation.proto --java_out=../java/
protoc playback.proto --java_out=../java/
protoc sensors.proto --java_out=../java/
protoc wireless.proto --java_out=../java/

# Go back to the original directory
cd -