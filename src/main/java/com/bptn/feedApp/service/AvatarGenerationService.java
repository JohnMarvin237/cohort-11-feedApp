package com.bptn.feedApp.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.image.Image;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.image.ImagePrompt;
import org.springframework.ai.image.ImageResponse;
import org.springframework.ai.moderation.ModerationModel;
import org.springframework.ai.moderation.ModerationPrompt;
import org.springframework.ai.moderation.ModerationResult;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;
import org.springframework.web.multipart.MultipartFile;

import com.bptn.feedApp.exception.domain.AvatarGenerationException;

@Service
public class AvatarGenerationService {

	private static final int MAX_DESCRIPTION_LENGTH = 500;

	// The browser already shrinks the photo to 1024 px: 4 MB is only a safety limit
	private static final long MAX_PHOTO_BYTES = 4L * 1024 * 1024;

	// Size of the avatar sent back (it is shown 144 px wide at most): about 30 to 60 KB in JPEG
	private static final int AVATAR_SIZE = 512;
	private static final float JPEG_QUALITY = 0.85f;

	private static final String UNAVAILABLE_MESSAGE = "The avatar could not be generated. Try another description, or try again later.";

	private static final String APPEARANCE_PROMPT = """
			You help draw a profile avatar from a photo.
			Describe only what is visible and useful to draw the person: hair (color, length, style), facial hair,
			glasses, skin tone, approximate age range, expression, clothing colors and accessories.
			Answer in English, in one short paragraph of at most 60 words.
			Never guess a name, an identity, a nationality or an origin.
			If there is no person in the photo, describe its main subject in the same way.
			""";

	final Logger logger = LoggerFactory.getLogger(this.getClass());

	private final ChatClient chatClient;
	private final ImageModel imageModel;
	private final ModerationModel moderationModel;

	// ChatClient.Builder is a new builder for each service: CommentSuggestionService keeps its own system prompt
	public AvatarGenerationService(ChatClient.Builder chatClientBuilder, ImageModel imageModel,
			ModerationModel moderationModel) {
		this.chatClient = chatClientBuilder.build();
		this.imageModel = imageModel;
		this.moderationModel = moderationModel;
	}

	// Returns the generated avatar as "data:image/jpeg;base64,...". Nothing is saved here.
	public String generateAvatar(String description, MultipartFile photo) {

		String text = description == null ? "" : description.trim();

		if (text.isEmpty()) {
			throw new IllegalArgumentException("Please describe the avatar you want.");
		}

		if (text.length() > MAX_DESCRIPTION_LENGTH) {
			throw new IllegalArgumentException("The description must be at most 500 characters.");
		}

		this.checkModeration(text);

		// Optional starting photo: the chat model (vision) describes the person, the image model draws from it
		String appearance = (photo != null && !photo.isEmpty()) ? this.describeAppearance(photo) : null;

		byte[] generated = this.generateImage(buildImagePrompt(text, appearance));

		this.logger.debug("AI avatar generated, with starting photo: {}", appearance != null);

		return "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(toSquareJpeg(generated, AVATAR_SIZE));
	}

	private void checkModeration(String text) {

		boolean flagged = false;

		try {
			for (ModerationResult result : this.moderationModel.call(new ModerationPrompt(text)).getResult().getOutput()
					.getResults()) {
				flagged = flagged || result.isFlagged();
			}
		} catch (RuntimeException ex) {
			this.logger.error("Moderation of the avatar description failed", ex);
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE, ex);
		}

		if (flagged) {
			throw new IllegalArgumentException(
					"This description breaks the community standards. Please describe your avatar differently.");
		}
	}

	private String describeAppearance(MultipartFile photo) {

		if (photo.getSize() > MAX_PHOTO_BYTES) {
			throw new IllegalArgumentException("The starting photo must be smaller than 4 MB.");
		}

		byte[] bytes;

		try {
			bytes = photo.getBytes();
		} catch (IOException ex) {
			throw new IllegalArgumentException("The starting photo could not be read. Please try again.", ex);
		}

		// The type comes from the file's first bytes, never from its name
		String imageType = AvatarService.detectImageType(bytes);

		if (imageType == null) {
			throw new IllegalArgumentException("The starting photo must be a JPEG, PNG or WebP image.");
		}

		final byte[] photoBytes = bytes;

		try {
			String appearance = this.chatClient.prompt()
					.system(APPEARANCE_PROMPT)
					.user(u -> u.text("Describe this photo for the avatar.")
							.media(MimeType.valueOf("image/" + imageType), new ByteArrayResource(photoBytes)))
					.call()
					.content();

			return (appearance == null || appearance.isBlank()) ? null : appearance.trim();

		} catch (RuntimeException ex) {
			this.logger.error("Description of the starting photo failed", ex);
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE, ex);
		}
	}

	private byte[] generateImage(String prompt) {

		Image image;

		try {
			// Model and options come from spring.ai.openai.image.options.* in application.yml
			ImageResponse response = this.imageModel.call(new ImagePrompt(prompt));
			image = (response == null || response.getResult() == null) ? null : response.getResult().getOutput();
		} catch (RuntimeException ex) {
			// Missing or invalid API key, OpenAI unavailable, prompt refused by the OpenAI safety system...
			this.logger.error("AI avatar generation failed", ex);
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE, ex);
		}

		// GPT Image models always answer in base64 (b64_json), never with a URL
		if (image == null || image.getB64Json() == null || image.getB64Json().isBlank()) {
			throw new AvatarGenerationException(UNAVAILABLE_MESSAGE);
		}

		return Base64.getDecoder().decode(image.getB64Json());
	}

	static String buildImagePrompt(String description, String appearance) {

		StringBuilder prompt = new StringBuilder("Profile avatar for a social network. ").append(description)
				.append('\n');

		if (appearance != null) {
			prompt.append("The avatar must look like this person: ").append(appearance).append('\n');
		}

		return prompt.append("Square image, head and shoulders centered, simple background, friendly look. ")
				.append("No text, no letters, no watermark.").toString();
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