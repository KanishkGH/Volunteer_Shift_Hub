package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;

/**
 * Partial update payload for {@code OrganizerProfile}.
 * Presence flags distinguish omitted fields (preserved) from fields
 * explicitly supplied as {@code null} (rejected with HTTP 400).
 */
public class OrganizerProfilePatchRequest {

	private String name;
	private boolean nameProvided;

	private String email;
	private boolean emailProvided;

	private String mission;
	private boolean missionProvided;

	private List<String> causes;
	private boolean causesProvided;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
		this.nameProvided = true;
	}

	@JsonIgnore
	public boolean isNameProvided() {
		return nameProvided;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
		this.emailProvided = true;
	}

	@JsonIgnore
	public boolean isEmailProvided() {
		return emailProvided;
	}

	public String getMission() {
		return mission;
	}

	public void setMission(String mission) {
		this.mission = mission;
		this.missionProvided = true;
	}

	@JsonIgnore
	public boolean isMissionProvided() {
		return missionProvided;
	}

	public List<String> getCauses() {
		return causes;
	}

	public void setCauses(List<String> causes) {
		this.causes = causes;
		this.causesProvided = true;
	}

	@JsonIgnore
	public boolean isCausesProvided() {
		return causesProvided;
	}

}
