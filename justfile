
set windows-shell := ["powershell.exe", "-NoLogo", "-Command"]

# Use standard sh/bash for everything else (default)
set shell := ["sh", "-cu"]

set dotenv-load := true
set dotenv-override := true
export PATH := env_var("JAVA_HOME") + "/bin;" + env_var("PATH")


clean:
    ./mvnw clean
build:
      @echo "Building with Java at: $env:JAVA_HOME"
      ./mvnw spotless:apply
      docker compose -f ./docker/docker-compose.yml --project-directory ./ build
run: build
     docker compose -f docker/docker-compose.yml --project-directory ./ up --no-build -d
down:
     docker compose -f docker/docker-compose.yml --project-directory ./ down -v --rmi local