package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.model.ProblemCode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Creates errors in the format of the API contract. */
public final class Problems {

	private Problems() {
	}

	public static ProblemDetail of(HttpStatus status, ProblemCode code) {
		var problem = ProblemDetail.forStatus(status);
		problem.setProperty("code", code);
		return problem;
	}

}
