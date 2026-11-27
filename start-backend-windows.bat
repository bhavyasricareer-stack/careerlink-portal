@echo off
cd /d "%~dp0"

echo Starting Eureka Discovery Server (8761)...
start "Eureka" cmd /k "mvn -pl discovery-server spring-boot:run"
timeout /t 10

echo Starting Core Microservices (Auth 8081, Profile 8082, Job 8083, Application 8084)...
start "Auth Service" cmd /k "mvn -pl auth-service spring-boot:run"
start "Profile Service" cmd /k "mvn -pl profile-service spring-boot:run"
start "Job Service" cmd /k "mvn -pl job-service spring-boot:run"
start "Application Service" cmd /k "mvn -pl application-service spring-boot:run"

timeout /t 8

echo Starting API Gateway (8080)...
start "API Gateway" cmd /k "mvn -pl api-gateway spring-boot:run"

echo All backend services launched. Start frontend with: cd frontend ^&^& npm run dev
