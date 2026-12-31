package cz.pulec.doma.domain.model;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** A person in a household. The user ID links the entry to the account, only a member with access has it. */
public record Member(UUID id, Optional<UUID> userId, String name, MemberType type, MemberRole role,
		Optional<String> email, MemberAccess access) {

	public Member {
		Objects.requireNonNull(userId, "userId");
		Objects.requireNonNull(email, "email");
		if (type == MemberType.CHILD && role == MemberRole.ADMIN) {
			throw new ChildCannotBeAdministratorException();
		}
		if (type == MemberType.ADULT && email.isEmpty()) {
			throw new EmailRequiredException();
		}
	}

	/** Is an administrator with access right away. */
	static Member founder(UserAccount account, String name) {
		Objects.requireNonNull(account, "account");
		return new Member(UUID.randomUUID(), Optional.of(account.id()), name, MemberType.ADULT, MemberRole.ADMIN,
				Optional.of(account.email()), MemberAccess.ACCEPTED);
	}

	/** Is invited by the e-mail and has no user ID until they accept. A child without an e-mail is not invited. */
	public static Member added(String name, MemberType type, MemberRole role, String email) {
		return withoutAccount(UUID.randomUUID(), name, type, role, normalized(email));
	}

	private static Member withoutAccount(UUID id, String name, MemberType type, MemberRole role,
			Optional<String> email) {
		var access = email.isPresent() ? MemberAccess.INVITED : MemberAccess.NONE;
		return new Member(id, Optional.empty(), name, type, role, email, access);
	}

	private static Optional<String> normalized(String email) {
		return Optional.ofNullable(email)
				.filter(text -> !text.isEmpty())
				.map(text -> text.toLowerCase(Locale.ROOT));
	}

	/** The invitation belongs to the e-mail, the entry is not linked to an account until it is accepted. */
	boolean isInvited(UserAccount account) {
		return access == MemberAccess.INVITED && email.filter(account.email()::equals).isPresent();
	}

	Member accepted(UserAccount account) {
		Objects.requireNonNull(account, "account");
		return new Member(id, Optional.of(account.id()), name, type, role, email, MemberAccess.ACCEPTED);
	}

	/** A changed e-mail revokes the access and invites the new address, if there is any. */
	Member updated(MemberDetails details) {
		var newEmail = normalized(details.email());
		if (!newEmail.equals(email)) {
			return withoutAccount(id, details.name(), details.type(), details.role(), newEmail);
		}
		return new Member(id, userId, details.name(), details.type(), details.role(), email, access);
	}

	Member declined() {
		return new Member(id, Optional.empty(), name, type, role, email, MemberAccess.DECLINED);
	}

}
