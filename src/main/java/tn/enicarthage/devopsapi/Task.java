package tn.enicarthage.devopsapi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Task(Long id, @NotBlank @Size(max = 100) String title, boolean done) {

	Task withId(Long newId) {
		return new Task(newId, title, done);
	}
}
