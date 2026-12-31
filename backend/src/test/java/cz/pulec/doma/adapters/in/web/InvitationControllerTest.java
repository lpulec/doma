package cz.pulec.doma.adapters.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import cz.pulec.doma.adapters.in.web.mapper.CurrentUserMapperImpl;
import cz.pulec.doma.application.ports.in.AcceptInvitationUseCase;
import cz.pulec.doma.application.ports.in.DeclineInvitationUseCase;
import cz.pulec.doma.domain.model.AlreadyInHouseholdException;
import cz.pulec.doma.domain.model.InvitationNotFoundException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(InvitationController.class)
@Import(CurrentUserMapperImpl.class)
class InvitationControllerTest {

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private AcceptInvitationUseCase acceptInvitation;

	@MockitoBean
	private DeclineInvitationUseCase declineInvitation;

	@Test
	@DisplayName("The one where Jana already has a household and accepting an invitation is a conflict.")
	void acceptingWithHouseholdIsConflict() {
		var janaId = UUID.randomUUID();
		var invitationId = UUID.randomUUID();
		given(acceptInvitation.acceptInvitation(janaId, invitationId)).willThrow(new AlreadyInHouseholdException());

		var response = answer(janaId, invitationId, "accept");

		assertThat(response).hasStatus(HttpStatus.CONFLICT);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"title":"Conflict","status":409,"code":"ALREADY_IN_HOUSEHOLD"}""");
	}

	@Test
	@DisplayName("The one where someone accepts an invitation that is not theirs and finds no such invitation.")
	void foreignInvitationLooksLikeMissingOne() {
		var strangerId = UUID.randomUUID();
		var invitationId = UUID.randomUUID();
		given(acceptInvitation.acceptInvitation(strangerId, invitationId)).willThrow(new InvitationNotFoundException());

		var response = answer(strangerId, invitationId, "accept");

		assertThat(response).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"title":"Not Found","status":404,"code":"NOT_FOUND"}""");
	}

	@Test
	@DisplayName("The one where Jana declines the invitation and gets an empty response.")
	void declinedInvitationHasNoContent() {
		var janaId = UUID.randomUUID();
		var invitationId = UUID.randomUUID();

		var response = answer(janaId, invitationId, "decline");

		assertThat(response).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(response).body().isEmpty();
		verify(declineInvitation).declineInvitation(janaId, invitationId);
	}

	private MvcTestResult answer(UUID userId, UUID invitationId, String answer) {
		return mvc.post().uri("/api/invitations/{invitationId}/{answer}", invitationId, answer)
				.with(authentication(UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of())))
				.with(csrf())
				.exchange();
	}

}
