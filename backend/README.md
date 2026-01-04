# FeedbackApp Backend

The Spring Boot backend acts as the orchestrator for the FeedbackApp, handling API requests, validating Java syntax, and delegating complex logic analysis to the AI Service.

## Features
- **Smart Orchestration**: Checks for compilation errors *before* calling the expensive AI service.
- **Syntax Validation**: Uses the system Java compiler to detect syntax errors (e.g., missing semicolons, invalid class names).
- **Dynamic Compilation**: Automatically handles `public class` names for compilation.
- **Resilient Integration**: Gracefully handles AI service unavailability.
- **Auto-Cleanup**: Uses isolated temporary directories for every compilation request and recursively deletes them to keep the environment clean.

## Tech Stack
- **Framework**: Spring Boot 3.x
- **Language**: Java 17+
- **Build Tool**: Maven

## Prerequisites
- Java Development Kit (JDK) 17 or higher
- Maven

## Installation & Running

1. **Configure AI Service URL** (Optional):
   By default, it expects the AI service at `http://localhost:8000`. You can change this in `src/main/resources/application.yml`.

2. **Run the Application**:
   ```bash
   mvn spring-boot:run
   ```

The backend will start on port `8080`.
