# FeedbackApp - Backend Service

This is the main orchestrator for the application. It handles API requests, compiles Java code, and communicates with the AI service when needed.

## What It Does
*   **Java Compilation**: Compiles and runs Java code in temporary isolated directories.
*   **Python Execution**: Delegates Python execution to the AI service but manages the request flow.
*   **AI Routing**: If compilation fails or a runtime error occurs, it packages the error logs and sends them to the AI service for analysis.

## Setup & Run

### Prerequisites
*   Java JDK 17+
*   Maven

### Running Locally
```bash
mvn spring-boot:run
```
The server will start on `http://localhost:8080`.

### Configuration
The app listens for the AI service at `http://localhost:8000` by default. You can change this in `src/main/resources/application.properties` (or `application.yml`) if your setup is different.
