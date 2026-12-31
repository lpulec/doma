package cz.pulec.doma.adapters.in.web.security;

import static java.nio.charset.StandardCharsets.UTF_8;

import cz.pulec.doma.adapters.in.web.Problems;
import cz.pulec.doma.adapters.in.web.api.model.ProblemCode;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import tools.jackson.databind.json.JsonMapper;

/** Writes the errors of security filters, which do not go through controllers, in the format of the API contract. */
class ProblemWriter {

	private final JsonMapper jsonMapper;

	ProblemWriter(JsonMapper jsonMapper) {
		this.jsonMapper = Objects.requireNonNull(jsonMapper, "jsonMapper");
	}

	void write(HttpServletResponse response, HttpStatus status, ProblemCode code) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(UTF_8);
		response.getWriter().write(jsonMapper.writeValueAsString(Problems.of(status, code)));
	}

}
