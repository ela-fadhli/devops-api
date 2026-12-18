package tn.enicarthage.devopsapi;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class RequestLoggingTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void successfulRequestIsLoggedAsJsonAtInfo(CapturedOutput output) throws Exception {
		mockMvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"logged\"}"));

		assertThat(output.getOut())
				.contains("\"message\":\"POST /api/tasks 201\"")
				.contains("\"http\":{\"method\":\"POST\",\"path\":\"/api/tasks\",\"status\":201}")
				.contains("\"duration_ms\":")
				.contains("\"service\":{\"name\":\"devops-api\"");
	}

	@Test
	void clientErrorIsLoggedAtWarn(CapturedOutput output) throws Exception {
		mockMvc.perform(get("/api/tasks/777777"));

		assertThat(output.getOut())
				.containsPattern("\"level\":\"WARN\",\"logger\":\"[\\w.]+RequestLoggingFilter\"")
				.contains("\"message\":\"GET /api/tasks/777777 404\"");
	}

	@Test
	void serverErrorIsLoggedAtError(CapturedOutput output) {
		try {
			mockMvc.perform(get("/api/tasks/fail"));
		} catch (Exception expected) {
			// MockMvc rethrows the handler exception; the filter has already logged it
		}

		assertThat(output.getOut())
				.containsPattern("\"level\":\"ERROR\",\"logger\":\"[\\w.]+RequestLoggingFilter\"")
				.contains("\"message\":\"GET /api/tasks/fail 500\"");
	}

	@Test
	void apiResponsesCarrySecurityHeaders() throws Exception {
		mockMvc.perform(get("/api/tasks"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"));
	}

	@Test
	void lineBreaksInThePathCannotForgeLogLines(CapturedOutput output) throws Exception {
		mockMvc.perform(get("/api/tasks/1").with(r -> {
			r.setRequestURI("/api/tasks/1\r\nFA\u2028KE");
			return r;
		}));

		assertThat(output.getOut())
				.contains("\"path\":\"/api/tasks/1FAKE\"")
				.doesNotContain("\\r\\nFAKE");
	}

	@Test
	void requestLogLineCarriesTraceAndSpanIds(CapturedOutput output) throws Exception {
		mockMvc.perform(get("/api/tasks"));

		assertThat(output.getOut())
				.containsPattern("\"message\":\"GET /api/tasks 200\",\"traceId\":\"[0-9a-f]{32}\",\"spanId\":\"[0-9a-f]{16}\"");
	}

	@Test
	void actuatorRequestsAreNotLogged(CapturedOutput output) throws Exception {
		mockMvc.perform(get("/actuator/health"));

		assertThat(output.getOut()).doesNotContain("GET /actuator/health");
	}
}
