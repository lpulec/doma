package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.CurrentUserApi;
import cz.pulec.doma.adapters.in.web.api.model.AuthMethods;
import cz.pulec.doma.adapters.in.web.api.model.CurrentUser;
import cz.pulec.doma.adapters.in.web.mapper.CurrentUserMapper;
import cz.pulec.doma.adapters.in.web.security.SignInMethods;
import cz.pulec.doma.adapters.in.web.security.SignedInUser;
import cz.pulec.doma.application.ports.in.GetCurrentUserUseCase;
import cz.pulec.doma.domain.model.AccountNotFoundException;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class CurrentUserController implements CurrentUserApi {

	private final GetCurrentUserUseCase getCurrentUser;
	private final CurrentUserMapper mapper;
	private final SignInMethods signInMethods;

	CurrentUserController(GetCurrentUserUseCase getCurrentUser, CurrentUserMapper mapper,
			SignInMethods signInMethods) {
		this.getCurrentUser = Objects.requireNonNull(getCurrentUser, "getCurrentUser");
		this.mapper = Objects.requireNonNull(mapper, "mapper");
		this.signInMethods = Objects.requireNonNull(signInMethods, "signInMethods");
	}

	@Override
	public ResponseEntity<AuthMethods> getAuthMethods() {
		return ResponseEntity.ok(new AuthMethods(signInMethods.available()));
	}

	@Override
	public ResponseEntity<CurrentUser> getCurrentUser() {
		return getCurrentUser.getCurrentUser(SignedInUser.id())
				.map(mapper::toCurrentUser)
				.map(ResponseEntity::ok)
				.orElseThrow(AccountNotFoundException::new);
	}

}
