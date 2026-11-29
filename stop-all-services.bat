@echo off
echo Stopping all Insurance Claim Processing System microservices...
for %%p in (8761 8080 8081 8082 8083) do (
    for /f "tokens=5" %%a in ('netstat -aon ^| findstr :%%p ^| findstr LISTENING') do (
        echo Killing process on port %%p (PID: %%a)...
        taskkill /F /PID %%a >nul 2>&1
    )
)
echo Done! All microservice ports freed.
pause

