package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.service.VolunteerShiftService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/listings")
public class VolunteerShiftController {

	private final VolunteerShiftService service;

	public VolunteerShiftController(VolunteerShiftService service) {
		this.service = service;
	}

	@PostMapping
	public ResponseEntity<VolunteerShiftResponse> create(@Valid @RequestBody VolunteerShiftCreateRequest request) {
		VolunteerShiftResponse created = service.create(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@GetMapping
	public List<VolunteerShiftResponse> findAll() {
		return service.findAll();
	}

	@GetMapping("/{id}")
	public VolunteerShiftResponse findById(@PathVariable Long id) {
		return service.findById(id);
	}

	@PutMapping("/{id}")
	public VolunteerShiftResponse replace(
		@PathVariable Long id,
		@Valid @RequestBody VolunteerShiftReplaceRequest request
	) {
		return service.replace(id, request);
	}

	@PatchMapping("/{id}")
	public VolunteerShiftResponse patch(
		@PathVariable Long id,
		@RequestBody VolunteerShiftPatchRequest request
	) {
		return service.patch(id, request);
	}

	@GetMapping("/search")
	public List<VolunteerShiftResponse> searchByTag(@RequestParam String tag) {
		return service.searchByTag(tag);
	}

	@GetMapping("/by-owner/{ownerId}")
	public List<VolunteerShiftResponse> findByOwnerId(@PathVariable Long ownerId) {
		return service.findByOwnerId(ownerId);
	}

}
