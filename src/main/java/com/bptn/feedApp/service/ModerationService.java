package com.bptn.feedApp.service;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.moderation.Categories;
import org.springframework.ai.moderation.CategoryScores;
import org.springframework.ai.moderation.Moderation;
import org.springframework.ai.moderation.ModerationModel;
import org.springframework.ai.moderation.ModerationPrompt;
import org.springframework.ai.moderation.ModerationResult;
import org.springframework.stereotype.Service;

import com.bptn.feedApp.exception.ContentModerationException;

// The "Guardian": the moderation check of FeedService, moved here so the avatar generator can re-use it
@Service
public class ModerationService {

	final Logger logger = LoggerFactory.getLogger(this.getClass());

	private final ModerationModel moderationModel;

	public ModerationService(ModerationModel moderationModel) {
		this.moderationModel = moderationModel;
	}

	// Feeds: throws ContentModerationException, with the flagged categories, if OpenAI flags the text
	public void check(String text) throws ContentModerationException {

		for (ModerationResult result : this.moderate(text).getResults()) {
			if (result.isFlagged()) {
				List<String> categories = this.getFlaggedCategories(result.getCategories());
				this.logger.debug("Text rejected by moderation, categories: {}", categories);
				throw new ContentModerationException(categories);
			}
		}
	}

	// Avatars: stricter. An avatar is shown next to every post and comment of the user, so a text is also
	// refused when a category score is above maxScore, even if OpenAI's default threshold does not flag it
	// (e.g. "bloody knife": no violent act, but not a picture for a profile)
	public void checkStrict(String text, double maxScore) throws ContentModerationException {

		for (ModerationResult result : this.moderate(text).getResults()) {

			CategoryScores scores = result.getCategoryScores();
			this.logger.debug(
					"Moderation scores, violence: {}, violence/graphic: {}, sexual: {}, hate: {}, harassment: {}, self-harm: {}",
					scores.getViolence(), scores.getViolenceGraphic(), scores.getSexual(), scores.getHate(),
					scores.getHarassment(), scores.getSelfHarm());

			List<String> categories = result.isFlagged() ? this.getFlaggedCategories(result.getCategories())
					: new ArrayList<>();

			for (String category : this.getCategoriesAbove(scores, maxScore)) {
				if (!categories.contains(category)) {
					categories.add(category);
				}
			}

			if (!categories.isEmpty()) {
				this.logger.debug("Text rejected by strict moderation, categories: {}", categories);
				throw new ContentModerationException(categories);
			}
		}
	}

	private Moderation moderate(String text) {
		return this.moderationModel.call(new ModerationPrompt(text)).getResult().getOutput();
	}

	private List<String> getFlaggedCategories(Categories c) {

		List<String> flagged = new ArrayList<>();

		if (c.isHate())
			flagged.add("Hate Speech");
		if (c.isHateThreatening())
			flagged.add("Hate/Threatening");
		if (c.isHarassment())
			flagged.add("Harassment");
		if (c.isHarassmentThreatening())
			flagged.add("Harassment/Threatening");
		if (c.isViolence())
			flagged.add("Violence");
		if (c.isViolenceGraphic())
			flagged.add("Graphic Violence");
		if (c.isSelfHarm())
			flagged.add("Self-Harm");
		if (c.isSexual())
			flagged.add("Sexual");
		if (c.isSexualMinors())
			flagged.add("Sexual/Minors");

		return flagged;
	}

	// Same names as getFlaggedCategories, from the scores (0 to 1) instead of OpenAI's yes/no decision
	private List<String> getCategoriesAbove(CategoryScores s, double maxScore) {

		List<String> risky = new ArrayList<>();

		if (s.getHate() > maxScore)
			risky.add("Hate Speech");
		if (s.getHateThreatening() > maxScore)
			risky.add("Hate/Threatening");
		if (s.getHarassment() > maxScore)
			risky.add("Harassment");
		if (s.getHarassmentThreatening() > maxScore)
			risky.add("Harassment/Threatening");
		if (s.getViolence() > maxScore)
			risky.add("Violence");
		if (s.getViolenceGraphic() > maxScore)
			risky.add("Graphic Violence");
		if (s.getSelfHarm() > maxScore)
			risky.add("Self-Harm");
		if (s.getSexual() > maxScore)
			risky.add("Sexual");
		if (s.getSexualMinors() > maxScore)
			risky.add("Sexual/Minors");

		return risky;
	}
}