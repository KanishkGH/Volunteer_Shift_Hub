package edu.sst.volunteershifthub.dto;

import java.util.List;

public record VolunteerShiftResponse(
	Long id,
	String title,
	String description,
	List<String> causeTags,
	Long ownerId
) {
}
