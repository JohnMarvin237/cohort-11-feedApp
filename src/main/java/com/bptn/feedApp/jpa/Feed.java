package com.bptn.feedApp.jpa;

import java.io.Serializable;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.sql.Timestamp;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Entity
@Table(name="\"Feed\"")
public class Feed implements Serializable {

	private static final long serialVersionUID = 1L;

	// static: constants belong to the class, Hibernate ignores static fields (no column).
	// Not a database rule (feedAppModel has no length limit): only a safety cap on the request size.
	private static final int MAX_PICTURE_LENGTH = 1_000_000;
	
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	@Column(name="\"feedId\"")
	private Integer feedId;
	
	// Required: "Feed".picture is NOT NULL in feedAppModel.
	// Temporary: base64 data URL until pictures move to file storage (it will then be a URL)
	@NotBlank(message = "Please add a picture to your feed.")
	@Size(max = MAX_PICTURE_LENGTH, message = "This picture is too large. Please choose a smaller one.")
	@Pattern(regexp = "^data:image/(jpeg|png|webp);base64,[A-Za-z0-9+/]+={0,2}$",
	         message = "The picture must be a JPEG, PNG or WebP image.")
	private String picture;
	
	// Required: "Feed".content is NOT NULL in feedAppModel (no length limit)
	@NotBlank(message = "Your feed cannot be empty.")
	private String content;
	
	@Column(name="\"createdOn\"")
	private Timestamp createdOn;
	
	@ManyToOne
	@JoinColumn(name="\"userId\"")
	private User user;
	
	@JsonInclude(Include.NON_NULL)
	@OneToMany(mappedBy="feed", cascade=CascadeType.ALL, fetch=FetchType.EAGER)
	private List<FeedMetaData> feedMetaData;
	
	public Feed() { 
	}

	public Integer getFeedId() {
		return feedId;
	}

	public void setFeedId(Integer feedId) {
		this.feedId = feedId;
	}

	public String getPicture() {
		return picture;
	}

	public void setPicture(String picture) {
		this.picture = picture;
	}
	
	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public Timestamp getCreatedOn() {
		return createdOn;
	}

	public void setCreatedOn(Timestamp createdOn) {
		this.createdOn = createdOn;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public List<FeedMetaData> getFeedMetaData() {
		return feedMetaData;
	}

	public void setFeedMetaData(List<FeedMetaData> feedMetaData) {
		this.feedMetaData = feedMetaData;
	}

	@Override
	public String toString() {
		// No picture (base64) and no relations: avoids huge logs and Feed <-> FeedMetaData loops
		return "Feed [feedId=" + feedId + ", content=" + content + ", createdOn=" + createdOn
				+ ", userId=" + (user != null ? user.getUserId() : null) + "]";
	}	
	
}