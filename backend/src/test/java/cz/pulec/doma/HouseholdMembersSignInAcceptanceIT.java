package cz.pulec.doma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@DisplayName("Household, Members and Sign-in")
class HouseholdMembersSignInAcceptanceIT {

	private static final FakeGoogle GOOGLE = new FakeGoogle();
	private static final String AUTH_COOKIE = "DOMA_AUTH";
	private static final String FAILED_SIGN_IN_URL = "/prihlaseni?chyba=google";

	@Autowired
	private MockMvc mockMvc;

	@DynamicPropertySource
	static void googleProperties(DynamicPropertyRegistry registry) {
		registry.add("DOMA_GOOGLE_CLIENT_ID", () -> FakeGoogle.CLIENT_ID);
		registry.add("DOMA_GOOGLE_CLIENT_SECRET", () -> "doma-test-secret");
		var provider = "spring.security.oauth2.client.provider.google.";
		registry.add(provider + "authorization-uri", () -> GOOGLE.url("/authorize"));
		registry.add(provider + "token-uri", () -> GOOGLE.url("/token"));
		registry.add(provider + "jwk-set-uri", () -> GOOGLE.url("/jwks"));
		registry.add(provider + "user-info-uri", () -> GOOGLE.url("/userinfo"));
	}

	@Nested
	@DisplayName("Must let into an account only a person who proves ownership of the e-mail")
	class MustLetIntoAccountOnlyOwnerOfEmail {

		@Test
		@DisplayName("The one where Jana signs in with Google for the first time with a verified e-mail and gets an "
				+ "account without a household.")
		void firstSignInWithVerifiedEmailCreatesAccountWithoutHousehold() throws Exception {
			var signIn = signInWithGoogle("google-jana", "jana@example.com", true)
					.andExpect(redirectedUrl("/"))
					.andExpect(cookie().exists(AUTH_COOKIE))
					.andReturn();

			mockMvc.perform(get("/api/me").cookie(signIn.getResponse().getCookie(AUTH_COOKIE)))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.email").value("jana@example.com"))
					.andExpect(jsonPath("$.memberships").isEmpty())
					.andExpect(jsonPath("$.invitations").isEmpty());
		}

		@Test
		@DisplayName("The one where Google does not mark the e-mail as verified and the sign-in is rejected.")
		void unverifiedEmailIsRejected() throws Exception {
			signInWithGoogle("google-unverified", "unverified@example.com", false)
					.andExpect(redirectedUrl(FAILED_SIGN_IN_URL))
					.andExpect(cookie().doesNotExist(AUTH_COOKIE));
		}

		@Test
		@DisplayName("The one where the e-mail already belongs to a different Google account and the sign-in is "
				+ "rejected.")
		void emailOfDifferentGoogleAccountIsRejected() throws Exception {
			signInWithGoogle("google-first", "taken@example.com", true).andExpect(redirectedUrl("/"));

			signInWithGoogle("google-second", "taken@example.com", true)
					.andExpect(redirectedUrl(FAILED_SIGN_IN_URL))
					.andExpect(cookie().doesNotExist(AUTH_COOKIE));
		}

	}

	@Nested
	@DisplayName("Must make the founder an administrator with immediate access")
	class MustMakeFounderAdministrator {

		@Test
		@DisplayName("The one where Petra creates the household \"Novákovi\" and can add members right away.")
		void founderCanAddMembersRightAway() throws Exception {
			var petra = signIn("google-petra", "petra@example.com");

			var household = createHousehold(petra, "Novákovi", "Petra")
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.name").value("Novákovi"))
					.andExpect(jsonPath("$.members.length()").value(1))
					.andExpect(jsonPath("$.members[0].name").value("Petra"))
					.andExpect(jsonPath("$.members[0].email").value("petra@example.com"))
					.andExpect(jsonPath("$.members[0].type").value("ADULT"))
					.andExpect(jsonPath("$.members[0].role").value("ADMIN"))
					.andExpect(jsonPath("$.members[0].access").value("ACCEPTED"))
					.andReturn()
					.getResponse()
					.getContentAsString();
			String householdId = JsonPath.read(household, "$.id");

			postJson(petra, "/api/households/" + householdId + "/members", """
					{"name":"Tomáš","type":"ADULT","role":"MEMBER","email":"tomas@example.com"}""")
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.name").value("Tomáš"));
		}

	}

	@Nested
	@DisplayName("Must limit a user to one household at most")
	class MustLimitUserToOneHousehold {

		@Test
		@DisplayName("The one where Jana has an invitation but creates her own household instead.")
		void invitedUserCreatesOwnHousehold() throws Exception {
			var jana = signInInvitedJana("creates-own");
			expectInvitationToNovakovi(jana);

			createHousehold(jana, "Dvořákovi", "Jana").andExpect(status().isCreated());

			mockMvc.perform(get("/api/me").cookie(jana))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.memberships.length()").value(1))
					.andExpect(jsonPath("$.memberships[0].householdName").value("Dvořákovi"))
					.andExpect(jsonPath("$.memberships[0].member.name").value("Jana"));
		}

		@Test
		@DisplayName("The one where Jana then wants to accept the invitation and the system refuses because she "
				+ "already has a household. The invitation stays pending.")
		void userWithHouseholdCannotAcceptInvitation() throws Exception {
			var jana = signInInvitedJana("accepts-later");
			var invitationId = expectInvitationToNovakovi(jana);
			createHousehold(jana, "Dvořákovi", "Jana").andExpect(status().isCreated());

			postJson(jana, "/api/invitations/" + invitationId + "/accept", "")
					.andExpect(status().isConflict())
					.andExpect(jsonPath("$.code").value("ALREADY_IN_HOUSEHOLD"));

			assertThat(expectInvitationToNovakovi(jana)).isEqualTo(invitationId);
		}

	}

	@Nested
	@DisplayName("Must give an invited person access only once they accept the invitation")
	class MustGiveAccessOnlyAfterAcceptingInvitation {

		@Test
		@DisplayName("Invitation state pending: does not see the household, can accept or decline the invitation.")
		void pendingInvitationGivesNoAccess() throws Exception {
			var jana = signInInvitedJana("pending");
			expectInvitationToNovakovi(jana);

			expectNotFound(getHousehold(jana, invitingHouseholdId(jana)));
		}

		@Test
		@DisplayName("Invitation state accepted: sees the household, cannot accept or decline the invitation.")
		void acceptedInvitationGivesAccess() throws Exception {
			var jana = signInInvitedJana("accepted");
			var invitationId = expectInvitationToNovakovi(jana);
			var householdId = invitingHouseholdId(jana);

			answerInvitation(jana, invitationId, "accept")
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.householdId").value(householdId))
					.andExpect(jsonPath("$.householdName").value("Novákovi"))
					.andExpect(jsonPath("$.member.name").value("Jana"))
					.andExpect(jsonPath("$.member.access").value("ACCEPTED"));

			getHousehold(jana, householdId)
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Novákovi"))
					.andExpect(jsonPath("$.members.length()").value(2));
			expectNoInvitations(jana);
			answerInvitation(jana, invitationId, "accept").andExpect(status().is4xxClientError());
			expectNotFound(answerInvitation(jana, invitationId, "decline"));
		}

		@Test
		@DisplayName("Invitation state declined: does not see the household, cannot accept or decline the invitation.")
		void declinedInvitationGivesNoAccess() throws Exception {
			var jana = signInInvitedJana("declined");
			var invitationId = expectInvitationToNovakovi(jana);
			var householdId = invitingHouseholdId(jana);

			answerInvitation(jana, invitationId, "decline").andExpect(status().isNoContent());

			expectNotFound(getHousehold(jana, householdId));
			expectNoInvitations(jana);
			expectNotFound(answerInvitation(jana, invitationId, "accept"));
			expectNotFound(answerInvitation(jana, invitationId, "decline"));
		}

		@Test
		@DisplayName("The one where someone with a different e-mail tries to answer the invitation and the system "
				+ "behaves as if it did not exist.")
		void differentEmailCannotAnswerInvitation() throws Exception {
			var jana = signInInvitedJana("not-hers");
			var invitationId = expectInvitationToNovakovi(jana);
			var stranger = signIn("google-stranger", "stranger@example.com");

			expectNotFound(answerInvitation(stranger, invitationId, "decline"));
			expectNotFound(answerInvitation(stranger, invitationId, "accept"));

			assertThat(expectInvitationToNovakovi(jana)).isEqualTo(invitationId);
		}

		private String invitingHouseholdId(Cookie signIn) throws Exception {
			var currentUser = mockMvc.perform(get("/api/me").cookie(signIn))
					.andReturn()
					.getResponse()
					.getContentAsString();
			return JsonPath.read(currentUser, "$.invitations[0].householdId");
		}

		private void expectNoInvitations(Cookie signIn) throws Exception {
			mockMvc.perform(get("/api/me").cookie(signIn))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.invitations").isEmpty());
		}

	}

	@Nested
	@DisplayName("Must let only an administrator change members")
	class MustLetOnlyAdministratorChangeMembers {

		@Test
		@DisplayName("The one where the administrator Petra adds Tomáš.")
		void administratorAddsMember() throws Exception {
			var petra = signIn("google-petra-admin", "petra-admin@example.com");
			var householdId = createNovakovi(petra);

			addMember(petra, householdId, "Tomáš", "tomas-admin@example.com")
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.name").value("Tomáš"))
					.andExpect(jsonPath("$.role").value("MEMBER"))
					.andExpect(jsonPath("$.access").value("INVITED"));

			expectMembers(petra, householdId, "Petra", "Tomáš");
		}

		@Test
		@DisplayName("The one where Tomáš, as a member, sees the list but is refused when adding, editing or "
				+ "removing.")
		void memberSeesListButCannotChangeIt() throws Exception {
			var petra = signIn("google-petra-member", "petra-member@example.com");
			var householdId = createNovakovi(petra);
			addMember(petra, householdId, "Tomáš", "tomas-member@example.com").andExpect(status().isCreated());
			var tomas = signIn("google-tomas-member", "tomas-member@example.com");
			answerInvitation(tomas, expectInvitationToNovakovi(tomas), "accept").andExpect(status().isOk());

			expectMembers(tomas, householdId, "Petra", "Tomáš");
			var petraPath = memberPath(householdId, memberId(tomas, householdId, "Petra"));

			expectForbidden(addMember(tomas, householdId, "Jana", "jana-member@example.com"));
			expectForbidden(sendJson(put(petraPath), tomas, """
					{"name":"Petruše","type":"ADULT","role":"MEMBER","email":"petra-member@example.com"}"""));
			expectForbidden(sendJson(delete(petraPath), tomas, ""));

			expectMembers(petra, householdId, "Petra", "Tomáš");
		}

		private void expectForbidden(ResultActions response) throws Exception {
			response.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
		}

	}

	@Nested
	@DisplayName("Must keep a household invisible to everyone without access to it")
	class MustKeepHouseholdInvisibleWithoutAccess {

		@Test
		@DisplayName("The one where the administrator of the Dvořákovi household knows the ID of the Novákovi "
				+ "household and gets the same answer as for a household that does not exist.")
		void foreignHouseholdLooksLikeMissingOne() throws Exception {
			var novakoviId = createNovakovi(signIn("google-petra-foreign", "petra-foreign@example.com"));
			var jana = signIn("google-jana-foreign", "jana-foreign@example.com");
			createHousehold(jana, "Dvořákovi", "Jana").andExpect(status().isCreated());
			var missingId = UUID.randomUUID().toString();

			var foreign = expectNotFound(getHousehold(jana, novakoviId));
			var missing = expectNotFound(getHousehold(jana, missingId));

			assertThat(foreign.replace(novakoviId, missingId)).isEqualTo(missing);
		}

		@Test
		@DisplayName("The one where the administrator of the Dvořákovi household tries to edit a member of "
				+ "the Novákovi household through their own household and the system behaves as if no such "
				+ "member existed.")
		void foreignMemberLooksLikeMissingOne() throws Exception {
			var petra = signIn("google-petra-edited", "petra-edited@example.com");
			var novakoviId = createNovakovi(petra);
			var petraMemberId = memberId(petra, novakoviId, "Petra");
			var jana = signIn("google-jana-editing", "jana-editing@example.com");
			var dvorakoviId = createdId(createHousehold(jana, "Dvořákovi", "Jana"));
			var missingId = UUID.randomUUID().toString();

			var foreign = expectNotFound(renameMember(jana, dvorakoviId, petraMemberId));
			var missing = expectNotFound(renameMember(jana, dvorakoviId, missingId));

			assertThat(foreign.replace(petraMemberId, missingId)).isEqualTo(missing);
			expectMembers(petra, novakoviId, "Petra");
			expectMembers(jana, dvorakoviId, "Jana");
		}

		@Test
		@DisplayName("The one where Petra removes Tomáš and he loses access immediately, even though he is still "
				+ "signed in.")
		void removedMemberLosesAccessImmediately() throws Exception {
			var petra = signIn("google-petra-removing", "petra-removing@example.com");
			var householdId = createNovakovi(petra);
			addMember(petra, householdId, "Tomáš", "tomas-removed@example.com").andExpect(status().isCreated());
			var tomas = signIn("google-tomas-removed", "tomas-removed@example.com");
			answerInvitation(tomas, expectInvitationToNovakovi(tomas), "accept").andExpect(status().isOk());
			expectMembers(tomas, householdId, "Petra", "Tomáš");

			removeMember(petra, householdId, memberId(petra, householdId, "Tomáš")).andExpect(status().isNoContent());

			expectNotFound(getHousehold(tomas, householdId));
			mockMvc.perform(get("/api/me").cookie(tomas))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.memberships").isEmpty());
		}

		private ResultActions renameMember(Cookie signIn, String householdId, String memberId) throws Exception {
			return editMember(signIn, householdId, memberId,
					memberJson("Petruše", "ADULT", "ADMIN", "renamed@example.com"));
		}

	}

	@Nested
	@DisplayName("Must derive the allowed role and the e-mail requirement from the member type")
	class MustDeriveRoleAndEmailFromMemberType {

		@Test
		@DisplayName("An adult, administrator or member, with an e-mail is invited.")
		void adultWithEmailIsInvited() throws Exception {
			var petra = signIn("google-petra-adult", "petra-adult@example.com");
			var householdId = createNovakovi(petra);

			for (var role : List.of("ADMIN", "MEMBER")) {
				var email = "adult-" + role.toLowerCase(Locale.ROOT) + "@example.com";
				addAlex(petra, householdId, "ADULT", role, email)
						.andExpect(status().isCreated())
						.andExpect(jsonPath("$.type").value("ADULT"))
						.andExpect(jsonPath("$.role").value(role))
						.andExpect(jsonPath("$.email").value(email))
						.andExpect(jsonPath("$.access").value("INVITED"));
			}
		}

		@Test
		@DisplayName("An adult in any role without an e-mail is rejected.")
		void adultWithoutEmailIsRejected() throws Exception {
			var petra = signIn("google-petra-no-email", "petra-no-email@example.com");
			var householdId = createNovakovi(petra);

			expectRejected(addAlex(petra, householdId, "ADULT", "ADMIN", null), "email", "REQUIRED");
			expectRejected(addAlex(petra, householdId, "ADULT", "MEMBER", null), "email", "REQUIRED");

			expectMembers(petra, householdId, "Petra");
		}

		@Test
		@DisplayName("A child as a member with an e-mail is invited.")
		void childWithEmailIsInvited() throws Exception {
			var petra = signIn("google-petra-child", "petra-child@example.com");
			var householdId = createNovakovi(petra);

			addAlex(petra, householdId, "CHILD", "MEMBER", "child@example.com")
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.type").value("CHILD"))
					.andExpect(jsonPath("$.role").value("MEMBER"))
					.andExpect(jsonPath("$.email").value("child@example.com"))
					.andExpect(jsonPath("$.access").value("INVITED"));
		}

		@Test
		@DisplayName("A child as a member without an e-mail has no access.")
		void childWithoutEmailHasNoAccess() throws Exception {
			var petra = signIn("google-petra-small-child", "petra-small-child@example.com");
			var householdId = createNovakovi(petra);

			addAlex(petra, householdId, "CHILD", "MEMBER", null)
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.type").value("CHILD"))
					.andExpect(jsonPath("$.role").value("MEMBER"))
					.andExpect(jsonPath("$.email").doesNotExist())
					.andExpect(jsonPath("$.access").value("NONE"));

			expectMembers(petra, householdId, "Petra", "Alex");
		}

		@Test
		@DisplayName("A child as an administrator, with or without an e-mail, is rejected.")
		void childAdministratorIsRejected() throws Exception {
			var petra = signIn("google-petra-child-admin", "petra-child-admin@example.com");
			var householdId = createNovakovi(petra);

			expectRejected(addAlex(petra, householdId, "CHILD", "ADMIN", "child-admin@example.com"), "role",
					"CHILD_CANNOT_BE_ADMIN");
			expectRejected(addAlex(petra, householdId, "CHILD", "ADMIN", null), "role", "CHILD_CANNOT_BE_ADMIN");

			expectMembers(petra, householdId, "Petra");
		}

		private ResultActions addAlex(Cookie signIn, String householdId, String type, String role, String email)
				throws Exception {
			return addMember(signIn, householdId, memberJson("Alex", type, role, email));
		}

		private void expectRejected(ResultActions response, String field, String code) throws Exception {
			response.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
					.andExpect(jsonPath("$.errors.length()").value(1))
					.andExpect(jsonPath("$.errors[0].field").value(field))
					.andExpect(jsonPath("$.errors[0].code").value(code));
		}

	}

	@Nested
	@DisplayName("Must allow an e-mail only once in one household")
	class MustAllowEmailOnlyOnceInHousehold {

		@Test
		@DisplayName("The one where Petra adds the same e-mail a second time, only with a capital letter, and the "
				+ "system refuses.")
		void sameEmailWithCapitalLetterIsRefused() throws Exception {
			var petra = signIn("google-petra-twice", "petra-twice@example.com");
			var householdId = createNovakovi(petra);
			addMember(petra, householdId, "Tomáš", "tomas-twice@example.com").andExpect(status().isCreated());

			addMember(petra, householdId, "Tom", "Tomas-twice@example.com")
					.andExpect(status().isConflict())
					.andExpect(jsonPath("$.code").value("EMAIL_ALREADY_USED"));

			expectMembers(petra, householdId, "Petra", "Tomáš");
		}

		@Test
		@DisplayName("The one where another household invites the same e-mail and the invitation is created. Petra "
				+ "does not learn about it.")
		void anotherHouseholdCanInviteSameEmail() throws Exception {
			var petra = signIn("google-petra-shared", "petra-shared@example.com");
			var novakoviId = createNovakovi(petra);
			addMember(petra, novakoviId, "Tomáš", "tomas-shared@example.com").andExpect(status().isCreated());
			var seenByPetra = getHousehold(petra, novakoviId).andReturn().getResponse().getContentAsString();
			var jana = signIn("google-jana-shared", "jana-shared@example.com");
			var dvorakoviId = createdId(createHousehold(jana, "Dvořákovi", "Jana"));

			addMember(jana, dvorakoviId, "Tomáš", "tomas-shared@example.com")
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.access").value("INVITED"));

			var tomas = signIn("google-tomas-shared", "tomas-shared@example.com");
			mockMvc.perform(get("/api/me").cookie(tomas))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.invitations[*].householdName")
							.value(containsInAnyOrder("Novákovi", "Dvořákovi")));
			getHousehold(petra, novakoviId).andExpect(status().isOk()).andExpect(content().string(seenByPetra));
		}

	}

	@Nested
	@DisplayName("Must cancel the existing access and invitation when an administrator changes a member's e-mail")
	class MustCancelAccessWhenEmailChanges {

		@ParameterizedTest(name = "{0}")
		@ValueSource(strings = {"INVITED", "ACCEPTED", "DECLINED"})
		@DisplayName("Pending, accepted or declined with a different e-mail: pending for the new e-mail.")
		void differentEmailIsInvitedInstead(String access) throws Exception {
			var petra = signIn("google-petra-changes-" + access, "petra-changes-" + access + "@example.com");
			var householdId = createNovakovi(petra);
			var alex = addPerson(petra, householdId, "ADULT", access, "old-" + access + "@example.com");
			var newEmail = "new-" + access.toLowerCase(Locale.ROOT) + "@example.com";

			editMember(petra, householdId, alex.memberId(), memberJson("Alex", "ADULT", "MEMBER", newEmail))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.email").value(newEmail))
					.andExpect(jsonPath("$.access").value("INVITED"));

			expectNoAccessOrInvitation(alex.signIn(), householdId);
			var newAlex = signIn("google-new-" + access, newEmail);
			expectInvitationToNovakovi(newAlex);
			expectNotFound(getHousehold(newAlex, householdId));
		}

		@ParameterizedTest(name = "{0}")
		@ValueSource(strings = {"INVITED", "ACCEPTED", "DECLINED"})
		@DisplayName("Pending, accepted or declined child with a removed e-mail: no access.")
		void childWithRemovedEmailHasNoAccess(String access) throws Exception {
			var petra = signIn("google-petra-removes-" + access, "petra-removes-" + access + "@example.com");
			var householdId = createNovakovi(petra);
			var alex = addPerson(petra, householdId, "CHILD", access, "removed-" + access + "@example.com");

			editMember(petra, householdId, alex.memberId(), memberJson("Alex", "CHILD", "MEMBER", null))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.email").doesNotExist())
					.andExpect(jsonPath("$.access").value("NONE"));

			expectNoAccessOrInvitation(alex.signIn(), householdId);
		}

		@ParameterizedTest(name = "{0}")
		@ValueSource(strings = {"INVITED", "ACCEPTED", "DECLINED"})
		@DisplayName("Any state with only the letter case of the e-mail changed: unchanged.")
		void differentLetterCaseChangesNothing(String access) throws Exception {
			var petra = signIn("google-petra-case-" + access, "petra-case-" + access + "@example.com");
			var householdId = createNovakovi(petra);
			var email = "case-" + access.toLowerCase(Locale.ROOT) + "@example.com";
			var alex = addPerson(petra, householdId, "ADULT", access, email);
			var seenByAlex = currentUser(alex.signIn());

			editMember(petra, householdId, alex.memberId(),
					memberJson("Alex", "ADULT", "MEMBER", email.replace("case", "Case")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.email").value(email))
					.andExpect(jsonPath("$.access").value(access));

			assertThat(currentUser(alex.signIn())).isEqualTo(seenByAlex);
		}

		@Test
		@DisplayName("Declined with only the name changed: declined.")
		void renamedMemberStaysDeclined() throws Exception {
			var petra = signIn("google-petra-renames", "petra-renames@example.com");
			var householdId = createNovakovi(petra);
			var email = "renamed-declined@example.com";
			var alex = addPerson(petra, householdId, "ADULT", "DECLINED", email);

			editMember(petra, householdId, alex.memberId(), memberJson("Alexandr", "ADULT", "MEMBER", email))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Alexandr"))
					.andExpect(jsonPath("$.access").value("DECLINED"));

			expectNoAccessOrInvitation(alex.signIn(), householdId);
		}

		/** Adds Alex, who signs in and answers the invitation so that they end up with the access. */
		private Person addPerson(Cookie petra, String householdId, String type, String access, String email)
				throws Exception {
			var memberId = createdId(addMember(petra, householdId, memberJson("Alex", type, "MEMBER", email)));
			var alex = signIn("google-" + email, email);
			switch (access) {
				case "ACCEPTED" -> answerInvitation(alex, memberId, "accept").andExpect(status().isOk());
				case "DECLINED" -> answerInvitation(alex, memberId, "decline")
						.andExpect(status().isNoContent());
				default -> expectInvitationToNovakovi(alex);
			}
			return new Person(alex, memberId);
		}

		private void expectNoAccessOrInvitation(Cookie signIn, String householdId) throws Exception {
			mockMvc.perform(get("/api/me").cookie(signIn))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.memberships").isEmpty())
					.andExpect(jsonPath("$.invitations").isEmpty());
			expectNotFound(getHousehold(signIn, householdId));
		}

		private String currentUser(Cookie signIn) throws Exception {
			return mockMvc.perform(get("/api/me").cookie(signIn))
					.andExpect(status().isOk())
					.andReturn()
					.getResponse()
					.getContentAsString();
		}

		private record Person(Cookie signIn, String memberId) {
		}

	}

	@Nested
	@DisplayName("Must always keep an administrator with accepted access in the household")
	class MustKeepAdministratorInHousehold {

		@Test
		@DisplayName("The one where Petra and Tomáš are both administrators and Petra removes herself.")
		void oneOfTwoAdministratorsRemovesHerself() throws Exception {
			var petra = signIn("google-petra-leaving", "petra-leaving@example.com");
			var householdId = createNovakovi(petra);
			var tomas = addSecondAdministrator(petra, householdId, "tomas-staying@example.com");

			removeMember(petra, householdId, memberId(petra, householdId, "Petra")).andExpect(status().isNoContent());

			expectNotFound(getHousehold(petra, householdId));
			expectMembers(tomas, householdId, "Tomáš");
		}

		@Test
		@DisplayName("The one where the second administrator is only invited so far and Petra cannot remove herself.")
		void invitedAdministratorIsNotEnough() throws Exception {
			var petra = signIn("google-petra-only", "petra-only@example.com");
			var householdId = createNovakovi(petra);
			addMember(petra, householdId, memberJson("Tomáš", "ADULT", "ADMIN", "tomas-only-invited@example.com"))
					.andExpect(status().isCreated());

			removeMember(petra, householdId, memberId(petra, householdId, "Petra"))
					.andExpect(status().isConflict())
					.andExpect(jsonPath("$.code").value("LAST_ADMIN"));

			expectMembers(petra, householdId, "Petra", "Tomáš");
		}

		@Test
		@DisplayName("The one where the last two administrators remove themselves at the same time and only the first "
				+ "request succeeds.")
		void onlyOneOfTwoAdministratorsCanLeaveAtSameTime() throws Exception {
			var petra = signIn("google-petra-both", "petra-both@example.com");
			var householdId = createNovakovi(petra);
			var tomas = addSecondAdministrator(petra, householdId, "tomas-both@example.com");
			var petraMemberId = memberId(petra, householdId, "Petra");
			var tomasMemberId = memberId(petra, householdId, "Tomáš");

			List<Callable<ResultActions>> removals = List.of(
					() -> removeMember(petra, householdId, petraMemberId),
					() -> removeMember(tomas, householdId, tomasMemberId));
			var statuses = new ArrayList<Integer>();
			try (var executor = Executors.newFixedThreadPool(2)) {
				for (var removal : executor.invokeAll(removals)) {
					statuses.add(removal.get().andReturn().getResponse().getStatus());
				}
			}

			assertThat(statuses).containsExactlyInAnyOrder(204, 409);
			if (statuses.getFirst() == 204) {
				expectMembers(tomas, householdId, "Tomáš");
			} else {
				expectMembers(petra, householdId, "Petra");
			}
		}

		/** Tomáš has accepted the invitation. */
		private Cookie addSecondAdministrator(Cookie petra, String householdId, String email) throws Exception {
			addMember(petra, householdId, memberJson("Tomáš", "ADULT", "ADMIN", email))
					.andExpect(status().isCreated());
			var tomas = signIn("google-" + email, email);
			answerInvitation(tomas, expectInvitationToNovakovi(tomas), "accept").andExpect(status().isOk());
			return tomas;
		}

	}

	/** Petra invites Jana to the household "Novákovi". The tests share a database, so each has its own people. */
	private Cookie signInInvitedJana(String testCase) throws Exception {
		var petra = signIn("google-petra-" + testCase, "petra-" + testCase + "@example.com");
		var householdId = createNovakovi(petra);
		var janaEmail = "jana-" + testCase + "@example.com";
		addMember(petra, householdId, "Jana", janaEmail).andExpect(status().isCreated());
		return signIn("google-jana-" + testCase, janaEmail);
	}

	/** Returns the ID of the only pending invitation. */
	private String expectInvitationToNovakovi(Cookie signIn) throws Exception {
		var currentUser = mockMvc.perform(get("/api/me").cookie(signIn))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.invitations.length()").value(1))
				.andExpect(jsonPath("$.invitations[0].householdName").value("Novákovi"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		return JsonPath.read(currentUser, "$.invitations[0].id");
	}

	private ResultActions answerInvitation(Cookie signIn, String invitationId, String answer) throws Exception {
		return postJson(signIn, "/api/invitations/" + invitationId + "/" + answer, "");
	}

	private ResultActions getHousehold(Cookie signIn, String householdId) throws Exception {
		return mockMvc.perform(get("/api/households/" + householdId).cookie(signIn));
	}

	/** Returns the ID of the household. */
	private String createNovakovi(Cookie petra) throws Exception {
		return createdId(createHousehold(petra, "Novákovi", "Petra"));
	}

	private String createdId(ResultActions response) throws Exception {
		var created = response.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(created, "$.id");
	}

	/** Returns the body of the answer. */
	private String expectNotFound(ResultActions response) throws Exception {
		return response.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andReturn()
				.getResponse()
				.getContentAsString();
	}

	private void expectMembers(Cookie signIn, String householdId, String... names) throws Exception {
		getHousehold(signIn, householdId)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.members[*].name").value(containsInAnyOrder(names)));
	}

	private String memberId(Cookie signIn, String householdId, String name) throws Exception {
		var household = getHousehold(signIn, householdId).andReturn().getResponse().getContentAsString();
		List<String> ids = JsonPath.read(household, "$.members[?(@.name == '" + name + "')].id");
		return ids.getFirst();
	}

	private String memberPath(String householdId, String memberId) {
		return "/api/households/" + householdId + "/members/" + memberId;
	}

	private ResultActions addMember(Cookie signIn, String householdId, String name, String email) throws Exception {
		return addMember(signIn, householdId, memberJson(name, "ADULT", "MEMBER", email));
	}

	private ResultActions addMember(Cookie signIn, String householdId, String json) throws Exception {
		return postJson(signIn, "/api/households/" + householdId + "/members", json);
	}

	private ResultActions editMember(Cookie signIn, String householdId, String memberId, String json)
			throws Exception {
		return sendJson(put(memberPath(householdId, memberId)), signIn, json);
	}

	private ResultActions removeMember(Cookie signIn, String householdId, String memberId) throws Exception {
		return sendJson(delete(memberPath(householdId, memberId)), signIn, "");
	}

	/** Leaves the e-mail out when it is null. */
	private static String memberJson(String name, String type, String role, String email) {
		var emailProperty = email == null ? "" : ",\"email\":\"" + email + "\"";
		return """
				{"name":"%s","type":"%s","role":"%s"%s}""".formatted(name, type, role, emailProperty);
	}

	private ResultActions createHousehold(Cookie signIn, String name, String founderName) throws Exception {
		return postJson(signIn, "/api/households", """
				{"name":"%s","founderName":"%s"}""".formatted(name, founderName));
	}

	/** Signs in successfully and returns the sign-in cookie. */
	private Cookie signIn(String subject, String email) throws Exception {
		return signInWithGoogle(subject, email, true)
				.andExpect(redirectedUrl("/"))
				.andReturn()
				.getResponse()
				.getCookie(AUTH_COOKIE);
	}

	private ResultActions postJson(Cookie signIn, String path, String json) throws Exception {
		return sendJson(post(path), signIn, json);
	}

	/** Sends the CSRF token the way the FE does: reads it from the cookie and repeats it in the header. */
	private ResultActions sendJson(MockHttpServletRequestBuilder request, Cookie signIn, String json)
			throws Exception {
		var csrf = mockMvc.perform(get("/api/auth/methods")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		return mockMvc.perform(request
				.cookie(signIn, csrf)
				.header("X-XSRF-TOKEN", csrf.getValue())
				.contentType(MediaType.APPLICATION_JSON)
				.content(json));
	}

	/** Goes through the whole redirect flow as a browser would and returns the response of the callback. */
	private ResultActions signInWithGoogle(String subject, String email, boolean emailVerified) throws Exception {
		var start = mockMvc.perform(get("/api/auth/google"))
				.andExpect(status().isFound())
				.andReturn()
				.getResponse();
		assertThat(start.getRedirectedUrl()).startsWith(GOOGLE.url("/authorize"));
		var query = UriComponentsBuilder.fromUriString(start.getRedirectedUrl()).build().getQueryParams();
		var state = UriUtils.decode(query.getFirst("state"), "UTF-8");
		var code = GOOGLE.authorize(subject, email, emailVerified, query.getFirst("nonce"));

		return mockMvc.perform(get("/api/auth/google/callback")
						.queryParam("code", code)
						.queryParam("state", state)
						.cookie(start.getCookies()))
				.andExpect(status().isFound());
	}

}
