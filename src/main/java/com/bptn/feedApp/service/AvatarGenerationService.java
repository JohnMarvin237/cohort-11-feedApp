package com.bptn.feedApp.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.image.Image;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.image.ImagePrompt;
import org.springframework.ai.image.ImageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.bptn.feedApp.domain.AvatarResponse;
import com.bptn.feedApp.exception.ContentModerationException;
import com.bptn.feedApp.exception.domain.AvatarGenerationException;
import com.bptn.feedApp.exception.domain.AvatarLimitException;
import com.bptn.feedApp.jpa.Profile;
import com.bptn.feedApp.jpa.User;

import jakarta.annotation.PreDestroy;

@Service
public class AvatarGenerationService {

	private static final int MAX_PROMPT_LENGTH = 300;

	// "System prompt prefix": every avatar has the same Feed App style, whatever the user writes
	private static final String STYLE_PREFIX = "A high-quality, professional 3D-render style avatar of ";
	private static final String STYLE_SUFFIX = ", centered, vibrant colors, solid background. "
			+ "Friendly and suitable for all ages: no blood, no gore, no weapons, no nudity. No text, no letters, no watermark.";

	// Stored in Profile.picture as a data URL: 512 px JPEG = a few dozen KB, far under the 1,000,000 limit
	private static final int AVATAR_SIZE = 512;
	private static final float JPEG_QUALITY = 0.85f;

	private static final ZoneId APP_ZONE = ZoneId.of("America/Toronto");

	private static final String UNAVAILABLE_MESSAGE = "The avatar could not be generated right now. Please try again later.";

	final Logger logger = LoggerFactory.getLogger(this.getClass());

	private final ImageModel imageModel;
	private final ModerationService moderationService;
	private final UserService userService;
	private final int dailyLimit;
	private final Duration timeout;
	private final double moderationMaxScore;

	// Image generations of the day, per username. In memory: reset when the backend restarts
	// (the course database has no table for it, and its schema must stay unchanged).
	private final Map<String, DailyCount> generationsToday = new ConcurrentHashMap<>();

	// The image call runs on its own thread so it can be stopped after the timeout
	// (cached pool: threads are reused, and the idle ones stop after 60 s; Java 17 compatible)
	private final ExecutorService executor = Executors.newCachedThreadPool();

	private record DailyCount(LocalDate day, int count) {
	}

	public AvatarGenerationService(ImageModel imageModel, ModerationService moderationService, UserService userService,
			@Value("${feedapp.avatar.daily-limit:5}") int dailyLimit,
			@Value("${feedapp.avatar.timeout:90s}") Duration timeout,
			@Value("${feedapp.avatar.moderation-max-score:0.2}") double moderationMaxScore) {
		this.imageModel = imageModel;
		this.moderationService = moderationService;
		this.userService = userService;
		this.dailyLimit = dailyLimit;
		this.timeout = timeout;
		this.moderationMaxScore = moderationMaxScore;
	}

	@PreDestroy
	void shutdown() {
		this.executor.shutdownNow();
	}

	public AvatarResponse generateAvatar(String prompt) {

		String text = prompt == null ? "" : prompt.trim();

		if (text.isEmpty()) {
			throw new IllegalArgumentException("Please describe the avatar you want.");
		}

		if (text.length() > MAX_PROMPT_LENGTH) {
			throw new IllegalArgumentException("The description must be at most " + MAX_PROMPT_LENGTH + " characters.");
		}

		// 1. Prompt filter: the "Guardian" of the feeds, stricter for avatars, before any (paid) image generation
		try {
			this.moderationService.checkStrict(text, this.moderationMaxScore);
		} catch (ContentModerationException ex) {
			throw new IllegalArgumentException(
					"This description was rejected for violating community standards: " + String.join(", ", ex.getCategories()));
		} catch (RuntimeException ex) {
			this.logger.error("Moderation of the avatar prompt failed", ex);
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE, ex);
		}

		// 2. The profile must exist: the avatar replaces its picture
		User user = this.userService.getUser();
		Profile current = user.getProfile();

		if (current == null) {
			throw new IllegalArgumentException("Please complete your profile before generating an avatar.");
		}

		// 3. Daily limit, counted before the call so two requests at the same time cannot both pass
		String username = SecurityContextHolder.getContext().getAuthentication().getName();
		int remaining = this.reserveGeneration(username);

		String picture;

		try {
			// 4. The style prefix wraps the user's prompt, then the model draws the image
			byte[] generated = this.generateImage(STYLE_PREFIX + text + STYLE_SUFFIX);
			picture = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(toSquareJpeg(generated, AVATAR_SIZE));
		} catch (RuntimeException ex) {
			this.releaseGeneration(username); // a failed generation does not count
			throw ex;
		}

		// 5. Transactional integrity: the database is only updated once the AI has returned a valid image.
		// Same request as the form of the Profile page: every field is kept, only the picture changes.
		Profile profile = new Profile();
		profile.setHeadline(current.getHeadline());
		profile.setBio(current.getBio());
		profile.setCity(current.getCity());
		profile.setCountry(current.getCountry());
		profile.setPicture(picture);

		this.userService.updateUserProfile(profile);

		this.logger.debug("AI avatar generated and saved, username: {}, remaining today: {}", username, remaining);

		return new AvatarResponse(picture, remaining);
	}

	// Returns the generations left after this one, or throws AvatarLimitException
	private int reserveGeneration(String username) {

		LocalDate today = LocalDate.now(APP_ZONE);

		DailyCount updated = this.generationsToday.compute(username, (key, entry) -> {
			int used = (entry == null || !entry.day().equals(today)) ? 0 : entry.count();
			if (used >= this.dailyLimit) {
				throw new AvatarLimitException(String.format(
						"You have used your %d avatar generations for today. Please try again tomorrow.", this.dailyLimit));
			}
			return new DailyCount(today, used + 1);
		});

		return this.dailyLimit - updated.count();
	}

	private void releaseGeneration(String username) {
		this.generationsToday.computeIfPresent(username,
				(key, entry) -> entry.count() <= 1 ? null : new DailyCount(entry.day(), entry.count() - 1));
	}

	private byte[] generateImage(String imagePrompt) {

		// Model and options come from spring.ai.openai.image.options.* in application.yml
		Future<ImageResponse> call = this.executor.submit(() -> this.imageModel.call(new ImagePrompt(imagePrompt)));

		ImageResponse response;

		try {
			// Timeout for this service only: image generation is slow (10 to 20 s), but never wait forever
			response = call.get(this.timeout.toMillis(), TimeUnit.MILLISECONDS);
		} catch (TimeoutException ex) {
			call.cancel(true);
			this.logger.error("AI avatar generation timed out after {}", this.timeout);
			throw new AvatarGenerationException("The avatar is taking too long to generate. Please try again later.", ex);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE, ex);
		} catch (ExecutionException ex) {
			// The prompt passed our moderation, but the image model's own safety system refused it:
			// it is the user's description, not an outage, so a 400 that asks for another description
			if (isRefusedBySafetySystem(ex.getCause())) {
				this.logger.debug("Avatar prompt refused by the OpenAI image safety system");
				throw new IllegalArgumentException(
						"This description was refused by the image safety system. Please describe your avatar differently.");
			}
			// Missing or invalid API key, OpenAI unavailable...
			this.logger.error("AI avatar generation failed", ex.getCause());
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE, ex.getCause());
		}

		Image image = (response == null || response.getResult() == null) ? null : response.getResult().getOutput();

		// GPT Image models answer in base64 (b64_json). An image URL (DALL-E default) is not used:
		// OpenAI image URLs expire, while Profile.picture must keep the avatar for good.
		if (image == null || image.getB64Json() == null || image.getB64Json().isBlank()) {
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE);
		}

		return Base64.getDecoder().decode(image.getB64Json());
	}

	// OpenAI answers 400 "moderation_blocked" (GPT Image) or "content_policy_violation" (DALL-E) when its own
	// image safety system refuses a prompt that the moderation model let through
	static boolean isRefusedBySafetySystem(Throwable error) {

		Throwable current = error;

		for (int depth = 0; current != null && depth < 10; depth++, current = current.getCause()) {
			String message = current.getMessage();
			if (message != null) {
				String text = message.toLowerCase();
				if (text.contains("moderation_blocked") || text.contains("content_policy_violation")
						|| text.contains("safety system")) {
					return true;
				}
			}
		}

		return false;
	}

	// Centered square, size x size pixels at most, JPEG: the PNG from OpenAI (1 to 2 MB) becomes a few dozen KB
	static byte[] toSquareJpeg(byte[] imageBytes, int size) {

		BufferedImage source;

		try {
			source = ImageIO.read(new ByteArrayInputStream(imageBytes));
		} catch (IOException ex) {
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE, ex);
		}

		if (source == null) { // format that ImageIO cannot read
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE);
		}

		int side = Math.min(source.getWidth(), source.getHeight());
		int x = (source.getWidth() - side) / 2;
		int y = (source.getHeight() - side) / 2;
		int target = Math.min(size, side);

		BufferedImage avatar = new BufferedImage(target, target, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = avatar.createGraphics();

		try {
			graphics.setColor(Color.WHITE); // JPEG has no transparency: transparent areas become white, not black
			graphics.fillRect(0, 0, target, target);
			graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			graphics.drawImage(source, 0, 0, target, target, x, y, x + side, y + side, null);
		} finally {
			graphics.dispose();
		}

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();

		try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
			writer.setOutput(ios);
			ImageWriteParam param = writer.getDefaultWriteParam();
			param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			param.setCompressionQuality(JPEG_QUALITY);
			writer.write(null, new IIOImage(avatar, null, null), param);
		} catch (IOException ex) {
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE, ex);
		} finally {
			writer.dispose();
		}

		return out.toByteArray();
	}
}