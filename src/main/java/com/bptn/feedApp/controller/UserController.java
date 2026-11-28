package com.bptn.feedApp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.bptn.feedApp.exception.domain.AvatarResponse;
import com.bptn.feedApp.jpa.Profile;
import com.bptn.feedApp.jpa.User;
import com.bptn.feedApp.service.AvatarGenerationService;
import com.bptn.feedApp.service.AvatarService;
import com.bptn.feedApp.service.UserService;

import jakarta.validation.Valid;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.CrossOrigin;
import static org.springframework.http.HttpStatus.OK;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.JsonNode;

//	REST - REpresentational State Transfer
//	SOAP = stateful, REST = stateless

@CrossOrigin(exposedHeaders = "Authorization")
@RestController
@RequestMapping("/user")
public class UserController {
	
	final Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@Autowired
	UserService userService;

	@Autowired
	AvatarService avatarService;

	@Autowired
	AvatarGenerationService avatarGenerationService;
	
	@GetMapping("/test")
	public String testControllerr() {
		logger.debug("The testController() method was invoked!");
		return "The FeedApp application is up and running";
	}
	
	@GetMapping("/")
	public List<User> listUsers() {
		logger.debug("The listUsers() method was invoked!");
		return this.userService.listUsers();
	}
	
	@GetMapping("/{username}")
	public Optional<User> findByUsername(@PathVariable String username) {
		logger.debug("The findByUsername() method was invoked!, username={}", username);
		return this.userService.findByUsername(username);
	}
	
	@PostMapping("/signup")
	public User signup(@RequestBody User user) {     
		
		logger.debug("Signing up, username: {}", user.getUsername());
		
		return this.userService.signup(user);
	}
	
	@GetMapping("/verify/email")
	public void verifyEmail() {
		
		logger.debug("Verifying Email");
		
		this.userService.verifyEmail();
	}
	
	@PostMapping("/login")
	public ResponseEntity<User> login(@RequestBody User user) {
	    
	    // Never log a password, even in debug
	    logger.debug("Authenticating, username: {}", user.getUsername());
	        
	    /* Spring Security Authentication. */
	    user = this.userService.authenticate(user);

	    /* Generate JWT and HTTP Header */
	    HttpHeaders jwtHeader = this.userService.generateJwtHeader(user.getUsername());
	                
	    logger.debug("User Authenticated, username: {}", user.getUsername());
	        
	    return new ResponseEntity<>(user, jwtHeader, OK);
	}
	
	@GetMapping("/reset/{emailId}")
	public void sendResetPasswordEmail(@PathVariable String emailId) {
	        
	        logger.debug("Sending Reset Password Email, emailId: {}", emailId);
	        
	        this.userService.sendResetPasswordEmail(emailId);
	}
	
	@PostMapping("/reset")
	public void passwordReset(@RequestBody JsonNode json) {

	    // Never log the new password
	    logger.debug("Resetting Password");

	    this.userService.resetPassword(json.get("password").asText());
	}
	
	@GetMapping("/get")
	public User getUser() {
	      
	   logger.debug("Getting User Data");
	      
	   return this.userService.getUser();
	}
	
	@PostMapping("/update")
	public User updateUser(@RequestBody User user) {
	        
	    logger.debug("Updating User Data");
	        
	    return this.userService.updateUser(user);
	}
	
	@PostMapping("/update/profile")
	public User updateUserProfile(@Valid @RequestBody Profile profile) {
	        
	    // Don't log the whole profile: toString() includes the base64 picture (tens of KB)
	    logger.debug("Updating User Profile Data");
	        
	    return this.userService.updateUserProfile(profile);
	}

	// Generates an AI avatar from a description and an optional starting photo (multipart/form-data).
	// Returns a preview only: nothing is saved until the user chooses it (POST /user/update/avatar).
	@PostMapping(value = "/avatar/generate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public AvatarResponse generateAiAvatar(@RequestParam(value = "description", required = false) String description,
	        @RequestParam(value = "photo", required = false) MultipartFile photo) {

	    // Neither the description nor the photo is logged
	    logger.debug("Generating AI Avatar");

	    return new AvatarResponse(this.avatarGenerationService.generateAvatar(description, photo));
	}

	// Saves the chosen AI avatar, sent as a real file (multipart/form-data, field "file").
	// required = false: a missing file gets a clear 400 from AvatarService instead of a generic error.
	@PostMapping(value = "/update/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public User uploadAiAvatar(@RequestParam(value = "file", required = false) MultipartFile file) {

	    logger.debug("Uploading AI Avatar");

	    return this.avatarService.uploadAiAvatar(file);
	}
	
}