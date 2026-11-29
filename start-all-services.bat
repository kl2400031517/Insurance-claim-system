@echo off
echo ========================================================
echo Starting Insurance Claim Processing System (SOA)
echo ========================================================
echo.

echo [1/5] Starting Eureka Server on port 8761...
start "Eureka-Server :8761" cmd /k "title Eureka-Server :8761 && java -jar eureka-server\target\eureka-server-1.0.0-SNAPSHOT.jar"

echo Waiting 12 seconds for Eureka Server to initialize...
timeout /t 12 /nobreak > nul

echo [2/5] Starting API Gateway on port 8080...
start "API-Gateway :8080" cmd /k "title API-Gateway :8080 && java -jar api-gateway\target\api-gateway-1.0.0-SNAPSHOT.jar"

echo [3/5] Starting Policy Service on port 8081...
start "Policy-Service :8081" cmd /k "title Policy-Service :8081 && java -jar policy-service\target\policy-service-1.0.0-SNAPSHOT.jar"

echo [4/5] Starting Claim Service on port 8082...
start "Claim-Service :8082" cmd /k "title Claim-Service :8082 && java -jar claim-service\target\claim-service-1.0.0-SNAPSHOT.jar"

echo [5/5] Starting Settlement Service on port 8083...
start "Settlement-Service :8083" cmd /k "title Settlement-Service :8083 && java -jar settlement-service\target\settlement-service-1.0.0-SNAPSHOT.jar"

echo.
echo ========================================================
echo All 5 Microservices launched in individual windows!
echo.
echo Service URLs:
echo - Eureka Dashboard:    http://localhost:8761
echo - API Gateway Actuator: http://localhost:8080/actuator/health
echo - Auth Login:          POST http://localhost:8080/api/v1/auth/login
echo - Policies API:        http://localhost:8080/api/v1/policies
echo - Claims API:          http://localhost:8080/api/v1/claims
echo - Settlements API:     http://localhost:8080/api/v1/settlements
echo ========================================================
pause

