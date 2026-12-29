package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.HealthApi;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class HealthController implements HealthApi {

	@Override
	public ResponseEntity<Void> getHealth() {
		return ResponseEntity.ok().build();
	}

}
