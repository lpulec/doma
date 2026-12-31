package cz.pulec.doma.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

class MemberTest {

	@ParameterizedTest(name = "e-mail \"{0}\"")
	@NullAndEmptySource
	@DisplayName("The one where Tomáš is added as an adult without an e-mail and is refused.")
	void adultWithoutEmailIsRefused(String email) {
		assertThatThrownBy(() -> Member.added("Tomáš", MemberType.ADULT, MemberRole.MEMBER, email))
				.isInstanceOf(EmailRequiredException.class);
	}

	@Test
	@DisplayName("The one where Jana@Example.com is invited and the e-mail is kept in lower case.")
	void emailIsKeptInLowerCase() {
		var jana = Member.added("Jana", MemberType.ADULT, MemberRole.MEMBER, "Jana@Example.com");

		assertThat(jana.email()).hasValue("jana@example.com");
	}

	@ParameterizedTest(name = "e-mail \"{0}\"")
	@NullAndEmptySource
	@DisplayName("The one where Petra adds a child without an e-mail and the child has no access.")
	void childWithoutEmailHasNoAccess(String email) {
		var alex = Member.added("Alex", MemberType.CHILD, MemberRole.MEMBER, email);

		assertThat(alex).isEqualTo(new Member(alex.id(), Optional.empty(), "Alex", MemberType.CHILD,
				MemberRole.MEMBER, Optional.empty(), MemberAccess.NONE));
	}

	@Test
	@DisplayName("The one where Petra removes the e-mail of a child with access and the child has no access.")
	void childLosesAccessWithEmail() {
		var alex = new Member(UUID.randomUUID(), Optional.of(UUID.randomUUID()), "Alex", MemberType.CHILD,
				MemberRole.MEMBER, Optional.of("alex@example.com"), MemberAccess.ACCEPTED);

		var updated = alex.updated(new MemberDetails("Alex", MemberType.CHILD, MemberRole.MEMBER, null));

		assertThat(updated).isEqualTo(new Member(alex.id(), Optional.empty(), "Alex", MemberType.CHILD,
				MemberRole.MEMBER, Optional.empty(), MemberAccess.NONE));
	}

	@Test
	@DisplayName("The one where Petra adds a child as an administrator and is refused.")
	void childCannotBeInvitedAsAdministrator() {
		assertThatThrownBy(() -> Member.added("Alex", MemberType.CHILD, MemberRole.ADMIN, "alex@example.com"))
				.isInstanceOf(ChildCannotBeAdministratorException.class);
	}

}
