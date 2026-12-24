package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record OrganizerProfileReplaceRequest(
	@NotBlank(message = "Organization name is required")
	@Size(max = 200, message = "Organization name must be at most 200 characters")
	String name,

	@NotBlank(message = "Contact email is required")
	@Email(message = "Contact email must be valid")
	@Size(max = 255, message = "Contact email must be at most 255 characters")
	String email,

	@NotBlank(message = "Mission is required")
	@Size(max = 1000, message = "Mission must be at most 1000 characters")
	String mission,

	@NotEmpty(message = "At least one cause tag is required")
	List<
		@NotBlank(message = "Cause tag must not be blank")
		@Size(max = 100, message = "Cause tag must be at most 100 characters")
		String
	> causes
) {
}
