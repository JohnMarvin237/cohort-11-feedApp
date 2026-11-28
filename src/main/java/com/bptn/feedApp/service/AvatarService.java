package com.bptn.feedApp.service;

import java.io.IOException;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.bptn.feedApp.jpa.Profile;
import com.bptn.feedApp.jpa.User;

@Service
public class AvatarService {

	// 700 KB of image = at most 955,760 base64 characters: under the 1,000,000 limit of Profile.picture
	static final long MAX_AVATAR_BYTES = 700 * 1024;

	final Logger logger = LoggerFactory.getLogger(this.getClass());

	private final UserService userService;

	public AvatarService(UserService userService) {
		this.userService = userService;
	}

	public User uploadAiAvatar(MultipartFile file) {

		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("Please choose an image for your AI avatar.");
		}

		if (file.getSize() > MAX_AVATAR_BYTES) {
			throw new IllegalArgumentException("The AI avatar must be smaller than 700 KB.");
		}

		byte[] bytes;

		try {
			bytes = file.getBytes();
		} catch (IOException ex) {
			throw new IllegalArgumentException("The AI avatar could not be read. Please try again.", ex);
		}

		// The type comes from the file's first bytes, never from its name or the Content-Type sent by the browser
		String imageType = detectImageType(bytes);

		if (imageType == null) {
			throw new IllegalArgumentException("Please choose a JPEG, PNG or WebP image.");
		}

		User user = this.userService.getUser();
		Profile current = user.getProfile();

		if (current == null) {
			throw new IllegalArgumentException("Please complete your profile before adding an AI avatar.");
		}

		// Same request as the form of the Profile page: every field is kept, only the picture changes
		Profile profile = new Profile();
		profile.setHeadline(current.getHeadline());
		profile.setBio(current.getBio());
		profile.setCity(current.getCity());
		profile.setCountry(current.getCountry());
		profile.setPicture("data:image/" + imageType + ";base64," + Base64.getEncoder().encodeToString(bytes));

		this.logger.debug("AI avatar uploaded, username: {}, type: {}, size: {} bytes", user.getUsername(), imageType,
				bytes.length);

		return this.userService.updateUserProfile(profile);
	}

	// "jpeg", "png" or "webp" from the file signature (magic bytes), null for anything else
	static String detectImageType(byte[] b) {

		if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
			return "jpeg";
		}

		if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G' && b[4] == 0x0D
				&& b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
			return "png";
		}

		if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E'
				&& b[10] == 'B' && b[11] == 'P') {
			return "webp";
		}

		return null;
	}
}