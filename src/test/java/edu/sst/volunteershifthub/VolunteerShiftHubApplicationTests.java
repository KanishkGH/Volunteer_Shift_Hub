package edu.sst.volunteershifthub;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class VolunteerShiftHubApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private VolunteerShiftRepository shiftRepository;

	@Autowired
	private OrganizerProfileRepository profileRepository;

	@BeforeEach
	void setUp() {
		shiftRepository.deleteAll();
		profileRepository.deleteAll();
	}

	@Test
	void sampleWalkthroughEndToEnd() throws Exception {
		// Empty lists return []
		mockMvc.perform(get("/api/profiles"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(0)));

		mockMvc.perform(get("/api/listings"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(0)));

		// Create River Cleanup Collective
		Long ownerId = createProfile("""
			{
			  "name": "River Cleanup Collective",
			  "email": "river-team@example.test",
			  "mission": "Organizes riverside cleanups",
			  "causes": ["environment"]
			}
			""");

		// Create Riverside sorting shift under that profile
		Long shiftId = createShift("""
			{
			  "title": "Riverside sorting shift",
			  "description": "Saturday 09:00 at the east entrance",
			  "causeTags": ["cleanup"],
			  "ownerId": %d
			}
			""".formatted(ownerId));

		// Retrieve both by ID
		mockMvc.perform(get("/api/profiles/{id}", ownerId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id", is(ownerId.intValue())))
			.andExpect(jsonPath("$.name", is("River Cleanup Collective")))
			.andExpect(jsonPath("$.email", is("river-team@example.test")))
			.andExpect(jsonPath("$.mission", is("Organizes riverside cleanups")))
			.andExpect(jsonPath("$.causes", containsInAnyOrder("environment")));

		mockMvc.perform(get("/api/listings/{id}", shiftId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id", is(shiftId.intValue())))
			.andExpect(jsonPath("$.title", is("Riverside sorting shift")))
			.andExpect(jsonPath("$.description", is("Saturday 09:00 at the east entrance")))
			.andExpect(jsonPath("$.causeTags", containsInAnyOrder("cleanup")))
			.andExpect(jsonPath("$.ownerId", is(ownerId.intValue())));

		// Search both by tag (mixed-case, exact match)
		mockMvc.perform(get("/api/profiles/search").param("tag", "EnViRoNmEnT"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].id", is(ownerId.intValue())));

		mockMvc.perform(get("/api/listings/search").param("tag", "CLEANUP"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].id", is(shiftId.intValue())));

		// Partial tag does not match
		mockMvc.perform(get("/api/profiles/search").param("tag", "environ"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(0)));

		mockMvc.perform(get("/api/listings/search").param("tag", "clean"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(0)));

		// Retrieve listing through its owner
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].id", is(shiftId.intValue())));
	}

	@Test
	void profileReplacePatchAndExplicitNullHandling() throws Exception {
		Long id = createProfile("""
			{
			  "name": "River Cleanup Collective",
			  "email": "river-team@example.test",
			  "mission": "Organizes riverside cleanups",
			  "causes": ["environment", "community"]
			}
			""");

		// PUT replaces full editable state while keeping same ID and own email (case change allowed)
		mockMvc.perform(put("/api/profiles/{id}", id)
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "name": "River Cleanup Network",
					  "email": "RIVER-TEAM@example.test",
					  "mission": "Expanded riverside cleanups",
					  "causes": ["waterways"]
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id", is(id.intValue())))
			.andExpect(jsonPath("$.name", is("River Cleanup Network")))
			.andExpect(jsonPath("$.email", is("RIVER-TEAM@example.test")))
			.andExpect(jsonPath("$.mission", is("Expanded riverside cleanups")))
			.andExpect(jsonPath("$.causes", containsInAnyOrder("waterways")));

		// PATCH one field preserves all others
		mockMvc.perform(patch("/api/profiles/{id}", id)
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "mission": "Updated mission only"
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id", is(id.intValue())))
			.andExpect(jsonPath("$.name", is("River Cleanup Network")))
			.andExpect(jsonPath("$.email", is("RIVER-TEAM@example.test")))
			.andExpect(jsonPath("$.mission", is("Updated mission only")))
			.andExpect(jsonPath("$.causes", containsInAnyOrder("waterways")));

		// Explicit null on PATCH is rejected with 400
		mockMvc.perform(patch("/api/profiles/{id}", id)
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "mission": null
					}
					"""))
			.andExpect(status().isBadRequest());

		mockMvc.perform(patch("/api/profiles/{id}", id)
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "causes": null
					}
					"""))
			.andExpect(status().isBadRequest());

		// Empty PATCH object preserves existing record
		mockMvc.perform(patch("/api/profiles/{id}", id)
				.contentType(APPLICATION_JSON)
				.content("{}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.mission", is("Updated mission only")));
	}

	@Test
	void shiftReplacePatchAndExplicitNullHandling() throws Exception {
		Long ownerOne = createProfile("""
			{
			  "name": "River Cleanup Collective",
			  "email": "river-team@example.test",
			  "mission": "Organizes riverside cleanups",
			  "causes": ["environment"]
			}
			""");
		Long ownerTwo = createProfile("""
			{
			  "name": "Park Friends Group",
			  "email": "parks@example.test",
			  "mission": "Maintains local parks",
			  "causes": ["parks"]
			}
			""");

		Long shiftId = createShift("""
			{
			  "title": "Riverside sorting shift",
			  "description": "Saturday 09:00 at the east entrance",
			  "causeTags": ["cleanup", "environment"],
			  "ownerId": %d
			}
			""".formatted(ownerOne));

		// PUT replaces full editable state and reassigns owner
		mockMvc.perform(put("/api/listings/{id}", shiftId)
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "title": "Park planting shift",
					  "description": "Sunday 10:00 at the north gate",
					  "causeTags": ["planting"],
					  "ownerId": %d
					}
					""".formatted(ownerTwo)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id", is(shiftId.intValue())))
			.andExpect(jsonPath("$.title", is("Park planting shift")))
			.andExpect(jsonPath("$.description", is("Sunday 10:00 at the north gate")))
			.andExpect(jsonPath("$.causeTags", containsInAnyOrder("planting")))
			.andExpect(jsonPath("$.ownerId", is(ownerTwo.intValue())));

		// PATCH updates only title and preserves the rest
		mockMvc.perform(patch("/api/listings/{id}", shiftId)
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "title": "Morning park planting shift"
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title", is("Morning park planting shift")))
			.andExpect(jsonPath("$.description", is("Sunday 10:00 at the north gate")))
			.andExpect(jsonPath("$.causeTags", containsInAnyOrder("planting")))
			.andExpect(jsonPath("$.ownerId", is(ownerTwo.intValue())));

		// Explicit null on PATCH returns 400
		mockMvc.perform(patch("/api/listings/{id}", shiftId)
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "ownerId": null
					}
					"""))
			.andExpect(status().isBadRequest());

		// Existing owner with no shifts returns []
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerOne))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void duplicateEmailAndMissingRecordsAndInvalidInputs() throws Exception {
		Long ownerOne = createProfile("""
			{
			  "name": "River Cleanup Collective",
			  "email": "river-team@example.test",
			  "mission": "Organizes riverside cleanups",
			  "causes": ["environment"]
			}
			""");
		Long ownerTwo = createProfile("""
			{
			  "name": "Harbor Crew",
			  "email": "harbor@example.test",
			  "mission": "Harbor restoration",
			  "causes": ["cleanup"]
			}
			""");

		// Duplicate email (case-insensitive) on POST -> 409
		mockMvc.perform(post("/api/profiles")
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "name": "Duplicate Org",
					  "email": "RIVER-TEAM@example.test",
					  "mission": "Duplicate email check",
					  "causes": ["environment"]
					}
					"""))
			.andExpect(status().isConflict());

		// Duplicate email on PUT -> 409
		mockMvc.perform(put("/api/profiles/{id}", ownerTwo)
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "name": "Harbor Crew",
					  "email": "river-team@example.test",
					  "mission": "Harbor restoration",
					  "causes": ["cleanup"]
					}
					"""))
			.andExpect(status().isConflict());

		// Duplicate email on PATCH -> 409
		mockMvc.perform(patch("/api/profiles/{id}", ownerTwo)
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "email": "RIVER-TEAM@example.test"
					}
					"""))
			.andExpect(status().isConflict());

		// Missing profile & shift -> 404
		mockMvc.perform(get("/api/profiles/{id}", 99999)).andExpect(status().isNotFound());
		mockMvc.perform(get("/api/listings/{id}", 99999)).andExpect(status().isNotFound());
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 99999)).andExpect(status().isNotFound());

		// Creating listing for unknown owner -> 404
		mockMvc.perform(post("/api/listings")
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "title": "Orphan shift",
					  "description": "No owner exists",
					  "causeTags": ["cleanup"],
					  "ownerId": 99999
					}
					"""))
			.andExpect(status().isNotFound());

		// Invalid inputs -> 400
		mockMvc.perform(post("/api/profiles")
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "name": "",
					  "email": "not-an-email",
					  "mission": "Valid mission",
					  "causes": []
					}
					"""))
			.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/profiles")
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "name": "Dotless Email Org",
					  "email": "user@domain",
					  "mission": "Checks email format",
					  "causes": ["environment"]
					}
					"""))
			.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/listings")
				.contentType(APPLICATION_JSON)
				.content("""
					{
					  "title": "Bad tag shift",
					  "description": "Contains blank tag",
					  "causeTags": ["   "],
					  "ownerId": %d
					}
					""".formatted(ownerOne)))
			.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
			.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/listings/search"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void tagSearchReturnsDistinctRecordsEvenWithMixedCaseDuplicateTags() throws Exception {
		// Seed directly via repository with mixed-case duplicate tags to verify JPQL DISTINCT
		OrganizerProfile profile = profileRepository.saveAndFlush(new OrganizerProfile(
			"City Care",
			"city-care@example.test",
			"Urban volunteering",
			Set.of("Environment", "environment")
		));

		mockMvc.perform(get("/api/profiles/search").param("tag", "ENVIRONMENT"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].id", is(profile.getId().intValue())));
	}

	private Long createProfile(String json) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/profiles")
				.contentType(APPLICATION_JSON)
				.content(json))
			.andExpect(status().isCreated())
			.andReturn();
		Integer id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
		return id.longValue();
	}

	private Long createShift(String json) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/listings")
				.contentType(APPLICATION_JSON)
				.content(json))
			.andExpect(status().isCreated())
			.andReturn();
		Integer id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
		return id.longValue();
	}

}
