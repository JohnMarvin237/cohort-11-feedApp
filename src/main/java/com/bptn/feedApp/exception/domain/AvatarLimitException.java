package com.bptn.feedApp.exception.domain;

// Thrown when a user has used all the avatar generations of the day.
// ExceptionHandling turns it into a 429 Too Many Requests response.
public class AvatarLimitException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public AvatarLimitException(String message) {
		super(message);
	}
}