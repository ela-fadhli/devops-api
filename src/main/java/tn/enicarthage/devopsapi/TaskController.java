package tn.enicarthage.devopsapi;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

	private final Map<Long, Task> tasks = new ConcurrentHashMap<>();
	private final AtomicLong nextId = new AtomicLong(1);

	@GetMapping
	public List<Task> list() {
		return tasks.values().stream().sorted(Comparator.comparing(Task::id)).toList();
	}

	@GetMapping("/{id}")
	public Task get(@PathVariable long id) {
		return find(id);
	}

	@PostMapping
	public ResponseEntity<Task> create(@Valid @RequestBody Task body) {
		Task task = new Task(nextId.getAndIncrement(), body.title(), body.done());
		tasks.put(task.id(), task);
		return ResponseEntity.created(URI.create("/api/tasks/" + task.id())).body(task);
	}

	@PutMapping("/{id}")
	public Task update(@PathVariable long id, @Valid @RequestBody Task body) {
		find(id);
		Task task = new Task(id, body.title(), body.done());
		tasks.put(id, task);
		return task;
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable long id) {
		Optional.ofNullable(tasks.remove(id)).orElseThrow(() -> notFound(id));
	}

	/** Deliberate failure, used to demo errors in logs, metrics and traces. */
	@GetMapping("/fail")
	public Task fail() {
		throw new IllegalStateException("Simulated failure");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail invalid(MethodArgumentNotValidException e) {
		ProblemDetail problem = e.getBody();
		problem.setProperty("errors", e.getFieldErrors().stream()
				.map(f -> f.getField() + ": " + f.getDefaultMessage()).toList());
		return problem;
	}

	private Task find(long id) {
		return Optional.ofNullable(tasks.get(id)).orElseThrow(() -> notFound(id));
	}

	private static ResponseStatusException notFound(long id) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "Task " + id + " not found");
	}
}
