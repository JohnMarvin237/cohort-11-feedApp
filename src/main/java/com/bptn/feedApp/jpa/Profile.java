package com.bptn.feedApp.jpa;

import java.io.Serializable;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonProperty.Access;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;

@Entity
@Table(name="\"Profile\"")
public class Profile implements Serializable {

	private static final long serialVersionUID = 1L;
	// Not a database rule (feedAppModel has no length limit): only a safety cap on the request size
	private static final int MAX_PICTURE_LENGTH = 1_000_000; // 1 MB
	private static final String PICTURE_PATTERN = "^data:image/(jpeg|png|webp);base64,[A-Za-z0-9+/]+={0,2}$";
	
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	@Column(name="\"profileId\"")
	@JsonProperty(access = Access.WRITE_ONLY)
	private Integer profileId;
	
	// Optional, no length limit (feedAppModel: "Profile".bio, city and country accept NULL)
	private String bio;

	private String city;

	private String country;

	// Required: "Profile".headline is NOT NULL in feedAppModel (no length limit)
	@NotBlank(message = "Headline is required.")
	private String headline;

	// Required: "Profile".picture is NOT NULL in feedAppModel.
	// Temporary: base64 data URL until pictures move to file storage (it will then be a URL)
	@NotBlank(message = "Please upload a profile picture.")
	@Size(max = MAX_PICTURE_LENGTH, message = "This picture is too large. Please choose a smaller one.")
	@Pattern(regexp = PICTURE_PATTERN,
		         message = "The picture must be a JPEG, PNG or WebP image.")
	private String picture;
	
	@OneToOne
	@JsonIgnore
	@JoinColumn(name="\"userId\"")
	private User user;
	
	public Profile() {
	}

	public Integer getProfileId() {
		return profileId;
	}

	public void setProfileId(Integer profileId) {
		this.profileId = profileId;
	}

	public String getBio() {
		return bio;
	}

	public void setBio(String bio) {
		this.bio = bio;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getCountry() {
		return country;
	}

	public void setCountry(String country) {
		this.country = country;
	}

	public String getHeadline() {
		return headline;
	}

	public void setHeadline(String headline) {
		this.headline = headline;
	}

	public String getPicture() {
		return picture;
	}

	public void setPicture(String picture) {
		this.picture = picture;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	@Override
	public String toString() {
		// No picture (base64) and only the userId: avoids huge logs and Profile <-> User loops
		return "Profile [profileId=" + profileId + ", bio=" + bio + ", city=" + city + ", country=" + country
				+ ", headline=" + headline + ", userId=" + (user != null ? user.getUserId() : null) + "]";
	}
	
}