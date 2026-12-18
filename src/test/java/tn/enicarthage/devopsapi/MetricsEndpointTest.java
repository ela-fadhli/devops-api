package tn.enicarthage.devopsapi;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMetrics
class MetricsEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void prometheusEndpointExposesRequestMetrics() throws Exception {
		mockMvc.perform(get("/api/tasks")).andExpect(status().isOk());
		mockMvc.perform(get("/api/tasks/424242")).andExpect(status().isNotFound());

		mockMvc.perform(get("/actuator/prometheus"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("http_server_requests_seconds_count{"),
						containsString("http_server_requests_seconds_bucket{"),
						containsString("application=\"devops-api\""),
						containsString("uri=\"/api/tasks\""),
						containsString("uri=\"/api/tasks/{id}\""),
						containsString("status=\"404\""),
						containsString("jvm_memory_used_bytes"))));
	}

	@Test
	void metricsEndpointListsHttpServerRequests() throws Exception {
		mockMvc.perform(get("/api/tasks")).andExpect(status().isOk());
		mockMvc.perform(get("/actuator/metrics/http.server.requests"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("\"COUNT\"")));
	}
}
