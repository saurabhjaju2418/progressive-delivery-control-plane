package dev.saurabh.delivery.api;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestControllerAdvice
public class ApiErrors {
  @ExceptionHandler(EntityNotFoundException.class)
  ResponseEntity<Map<String,String>> missing(EntityNotFoundException e){return body(HttpStatus.NOT_FOUND,e.getMessage());}
  @ExceptionHandler(IllegalStateException.class)
  ResponseEntity<Map<String,String>> conflict(IllegalStateException e){return body(HttpStatus.CONFLICT,e.getMessage());}
  @ExceptionHandler(IllegalArgumentException.class)
  ResponseEntity<Map<String,String>> bad(IllegalArgumentException e){return body(HttpStatus.BAD_REQUEST,e.getMessage());}
  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<Map<String,String>> invalid(MethodArgumentNotValidException e){
    var f=e.getBindingResult().getFieldError();
    return body(HttpStatus.BAD_REQUEST, f==null?"Validation failed":f.getField()+": "+f.getDefaultMessage());
  }
  @ExceptionHandler(RoleGuard.ForbiddenException.class)
  ResponseEntity<Map<String,String>> forbidden(RoleGuard.ForbiddenException e){return body(HttpStatus.FORBIDDEN,e.getMessage());}
  private ResponseEntity<Map<String,String>> body(HttpStatus s,String m){
    return ResponseEntity.status(s).body(Map.of("error",m==null?s.getReasonPhrase():m));}
}
