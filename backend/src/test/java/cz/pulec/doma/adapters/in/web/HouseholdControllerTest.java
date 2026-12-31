package cz.pulec.doma.adapters.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import cz.pulec.doma.adapters.in.web.mapper.HouseholdWebMapperImpl;
import cz.pulec.doma.application.ports.in.AddMemberUseCase;
import cz.pulec.doma.application.ports.in.CreateHouseholdUseCase;
import cz.pulec.doma.application.ports.in.GetHouseholdUseCase;
import cz.pulec.doma.application.ports.in.RemoveMemberUseCase;
import cz.pulec.doma.application.ports.in.UpdateMemberUseCase;
import cz.pulec.doma.domain.model.AccountNotFoundException;
import cz.pulec.doma.domain.model.AdministratorRequiredException;
import cz.pulec.doma.domain.model.ChildCannotBeAdministratorException;
import cz.pulec.doma.domain.model.EmailAlreadyUsedException;
import cz.pulec.doma.domain.model.EmailRequiredException;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.HouseholdNotFoundException;
import cz.pulec.doma.domain.model.LastAdministratorException;
import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.MemberDetails;
import cz.pulec.doma.domain.model.MemberNotFoundException;
import cz.pulec.doma.domain.model.MemberRole;
import cz.pulec.doma.domain.model.MemberType;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(HouseholdController.class)
@Import(HouseholdWebMapperImpl.class)
class HouseholdControllerTest {

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private CreateHouseholdUseCase createHousehold;

	@MockitoBean
	private GetHouseholdUseCase getHousehold;

	@MockitoBean
	private AddMemberUseCase addMember;

	@MockitoBean
	private RemoveMemberUseCase removeMember;

	@MockitoBean
	private UpdateMemberUseCase updateMember;

	@Test
	@DisplayName("The one where Petra creates a household and gets it back with herself as the administrator.")
	void createdHouseholdIsReturned() {
		var petra = new UserAccount(UUID.randomUUID(), "petra@example.com", "google-petra");
		var household = Household.found("Novákovi", petra, "Petra");
		given(createHousehold.createHousehold(petra.id(), "Novákovi", "Petra")).willReturn(household);

		var response = post(petra.id(), "/api/households", """
				{"name":"Novákovi","founderName":"Petra"}""");

		assertThat(response).hasStatus(HttpStatus.CREATED);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"id":"%s","name":"Novákovi","members":[{"id":"%s","name":"Petra","type":"ADULT","role":"ADMIN",
				"access":"ACCEPTED","email":"petra@example.com"}]}"""
				.formatted(household.id(), household.members().getFirst().id()));
	}

	@Test
	@DisplayName("The one where Petra's account no longer exists and creating a household requires a new sign-in.")
	void deletedAccountIsUnauthenticated() {
		given(createHousehold.createHousehold(any(), any(), any())).willThrow(new AccountNotFoundException());

		var response = post(UUID.randomUUID(), "/api/households", """
				{"name":"Novákovi","founderName":"Petra"}""");

		assertThat(response).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"title":"Unauthorized","status":401,"code":"UNAUTHENTICATED"}""");
	}

	@Test
	@DisplayName("The one where Petra opens her household and sees it with its members.")
	void householdIsReturnedWithMembers() {
		var petra = new UserAccount(UUID.randomUUID(), "petra@example.com", "google-petra");
		var tomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com");
		var household = Household.found("Novákovi", petra, "Petra").add(tomas);
		given(getHousehold.getHousehold(petra.id(), household.id())).willReturn(household);

		var response = mvc.get().uri("/api/households/{householdId}", household.id())
				.with(authentication(UsernamePasswordAuthenticationToken.authenticated(petra.id(), null, List.of())))
				.exchange();

		assertThat(response).hasStatus(HttpStatus.OK);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"id":"%s","name":"Novákovi","members":[
				{"id":"%s","name":"Petra","type":"ADULT","role":"ADMIN","access":"ACCEPTED",
				"email":"petra@example.com"},
				{"id":"%s","name":"Tomáš","type":"ADULT","role":"MEMBER","access":"INVITED",
				"email":"tomas@example.com"}]}"""
				.formatted(household.id(), household.members().getFirst().id(), tomas.id()));
	}

	@Test
	@DisplayName("The one where Petra adds Tomáš and gets him back as an invited member.")
	void addedMemberIsReturned() {
		var petraId = UUID.randomUUID();
		var householdId = UUID.randomUUID();
		var tomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com");
		given(addMember.addMember(petraId, householdId,
				new MemberDetails("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@example.com")))
				.willReturn(tomas);

		var response = post(petraId, "/api/households/" + householdId + "/members", """
				{"name":"Tomáš","type":"ADULT","role":"MEMBER","email":"tomas@example.com"}""");

		assertThat(response).hasStatus(HttpStatus.CREATED);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"id":"%s","name":"Tomáš","type":"ADULT","role":"MEMBER","access":"INVITED",
				"email":"tomas@example.com"}""".formatted(tomas.id()));
	}

	@Test
	@DisplayName("The one where someone without access to the household adds a member and finds no such household.")
	void missingAccessLooksLikeMissingHousehold() {
		given(addMember.addMember(any(), any(), any()))
				.willThrow(new HouseholdNotFoundException());

		var response = post(UUID.randomUUID(), "/api/households/" + UUID.randomUUID() + "/members", """
				{"name":"Tomáš","type":"ADULT","role":"MEMBER","email":"tomas@example.com"}""");

		assertThat(response).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"title":"Not Found","status":404,"code":"NOT_FOUND"}""");
	}

	@Test
	@DisplayName("The one where Tomáš is not an administrator, adds a member and is refused.")
	void memberWhoIsNotAdministratorIsForbidden() {
		given(addMember.addMember(any(), any(), any()))
				.willThrow(new AdministratorRequiredException());

		var response = post(UUID.randomUUID(), "/api/households/" + UUID.randomUUID() + "/members", """
				{"name":"Jana","type":"ADULT","role":"MEMBER","email":"jana@example.com"}""");

		assertThat(response).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"title":"Forbidden","status":403,"code":"FORBIDDEN"}""");
	}

	@ParameterizedTest(name = "name \"{0}\"")
	@ValueSource(strings = { "", "   " })
	@DisplayName("The one where Petra creates a household with a blank name and learns that the name is required.")
	void blankHouseholdNameIsRequired(String name) {
		var response = post(UUID.randomUUID(), "/api/households", """
				{"name":"%s","founderName":"Petra"}""".formatted(name));

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"title":"Bad Request","status":400,"code":"VALIDATION_FAILED",
				"errors":[{"field":"name","code":"REQUIRED"}]}""");
	}

	@Test
	@DisplayName("The one where Petra names a household with 101 characters and learns that the name is too long.")
	void householdNameOver100CharactersIsTooLong() {
		var response = post(UUID.randomUUID(), "/api/households", """
				{"name":"%s","founderName":"Petra"}""".formatted("a".repeat(101)));

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[{"field":"name","code":"TOO_LONG"}]}""");
	}

	@Test
	@DisplayName("The one where Petra leaves her own name blank and learns that the name is required.")
	void blankFounderNameIsRequired() {
		var response = post(UUID.randomUUID(), "/api/households", """
				{"name":"Novákovi","founderName":"   "}""");

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[{"field":"founderName","code":"REQUIRED"}]}""");
	}

	@Test
	@DisplayName("The one where Petra adds a member with a blank name and learns that the name is required.")
	void blankMemberNameIsRequired() {
		var response = post(UUID.randomUUID(), "/api/households/" + UUID.randomUUID() + "/members", """
				{"name":"   ","type":"ADULT","role":"MEMBER","email":"tomas@example.com"}""");

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[{"field":"name","code":"REQUIRED"}]}""");
	}

	@Test
	@DisplayName("The one where Petra adds Tomáš with the e-mail tomas and learns that the e-mail is invalid.")
	void malformedEmailIsInvalid() {
		var response = post(UUID.randomUUID(), "/api/households/" + UUID.randomUUID() + "/members", """
				{"name":"Tomáš","type":"ADULT","role":"MEMBER","email":"tomas"}""");

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[{"field":"email","code":"INVALID_EMAIL"}]}""");
	}

	@Test
	@DisplayName("The one where Petra adds an adult without an e-mail and learns that the e-mail is required.")
	void missingEmailOfAdultIsRequired() {
		given(addMember.addMember(any(), any(), any()))
				.willThrow(new EmailRequiredException());

		var response = post(UUID.randomUUID(), "/api/households/" + UUID.randomUUID() + "/members", """
				{"name":"Tomáš","type":"ADULT","role":"MEMBER"}""");

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[{"field":"email","code":"REQUIRED"}]}""");
	}

	@Test
	@DisplayName("The one where Petra removes Tomáš and gets an empty response.")
	void removedMemberGivesEmptyResponse() {
		var petraId = UUID.randomUUID();
		var householdId = UUID.randomUUID();
		var tomasEntryId = UUID.randomUUID();

		var response = delete(petraId, "/api/households/" + householdId + "/members/" + tomasEntryId);

		assertThat(response).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(response).body().isEmpty();
		verify(removeMember).removeMember(petraId, householdId, tomasEntryId);
	}

	@Test
	@DisplayName("The one where Petra removes a member who is not in her household and does not find them.")
	void unknownMemberIsNotFound() {
		willThrow(new MemberNotFoundException()).given(removeMember).removeMember(any(), any(), any());

		var response = delete(UUID.randomUUID(),
				"/api/households/" + UUID.randomUUID() + "/members/" + UUID.randomUUID());

		assertThat(response).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"title":"Not Found","status":404,"code":"NOT_FOUND"}""");
	}

	@Test
	@DisplayName("The one where Petra is the last administrator and learns that she cannot be removed.")
	void removingLastAdministratorIsConflict() {
		willThrow(new LastAdministratorException()).given(removeMember).removeMember(any(), any(), any());

		var response = delete(UUID.randomUUID(),
				"/api/households/" + UUID.randomUUID() + "/members/" + UUID.randomUUID());

		assertThat(response).hasStatus(HttpStatus.CONFLICT);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"title":"Conflict","status":409,"code":"LAST_ADMIN"}""");
	}

	@Test
	@DisplayName("The one where Petra changes Tomáš's e-mail and gets him back as an invited member.")
	void updatedMemberIsReturned() {
		var petraId = UUID.randomUUID();
		var householdId = UUID.randomUUID();
		var tomas = Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@new.cz");
		given(updateMember.updateMember(petraId, householdId, tomas.id(),
				new MemberDetails("Tomáš", MemberType.ADULT, MemberRole.MEMBER, "tomas@new.cz")))
				.willReturn(tomas);

		var response = send(mvc.put(), petraId, "/api/households/" + householdId + "/members/" + tomas.id(), """
				{"name":"Tomáš","type":"ADULT","role":"MEMBER","email":"tomas@new.cz"}""");

		assertThat(response).hasStatus(HttpStatus.OK);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"id":"%s","name":"Tomáš","type":"ADULT","role":"MEMBER","access":"INVITED","email":"tomas@new.cz"}"""
				.formatted(tomas.id()));
	}

	@Test
	@DisplayName("The one where Petra adds Tomáš with an e-mail already used in the household and gets a 409.")
	void usedEmailReturnsConflict() {
		given(addMember.addMember(any(), any(), any())).willThrow(new EmailAlreadyUsedException());

		var response = post(UUID.randomUUID(), "/api/households/" + UUID.randomUUID() + "/members", """
				{"name":"Tomáš","type":"ADULT","role":"MEMBER","email":"jana@example.com"}""");

		assertThat(response).hasStatus(HttpStatus.CONFLICT);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"title":"Conflict","status":409,"code":"EMAIL_ALREADY_USED"}""");
	}

	@Test
	@DisplayName("The one where Petra adds a child without an e-mail and gets the child back with no access.")
	void addedChildWithoutEmailIsReturned() {
		var petraId = UUID.randomUUID();
		var householdId = UUID.randomUUID();
		var alex = Member.added("Alex", MemberType.CHILD, MemberRole.MEMBER, null);
		given(addMember.addMember(petraId, householdId,
				new MemberDetails("Alex", MemberType.CHILD, MemberRole.MEMBER, null))).willReturn(alex);

		var response = post(petraId, "/api/households/" + householdId + "/members", """
				{"name":"Alex","type":"CHILD","role":"MEMBER"}""");

		assertThat(response).hasStatus(HttpStatus.CREATED);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"id":"%s","name":"Alex","type":"CHILD","role":"MEMBER","access":"NONE"}""".formatted(alex.id()));
	}

	@Test
	@DisplayName("The one where Petra adds a child as an administrator and gets a 400 for the role.")
	void childAdministratorReturnsInvalidRole() {
		given(addMember.addMember(any(), any(), any())).willThrow(new ChildCannotBeAdministratorException());

		var response = post(UUID.randomUUID(), "/api/households/" + UUID.randomUUID() + "/members", """
				{"name":"Alex","type":"CHILD","role":"ADMIN"}""");

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isLenientlyEqualTo("""
				{"title":"Bad Request","status":400,"code":"VALIDATION_FAILED",
				"errors":[{"field":"role","code":"CHILD_CANNOT_BE_ADMIN"}]}""");
	}

	private MvcTestResult delete(UUID userId, String path) {
		return mvc.delete().uri(path)
				.with(authentication(UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of())))
				.with(csrf())
				.exchange();
	}

	private MvcTestResult post(UUID userId, String path, String json) {
		return send(mvc.post(), userId, path, json);
	}

	private MvcTestResult send(MockMvcRequestBuilder request, UUID userId, String path, String json) {
		return request.uri(path)
				.with(authentication(UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of())))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(json)
				.exchange();
	}

}
