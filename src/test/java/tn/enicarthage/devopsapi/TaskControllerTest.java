package tn.enicarthage.devopsapi;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TaskControllerTest {

	@Autowired
	private MockMvc mockMvc;

	private long createTask(String title) throws Exception {
		String body = mockMvc.perform(post("/api/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"" + title + "\"}"))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/tasks/")))
				.andExpect(jsonPath("$.title").value(title))
				.andExpect(jsonPath("$.done").value(false))
				.andReturn().getResponse().getContentAsString();
		return ((Number) JsonPath.read(body, "$.id")).longValue();
	}

	@Test
	void createThenGet() throws Exception {
		long id = createTask("write tests");
		mockMvc.perform(get("/api/tasks/{id}", id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.title").value("write tests"));
	}

	@Test
	void listContainsCreatedTask() throws Exception {
		createTask("listed task");
		mockMvc.perform(get("/api/tasks"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].title", hasItem("listed task")));
	}

	@Test
	void updateReplacesTask() throws Exception {
		long id = createTask("old title");
		mockMvc.perform(put("/api/tasks/{id}", id)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"new title\",\"done\":true}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.title").value("new title"))
				.andExpect(jsonPath("$.done").value(true));
	}

	@Test
	void deleteRemovesTask() throws Exception {
		long id = createTask("to delete");
		mockMvc.perform(delete("/api/tasks/{id}", id)).andExpect(status().isNoContent());
		mockMvc.perform(get("/api/tasks/{id}", id)).andExpect(status().isNotFound());
	}

	@Test
	void blankTitleIsRejected() throws Exception {
		mockMvc.perform(post("/api/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"  \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors[0]").value(org.hamcrest.Matchers.startsWith("title: ")));
	}

	@Test
	void tooLongTitleIsRejected() throws Exception {
		mockMvc.perform(post("/api/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"" + "x".repeat(101) + "\"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void malformedJsonIsRejected() throws Exception {
		mockMvc.perform(post("/api/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{not json"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void unknownIdReturns404ProblemDetail() throws Exception {
		mockMvc.perform(get("/api/tasks/{id}", 999_999))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Task 999999 not found"));
	}

	@Test
	void updateUnknownIdReturns404() throws Exception {
		mockMvc.perform(put("/api/tasks/{id}", 999_999)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"ghost\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void deleteUnknownIdReturns404() throws Exception {
		mockMvc.perform(delete("/api/tasks/{id}", 999_999)).andExpect(status().isNotFound());
	}

	@Test
	void failEndpointThrows() {
		assertThatThrownBy(() -> mockMvc.perform(get("/api/tasks/fail")))
				.hasRootCauseInstanceOf(IllegalStateException.class)
				.hasRootCauseMessage("Simulated failure");
	}
}
