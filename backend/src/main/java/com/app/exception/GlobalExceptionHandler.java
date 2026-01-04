
package com.app.exception;

import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<?> handleValidation(MethodArgumentNotValidException ex) {
    return ResponseEntity.badRequest().body(
        Map.of("error","Validation failed")
    );
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<?> handle(Exception ex) {
    return ResponseEntity.status(500).body(
        Map.of("error","Internal server error")
    );
  }
}
