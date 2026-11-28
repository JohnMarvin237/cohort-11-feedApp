package com.bptn.feedApp.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bptn.feedApp.domain.PageResponse;
import com.bptn.feedApp.exception.ContentModerationException;
import com.bptn.feedApp.jpa.Feed;
import com.bptn.feedApp.jpa.FeedMetaData;
import com.bptn.feedApp.service.CommentSuggestionService;
import com.bptn.feedApp.service.FeedService;

import jakarta.validation.Valid;

@CrossOrigin
@RestController
@RequestMapping("/feeds")
public class FeedController {
	
	@Autowired
	FeedService feedService;

	@Autowired
	CommentSuggestionService commentSuggestionService;

	final Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@PostMapping
	public ResponseEntity<Feed> createFeed(@Valid @RequestBody Feed feed) throws ContentModerationException {

	    this.logger.debug("Creating Feed");

	    return new ResponseEntity<>(this.feedService.createFeed(feed), HttpStatus.CREATED);
	}
	
	@GetMapping("/{feedId}")
	public Feed getFeed(@PathVariable int feedId) {
	      
	   logger.debug("Getting Feed, feedId: {}", feedId);
	      
	   return this.feedService.getFeedById(feedId); 
	}
	
	@GetMapping("/user/{pageNum}/{pageSize}")
	public PageResponse<Feed> getUserFeeds(@PathVariable int pageNum, @PathVariable int pageSize) {
	        
	    logger.debug("Getting User Feeds List, pageNum: {}, pageSize: {}", pageNum, pageSize);
	        
	    return this.feedService.getUserFeeds(pageNum, pageSize);    
	}
	
	@GetMapping("/other/{pageNum}/{pageSize}")
	public PageResponse<Feed> getOtherUsersFeeds(@PathVariable int pageNum, @PathVariable int pageSize) {
	        
	    logger.debug("Getting Other Users Feeds List, pageNum: {}, pageSize: {}", pageNum, pageSize);
	        
	    return this.feedService.getOtherUsersFeeds(pageNum, pageSize);  
	}
	
	@PostMapping("/meta/{feedId}")
	public FeedMetaData createFeedMetaData(@PathVariable int feedId, @RequestBody FeedMetaData meta) {
	        
	    logger.debug("Creating FeedMetaData, feedId: {}", feedId);
	        
	    return this.feedService.createFeedMetaData(feedId, meta);
	}

	// At most 2 AI-generated comments for this feed. 503 if the AI service fails (see ExceptionHandling).
	@GetMapping("/{feedId}/comment-suggestions")
	public List<String> getCommentSuggestions(@PathVariable int feedId) {

	    logger.debug("Getting Comment Suggestions, feedId: {}", feedId);

	    return this.commentSuggestionService.getCommentSuggestions(feedId);
	}
	
	@DeleteMapping("/{feedId}")
	public void deleteFeed(@PathVariable int feedId) {
	        
	    logger.debug("Deleting Feed, feedId: {}", feedId);
	        
	    this.feedService.deleteFeed(feedId);    
	}
}