package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class OrganizerProfileService {

	private static final int MAX_NAME_LENGTH = 200;
	private static final int MAX_EMAIL_LENGTH = 255;
	private static final int MAX_MISSION_LENGTH = 1000;
	private static final int MAX_TAG_LENGTH = 100;
	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

	private final OrganizerProfileRepository repository;

	public OrganizerProfileService(OrganizerProfileRepository repository) {
		this.repository = repository;
	}

	public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
		String name = validateRequiredText(request.name(), "Organization name", MAX_NAME_LENGTH);
		String email = validateEmail(request.email());
		String mission = validateRequiredText(request.mission(), "Mission", MAX_MISSION_LENGTH);
		Set<String> causes = normalizeTags(request.causes(), "causes");

		ensureEmailAvailable(email, null);

		OrganizerProfile profile = new OrganizerProfile(name, email, mission, causes);
		try {
			return toResponse(repository.saveAndFlush(profile));
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(
				HttpStatus.CONFLICT,
				"An organizer profile with contact email '" + email + "' already exists",
				ex
			);
		}
	}

	@Transactional(readOnly = true)
	public List<OrganizerProfileResponse> findAll() {
		return repository.findAll().stream()
			.map(this::toResponse)
			.toList();
	}

	@Transactional(readOnly = true)
	public OrganizerProfileResponse findById(Long id) {
		return toResponse(findEntityOrThrow(id));
	}

	public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
		OrganizerProfile existing = findEntityOrThrow(id);

		String name = validateRequiredText(request.name(), "Organization name", MAX_NAME_LENGTH);
		String email = validateEmail(request.email());
		String mission = validateRequiredText(request.mission(), "Mission", MAX_MISSION_LENGTH);
		Set<String> causes = normalizeTags(request.causes(), "causes");

		ensureEmailAvailable(email, existing.getId());

		existing.setName(name);
		existing.setEmail(email);
		existing.setMission(mission);
		existing.setCauses(causes);

		try {
			return toResponse(repository.saveAndFlush(existing));
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(
				HttpStatus.CONFLICT,
				"An organizer profile with contact email '" + email + "' already exists",
				ex
			);
		}
	}

	public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
		OrganizerProfile existing = findEntityOrThrow(id);

		if (request.isNameProvided()) {
			existing.setName(validateRequiredText(request.getName(), "Organization name", MAX_NAME_LENGTH));
		}
		if (request.isEmailProvided()) {
			String email = validateEmail(request.getEmail());
			ensureEmailAvailable(email, existing.getId());
			existing.setEmail(email);
		}
		if (request.isMissionProvided()) {
			existing.setMission(validateRequiredText(request.getMission(), "Mission", MAX_MISSION_LENGTH));
		}
		if (request.isCausesProvided()) {
			existing.setCauses(normalizeTags(request.getCauses(), "causes"));
		}

		try {
			return toResponse(repository.saveAndFlush(existing));
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(
				HttpStatus.CONFLICT,
				"An organizer profile with contact email '" + existing.getEmail() + "' already exists",
				ex
			);
		}
	}

	@Transactional(readOnly = true)
	public List<OrganizerProfileResponse> searchByTag(String tag) {
		if (tag == null || tag.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
		}
		return repository.findDistinctByTag(tag.trim()).stream()
			.map(this::toResponse)
			.toList();
	}

	private OrganizerProfile findEntityOrThrow(Long id) {
		return repository.findById(id)
			.orElseThrow(() -> new ResponseStatusException(
				HttpStatus.NOT_FOUND,
				"Organizer profile not found with id: " + id
			));
	}

	private void ensureEmailAvailable(String email, Long currentId) {
		repository.findByEmailIgnoreCase(email).ifPresent(found -> {
			if (currentId == null || !found.getId().equals(currentId)) {
				throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"An organizer profile with contact email '" + email + "' already exists"
				);
			}
		});
	}

	private String validateRequiredText(String value, String fieldLabel, int maxLength) {
		if (value == null || value.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldLabel + " must not be null or blank");
		}
		String trimmed = value.trim();
		if (trimmed.length() > maxLength) {
			throw new ResponseStatusException(
				HttpStatus.BAD_REQUEST,
				fieldLabel + " must be at most " + maxLength + " characters"
			);
		}
		return trimmed;
	}

	private String validateEmail(String rawEmail) {
		String email = validateRequiredText(rawEmail, "Contact email", MAX_EMAIL_LENGTH);
		if (!EMAIL_PATTERN.matcher(email).matches()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contact email must be a valid email address");
		}
		return email;
	}

	private Set<String> normalizeTags(List<String> rawTags, String fieldName) {
		if (rawTags == null || rawTags.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be null or empty");
		}
		Map<String, String> unique = new LinkedHashMap<>();
		for (String tag : rawTags) {
			if (tag == null || tag.isBlank()) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not contain null or blank tags");
			}
			String trimmed = tag.trim();
			if (trimmed.length() > MAX_TAG_LENGTH) {
				throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"Each tag in " + fieldName + " must be at most " + MAX_TAG_LENGTH + " characters"
				);
			}
			unique.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
		}
		return new LinkedHashSet<>(unique.values());
	}

	private OrganizerProfileResponse toResponse(OrganizerProfile profile) {
		return new OrganizerProfileResponse(
			profile.getId(),
			profile.getName(),
			profile.getEmail(),
			profile.getMission(),
			List.copyOf(profile.getCauses())
		);
	}

}
