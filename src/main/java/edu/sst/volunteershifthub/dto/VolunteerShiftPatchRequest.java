package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;

/**
 * Partial update payload for {@code VolunteerShift}.
 * Presence flags distinguish omitted fields (preserved) from fields
 * explicitly supplied as {@code null} (rejected with HTTP 400).
 */
public class VolunteerShiftPatchRequest {

	private String title;
	private boolean titleProvided;

	private String description;
	private boolean descriptionProvided;

	private List<String> causeTags;
	private boolean causeTagsProvided;

	private Long ownerId;
	private boolean ownerIdProvided;

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
		this.titleProvided = true;
	}

	@JsonIgnore
	public boolean isTitleProvided() {
		return titleProvided;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
		this.descriptionProvided = true;
	}

	@JsonIgnore
	public boolean isDescriptionProvided() {
		return descriptionProvided;
	}

	public List<String> getCauseTags() {
		return causeTags;
	}

	public void setCauseTags(List<String> causeTags) {
		this.causeTags = causeTags;
		this.causeTagsProvided = true;
	}

	@JsonIgnore
	public boolean isCauseTagsProvided() {
		return causeTagsProvided;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
		this.ownerIdProvided = true;
	}

	@JsonIgnore
	public boolean isOwnerIdProvided() {
		return ownerIdProvided;
	}

}
