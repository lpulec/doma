package cz.pulec.doma.adapters.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import cz.pulec.doma.adapters.in.web.mapper.CurrentUserMapperImpl;
import cz.pulec.doma.adapters.in.web.security.SignInMethods;
import cz.pulec.doma.application.ports.in.GetCurrentUserUseCase;
import cz.pulec.doma.domain.model.CurrentUser;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Invitation;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(CurrentUserController.class)
@Import(CurrentUserMapperImpl.class)
class CurrentUserControllerTest {

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private GetCurrentUserUseCase getCurrentUser;

	@MockitoBean
	private SignInMethods signInMethods;

	@Test
	@DisplayName("The one where Jana opens the application and sees her pending invitation to Novákovi.")
	void currentUserSeesPendingInvitations() {
		var jana = new UserAccount(UUID.randomUUID(), "jana@example.com", "google-jana");
		var invitation = new Invitation(UUID.randomUUID(), UUID.randomUUID(), "Novákovi");
		given(getCurrentUser.getCurrentUser(jana.id()))
				.willReturn(Optional.of(new CurrentUser(jana, Optional.empty(), List.of(invitation))));

		var response = getCurrentUser(jana.id());

		assertThat(response).hasStatus(HttpStatus.OK);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"email":"jana@example.com","memberships":[],
				"invitations":[{"id":"%s","householdId":"%s","householdName":"Novákovi"}]}"""
				.formatted(invitation.id(), invitation.householdId()));
	}

	@Test
	@DisplayName("The one where Petra opens the application and sees her membership in Novákovi.")
	void currentUserSeesMembership() {
		var petra = new UserAccount(UUID.randomUUID(), "petra@example.com", "google-petra");
		var novakovi = Household.found("Novákovi", petra, "Petra");
		var founder = novakovi.members().getFirst();
		var membership = new Membership(novakovi.id(), "Novákovi", founder);
		given(getCurrentUser.getCurrentUser(petra.id()))
				.willReturn(Optional.of(new CurrentUser(petra, Optional.of(membership), List.of())));

		var response = getCurrentUser(petra.id());

		assertThat(response).hasStatus(HttpStatus.OK);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"email":"petra@example.com","invitations":[],
				"memberships":[{"householdId":"%s","householdName":"Novákovi","member":{"id":"%s","name":"Petra",
				"type":"ADULT","role":"ADMIN","access":"ACCEPTED","email":"petra@example.com"}}]}"""
				.formatted(novakovi.id(), founder.id()));
	}

	private MvcTestResult getCurrentUser(UUID userId) {
		return mvc.get().uri("/api/me")
				.with(authentication(UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of())))
				.exchange();
	}

}
