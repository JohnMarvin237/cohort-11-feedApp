package com.bptn.feedApp.exception;

import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.bptn.feedApp.domain.HttpResponse;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import com.auth0.jwt.exceptions.JWTDecodeException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.access.AccessDeniedException;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.LockedException;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.bptn.feedApp.exception.domain.AvatarGenerationException;
import com.bptn.feedApp.exception.domain.CommentSuggestionException;
import com.bptn.feedApp.exception.domain.EmailExistException;
import com.bptn.feedApp.exception.domain.UsernameExistException;
import com.bptn.feedApp.exception.domain.LikeExistException;
import com.bptn.feedApp.exception.domain.EmailNotFoundException;
import com.bptn.feedApp.exception.domain.EmailNotVerifiedException;
import com.bptn.feedApp.exception.domain.UserNotFoundException;
import com.bptn.feedApp.exception.domain.FeedNotFoundException;
import com.bptn.feedApp.exception.domain.FeedNotUserException;
import static org.springframework.http.HttpStatus.METHOD_NOT_ALLOWED;
import java.util.Objects;
import org.springframework.http.HttpMethod;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import jakarta.persistence.NoResultException;
import org.springframework.web.bind.annotation.GetMapping;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import java.util.stream.Collectors;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestController
@RestControllerAdvice
public class ExceptionHandling implements ErrorController {
	
	final Logger logger = LoggerFactory.getLogger(this.getClass());
	
	private static final String TOKEN_DECODE_ERROR = "Token Decode Error";
	private static final String TOKEN_EXPIRED_ERROR = "Token has Expired";
	private static final String ACCOUNT_LOCKED = "Your account has been locked. Please contact administration";
	private static final String METHOD_IS_NOT_ALLOWED = "This request method is not allowed on this endpoint. Please send a '%s' request";
	private static final String INTERNAL_SERVER_ERROR_MSG = "An error occurred while processing the request";
	private static final String INCORRECT_CREDENTIALS = "Username or Password is Incorrect. Please try again";
	private static final String ACCOUNT_DISABLED = "Your account has been disabled. If this is an error, please contact administration";
	private static final String NOT_ENOUGH_PERMISSION = "You do not have enough permission";
	private static final String NOT_AUTHENTICATED = "You need to log in to access this URL";
	private static final String NO_MAPPING_EXIST_URL = "There is no mapping for this URL";
	private static final String ERROR_PATH = "/error";
	
	private ResponseEntity<HttpResponse> createHttpResponse(HttpStatus httpStatus, String message) {
	    return new ResponseEntity<>(new HttpResponse(httpStatus.value(), httpStatus,
	            httpStatus.getReasonPhrase().toUpperCase(), message), httpStatus);
	}
	
	@ExceptionHandler(JWTDecodeException.class)
	public ResponseEntity<HttpResponse> tokenDecodeException() {
	    return this.createHttpResponse(BAD_REQUEST, TOKEN_DECODE_ERROR);
	}
	
	@ExceptionHandler(DisabledException.class)
	public ResponseEntity<HttpResponse> accountDisabledException() {
	    return this.createHttpResponse(BAD_REQUEST, ACCOUNT_DISABLED);
	}
	
	@ExceptionHandler(BadCredentialsException.class)
	public ResponseEntity<HttpResponse> badCredentialsException() {
	    return this.createHttpResponse(BAD_REQUEST, INCORRECT_CREDENTIALS);
	}
	
	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<HttpResponse> accessDeniedException() {
	    return this.createHttpResponse(FORBIDDEN, NOT_ENOUGH_PERMISSION);
	}
	
	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<HttpResponse> authenticationException() {
	    return this.createHttpResponse(FORBIDDEN, NOT_AUTHENTICATED);
	}
	
	@ExceptionHandler(LockedException.class)
	public ResponseEntity<HttpResponse> lockedException() {
	    return this.createHttpResponse(UNAUTHORIZED, ACCOUNT_LOCKED);
	}
	
	@ExceptionHandler(TokenExpiredException.class)
	public ResponseEntity<HttpResponse> tokenExpiredException(TokenExpiredException ex) {
	    return this.createHttpResponse(UNAUTHORIZED, TOKEN_EXPIRED_ERROR);
	}
	
	@ExceptionHandler(EmailExistException.class)
	public ResponseEntity<HttpResponse> emailExistException(EmailExistException ex) {
	    return this.createHttpResponse(BAD_REQUEST, ex.getMessage());
	}
	
	@ExceptionHandler(UsernameExistException.class)
	public ResponseEntity<HttpResponse> usernameExistException(UsernameExistException ex) {
	    return this.createHttpResponse(BAD_REQUEST, ex.getMessage());
	}
	
	@ExceptionHandler(LikeExistException.class)
	public ResponseEntity<HttpResponse> likeExistException(LikeExistException ex) {
	    return this.createHttpResponse(BAD_REQUEST, ex.getMessage());
	}
	
	@ExceptionHandler(EmailNotFoundException.class)
	public ResponseEntity<HttpResponse> emailNotFoundException(EmailNotFoundException ex) {
	    return this.createHttpResponse(BAD_REQUEST, ex.getMessage());
	}
	
	@ExceptionHandler(EmailNotVerifiedException.class)
	public ResponseEntity<HttpResponse> emailNotVerifiedException(EmailNotVerifiedException ex) {
	    return this.createHttpResponse(BAD_REQUEST, ex.getMessage());
	}
	
	@ExceptionHandler(UserNotFoundException.class)
	public ResponseEntity<HttpResponse> userNotFoundException(UserNotFoundException ex) {
	    return this.createHttpResponse(BAD_REQUEST, ex.getMessage());
	}
	
	@ExceptionHandler(FeedNotFoundException.class)
	public ResponseEntity<HttpResponse> feedNotFoundException(FeedNotFoundException ex) {
	    return this.createHttpResponse(BAD_REQUEST, ex.getMessage());
	}
	
	@ExceptionHandler(FeedNotUserException.class)
	public ResponseEntity<HttpResponse> feedNotUserException(FeedNotUserException ex) {
	    return this.createHttpResponse(BAD_REQUEST, ex.getMessage());
	}
	
	@ExceptionHandler(ContentModerationException.class)
	public ResponseEntity<HttpResponse> contentModerationException(ContentModerationException ex) {
	    this.logger.debug(ex.getMessage());
	    return this.createHttpResponse(BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<HttpResponse> illegalArgumentException(IllegalArgumentException ex) {
	    return this.createHttpResponse(BAD_REQUEST, ex.getMessage());
	}
	
	// Same JSON body as the other errors ({..., "message": "..."}): the frontend reads data.message
	@ExceptionHandler(CommentSuggestionException.class)
	public ResponseEntity<HttpResponse> commentSuggestionException(CommentSuggestionException ex) {
	    return this.createHttpResponse(SERVICE_UNAVAILABLE, ex.getMessage());
	}
	
	@ExceptionHandler(AvatarGenerationException.class)
	public ResponseEntity<HttpResponse> avatarGenerationException(AvatarGenerationException ex) {
	    return this.createHttpResponse(SERVICE_UNAVAILABLE, ex.getMessage());
	}
	
	// @Valid failures (e.g. empty feed, picture missing or too large): 400 with the messages of the entity,
	// instead of the generic 500 of the Exception handler
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<HttpResponse> validationException(MethodArgumentNotValidException ex) {
	    String message = ex.getBindingResult().getFieldErrors().stream()
	            .map(FieldError::getDefaultMessage)
	            .filter(Objects::nonNull)
	            .distinct()
	            .collect(Collectors.joining(" "));
	    return this.createHttpResponse(BAD_REQUEST, message.isBlank() ? "Invalid request." : message);
	}
	
	// Uploaded file above spring.servlet.multipart.max-file-size (1 MB by default)
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<HttpResponse> maxUploadSizeExceededException(MaxUploadSizeExceededException ex) {
	    return this.createHttpResponse(BAD_REQUEST, "The image is too large. Please choose a smaller one.");
	}
	
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<HttpResponse> methodNotSupportedException(HttpRequestMethodNotSupportedException ex) {
	    HttpMethod supportedMethod = Objects.requireNonNull(ex.getSupportedHttpMethods()).iterator().next();
	    return this.createHttpResponse(METHOD_NOT_ALLOWED, String.format(METHOD_IS_NOT_ALLOWED, supportedMethod));
	}
	
	@ExceptionHandler(Exception.class)
	public ResponseEntity<HttpResponse> internalServerErrorException(Exception exception) {
	    logger.error(exception.getMessage(),exception);
	    return this.createHttpResponse(INTERNAL_SERVER_ERROR, INTERNAL_SERVER_ERROR_MSG);
	}
	
	@ExceptionHandler(NoResultException.class)
	public ResponseEntity<HttpResponse> notFoundException(NoResultException exception) {
	    logger.error(exception.getMessage());
	    return this.createHttpResponse(NOT_FOUND, exception.getMessage());
	}
	
	@GetMapping(ERROR_PATH)
	public ResponseEntity<HttpResponse> notFound404() throws Exception {
	    return this.createHttpResponse(NOT_FOUND, NO_MAPPING_EXIST_URL);
	}
}