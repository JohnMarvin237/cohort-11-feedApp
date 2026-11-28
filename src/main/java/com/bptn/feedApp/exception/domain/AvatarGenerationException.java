package com.bptn.feedApp.exception.domain;

// Thrown when the AI avatar cannot be generated (OpenAI down, bad API key, request refused, unreadable image...).
// ExceptionHandling turns it into a 503 Service Unavailable response.
public class AvatarGenerationException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public AvatarGenerationException(String message) {
		super(message);
	}

	public AvatarGenerationException(String message, Throwable cause) {
		super(message, cause);
	}
}