package com.bptn.feedApp.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bptn.feedApp.domain.AvatarRequest;
import com.bptn.feedApp.domain.AvatarResponse;
import com.bptn.feedApp.service.AvatarGenerationService;

@CrossOrigin
@RestController
@RequestMapping("/profile")
public class ProfileController {

	final Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	AvatarGenerationService avatarGenerationService;

	// Generates an AI avatar from a short description and saves it as the profile picture
	@PostMapping("/generate-avatar")
	public AvatarResponse generateAvatar(@RequestBody AvatarRequest request) {

		// The prompt itself is not logged
		this.logger.debug("Generating AI Avatar");

		return this.avatarGenerationService.generateAvatar(request.prompt());
	}
}