package com.bptn.feedApp.exception.domain;

// Thrown when the AI comment suggestions cannot be produced (OpenAI down, bad API key, unreadable answer...).
// ExceptionHandling turns it into a 503 Service Unavailable response.
public class CommentSuggestionException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public CommentSuggestionException(String message) {
		super(message);
	}

	public CommentSuggestionException(String message, Throwable cause) {
		super(message, cause);
	}
}