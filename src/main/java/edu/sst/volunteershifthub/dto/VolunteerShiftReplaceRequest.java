package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record VolunteerShiftReplaceRequest(
	@NotBlank(message = "Shift title is required")
	@Size(max = 200, message = "Shift title must be at most 200 characters")
	String title,

	@NotBlank(message = "Description is required")
	@Size(max = 2000, message = "Description must be at most 2000 characters")
	String description,

	@NotEmpty(message = "At least one cause tag is required")
	List<
		@NotBlank(message = "Cause tag must not be blank")
		@Size(max = 100, message = "Cause tag must be at most 100 characters")
		String
	> causeTags,

	@NotNull(message = "Owner ID is required")
	@Positive(message = "Owner ID must be a positive number")
	Long ownerId
) {
}
