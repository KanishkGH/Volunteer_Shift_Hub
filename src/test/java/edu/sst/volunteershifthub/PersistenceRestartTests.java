package edu.sst.volunteershifthub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

class PersistenceRestartTests {

	@TempDir
	Path tempDir;

	@Test
	void recordsSurviveFullApplicationRestart() throws Exception {
		String dbPath = tempDir.resolve("volunteershifthub").toAbsolutePath().toString().replace("\\", "/");
		String jdbcUrl = "jdbc:h2:file:" + dbPath + ";DB_CLOSE_ON_EXIT=FALSE";
		HttpClient client = HttpClient.newHttpClient();

		int ownerId;
		int shiftId;

		// Boot #1: create records and mutate via HTTP
		try (ConfigurableApplicationContext ctx1 = startApp(jdbcUrl)) {
			String baseUrl = "http://127.0.0.1:" + getPort(ctx1);

			HttpResponse<String> profileResp = postJson(client, baseUrl + "/api/profiles", """
				{
				  "name": "River Cleanup Collective",
				  "email": "river-team@example.test",
				  "mission": "Organizes riverside cleanups",
				  "causes": ["environment"]
				}
				""");
			assertEquals(201, profileResp.statusCode());
			ownerId = JsonPath.read(profileResp.body(), "$.id");

			HttpResponse<String> shiftResp = postJson(client, baseUrl + "/api/listings", """
				{
				  "title": "Riverside sorting shift",
				  "description": "Saturday 09:00 at the east entrance",
				  "causeTags": ["cleanup"],
				  "ownerId": %d
				}
				""".formatted(ownerId));
			assertEquals(201, shiftResp.statusCode());
			shiftId = JsonPath.read(shiftResp.body(), "$.id");

			HttpResponse<String> patchResp = patchJson(client, baseUrl + "/api/listings/" + shiftId, """
				{
				  "description": "Saturday 09:00 at the east entrance (gloves provided)"
				}
				""");
			assertEquals(200, patchResp.statusCode());
			assertEquals("Riverside sorting shift", JsonPath.read(patchResp.body(), "$.title"));
		}

		// Boot #2: fresh Spring Boot + Hibernate + Tomcat process/context reading same H2 file
		try (ConfigurableApplicationContext ctx2 = startApp(jdbcUrl)) {
			String baseUrl = "http://127.0.0.1:" + getPort(ctx2);

			HttpResponse<String> profilesResp = get(client, baseUrl + "/api/profiles");
			assertEquals(200, profilesResp.statusCode());
			List<?> profiles = JsonPath.read(profilesResp.body(), "$");
			assertEquals(1, profiles.size());
			assertEquals("River Cleanup Collective", JsonPath.read(profilesResp.body(), "$[0].name"));
			assertEquals("river-team@example.test", JsonPath.read(profilesResp.body(), "$[0].email"));

			HttpResponse<String> listingsResp = get(client, baseUrl + "/api/listings");
			assertEquals(200, listingsResp.statusCode());
			List<?> listings = JsonPath.read(listingsResp.body(), "$");
			assertEquals(1, listings.size());
			assertEquals("Riverside sorting shift", JsonPath.read(listingsResp.body(), "$[0].title"));
			assertEquals(
				"Saturday 09:00 at the east entrance (gloves provided)",
				JsonPath.read(listingsResp.body(), "$[0].description")
			);
			assertEquals(ownerId, (int) JsonPath.read(listingsResp.body(), "$[0].ownerId"));

			HttpResponse<String> tagSearchProfile = get(client, baseUrl + "/api/profiles/search?tag=EnViRoNmEnT");
			assertEquals(200, tagSearchProfile.statusCode());
			assertEquals(1, ((List<?>) JsonPath.read(tagSearchProfile.body(), "$")).size());

			HttpResponse<String> tagSearchShift = get(client, baseUrl + "/api/listings/search?tag=CLEANUP");
			assertEquals(200, tagSearchShift.statusCode());
			assertEquals(1, ((List<?>) JsonPath.read(tagSearchShift.body(), "$")).size());

			HttpResponse<String> byOwner = get(client, baseUrl + "/api/listings/by-owner/" + ownerId);
			assertEquals(200, byOwner.statusCode());
			assertEquals(1, ((List<?>) JsonPath.read(byOwner.body(), "$")).size());
			assertEquals(shiftId, (int) JsonPath.read(byOwner.body(), "$[0].id"));

			// Duplicate email constraint also persists across restart
			HttpResponse<String> dupResp = postJson(client, baseUrl + "/api/profiles", """
				{
				  "name": "Duplicate Org",
				  "email": "RIVER-TEAM@example.test",
				  "mission": "Should conflict",
				  "causes": ["environment"]
				}
				""");
			assertEquals(409, dupResp.statusCode());

			// Unknown owner still returns 404
			HttpResponse<String> unknownOwner = get(client, baseUrl + "/api/listings/by-owner/99999");
			assertEquals(404, unknownOwner.statusCode());

			assertTrue(profilesResp.body().contains("\"causes\""));
			assertTrue(listingsResp.body().contains("\"causeTags\""));
		}
	}

	private ConfigurableApplicationContext startApp(String jdbcUrl) {
		return SpringApplication.run(
			VolunteerShiftHubApplication.class,
			"--server.port=0",
			"--spring.datasource.url=" + jdbcUrl,
			"--spring.jpa.hibernate.ddl-auto=update"
		);
	}

	private int getPort(ConfigurableApplicationContext ctx) {
		return ((WebServerApplicationContext) ctx).getWebServer().getPort();
	}

	private HttpResponse<String> get(HttpClient client, String url) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().build();
		return client.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> postJson(HttpClient client, String url, String json) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(json))
			.build();
		return client.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> patchJson(HttpClient client, String url, String json) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
			.header("Content-Type", "application/json")
			.method("PATCH", HttpRequest.BodyPublishers.ofString(json))
			.build();
		return client.send(request, HttpResponse.BodyHandlers.ofString());
	}

}
