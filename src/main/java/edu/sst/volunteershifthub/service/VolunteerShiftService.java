package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class VolunteerShiftService {

	private static final int MAX_TITLE_LENGTH = 200;
	private static final int MAX_DESCRIPTION_LENGTH = 2000;
	private static final int MAX_TAG_LENGTH = 100;

	private final VolunteerShiftRepository repository;
	private final OrganizerProfileRepository organizerProfileRepository;

	public VolunteerShiftService(
		VolunteerShiftRepository repository,
		OrganizerProfileRepository organizerProfileRepository
	) {
		this.repository = repository;
		this.organizerProfileRepository = organizerProfileRepository;
	}

	public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
		String title = validateRequiredText(request.title(), "Shift title", MAX_TITLE_LENGTH);
		String description = validateRequiredText(request.description(), "Description", MAX_DESCRIPTION_LENGTH);
		Set<String> causeTags = normalizeTags(request.causeTags(), "causeTags");
		OrganizerProfile owner = findOwnerOrThrow(request.ownerId());

		VolunteerShift shift = new VolunteerShift(title, description, causeTags, owner);
		return toResponse(repository.saveAndFlush(shift));
	}

	@Transactional(readOnly = true)
	public List<VolunteerShiftResponse> findAll() {
		return repository.findAll().stream()
			.map(this::toResponse)
			.toList();
	}

	@Transactional(readOnly = true)
	public VolunteerShiftResponse findById(Long id) {
		return toResponse(findEntityOrThrow(id));
	}

	public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
		VolunteerShift existing = findEntityOrThrow(id);

		String title = validateRequiredText(request.title(), "Shift title", MAX_TITLE_LENGTH);
		String description = validateRequiredText(request.description(), "Description", MAX_DESCRIPTION_LENGTH);
		Set<String> causeTags = normalizeTags(request.causeTags(), "causeTags");
		OrganizerProfile owner = findOwnerOrThrow(request.ownerId());

		existing.setTitle(title);
		existing.setDescription(description);
		existing.setCauseTags(causeTags);
		existing.setOwner(owner);

		return toResponse(repository.saveAndFlush(existing));
	}

	public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
		VolunteerShift existing = findEntityOrThrow(id);

		if (request.isTitleProvided()) {
			existing.setTitle(validateRequiredText(request.getTitle(), "Shift title", MAX_TITLE_LENGTH));
		}
		if (request.isDescriptionProvided()) {
			existing.setDescription(validateRequiredText(request.getDescription(), "Description", MAX_DESCRIPTION_LENGTH));
		}
		if (request.isCauseTagsProvided()) {
			existing.setCauseTags(normalizeTags(request.getCauseTags(), "causeTags"));
		}
		if (request.isOwnerIdProvided()) {
			existing.setOwner(findOwnerOrThrow(request.getOwnerId()));
		}

		return toResponse(repository.saveAndFlush(existing));
	}

	@Transactional(readOnly = true)
	public List<VolunteerShiftResponse> searchByTag(String tag) {
		if (tag == null || tag.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
		}
		return repository.findDistinctByTag(tag.trim()).stream()
			.map(this::toResponse)
			.toList();
	}

	@Transactional(readOnly = true)
	public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
		if (ownerId == null || ownerId <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID must be a positive number");
		}
		if (!organizerProfileRepository.existsById(ownerId)) {
			throw new ResponseStatusException(
				HttpStatus.NOT_FOUND,
				"Organizer profile not found with id: " + ownerId
			);
		}
		return repository.findByOwner_Id(ownerId).stream()
			.map(this::toResponse)
			.toList();
	}

	private VolunteerShift findEntityOrThrow(Long id) {
		return repository.findById(id)
			.orElseThrow(() -> new ResponseStatusException(
				HttpStatus.NOT_FOUND,
				"Volunteer shift not found with id: " + id
			));
	}

	private OrganizerProfile findOwnerOrThrow(Long ownerId) {
		if (ownerId == null || ownerId <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID must be a positive number");
		}
		return organizerProfileRepository.findById(ownerId)
			.orElseThrow(() -> new ResponseStatusException(
				HttpStatus.NOT_FOUND,
				"Organizer profile not found with id: " + ownerId
			));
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

	private VolunteerShiftResponse toResponse(VolunteerShift shift) {
		return new VolunteerShiftResponse(
			shift.getId(),
			shift.getTitle(),
			shift.getDescription(),
			List.copyOf(shift.getCauseTags()),
			shift.getOwner().getId()
		);
	}

}
