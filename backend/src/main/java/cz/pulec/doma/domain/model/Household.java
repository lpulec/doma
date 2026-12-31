package cz.pulec.doma.domain.model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Guards the rules of a household and its members. */
public record Household(UUID id, String name, List<Member> members) {

	public Household {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(name, "name");
		members = List.copyOf(members);
	}

	public static Household found(String name, UserAccount founder, String founderName) {
		return new Household(UUID.randomUUID(), name, List.of(Member.founder(founder, founderName)));
	}

	public boolean isAccessibleTo(UUID userId) {
		return memberOf(userId).isPresent();
	}

	public Membership membershipOf(UUID userId) {
		return new Membership(id, name, memberOf(userId).orElseThrow(HouseholdNotFoundException::new));
	}

	public void requireAdministrator(UUID userId) {
		memberOf(userId)
				.filter(Household::isActiveAdministrator)
				.orElseThrow(AdministratorRequiredException::new);
	}

	/** Tells whether everyone who can manage the original household can manage this one too. */
	public boolean keepsAdministratorsOf(Household original) {
		return administratorIds().containsAll(original.administratorIds());
	}

	private Set<UUID> administratorIds() {
		return members.stream().filter(Household::isActiveAdministrator).map(Member::id).collect(Collectors.toSet());
	}

	private static boolean isActiveAdministrator(Member member) {
		return member.role() == MemberRole.ADMIN && member.access() == MemberAccess.ACCEPTED;
	}

	private Optional<Member> memberOf(UUID userId) {
		// Only a member who has accepted the invitation is linked to an account.
		return members.stream()
				.filter(member -> member.userId().filter(userId::equals).isPresent())
				.findFirst();
	}

	/** Returns the household with the new member at the end of the list. Their e-mail must not be used in it yet. */
	public Household add(Member member) {
		Objects.requireNonNull(member, "member");
		requireUnusedEmail(member);
		return new Household(id, name, Stream.concat(members.stream(), Stream.of(member)).toList());
	}

	/**
	 * Returns the household with the new details of the member. They keep their access unless the e-mail has changed,
	 * then they are invited again. The last administrator with access cannot lose the role or the access.
	 * The e-mail must not belong to another member.
	 */
	public Household update(UUID memberId, MemberDetails details) {
		Objects.requireNonNull(details, "details");
		var member = member(memberId);
		var updated = member.updated(details);
		requireUnusedEmail(updated);
		return replace(member, updated).requireAnyAdministrator();
	}

	private void requireUnusedEmail(Member member) {
		var usedByAnother = member.email().isPresent() && members.stream()
				.filter(other -> !other.id().equals(member.id()))
				.anyMatch(other -> other.email().equals(member.email()));
		if (usedByAnother) {
			throw new EmailAlreadyUsedException();
		}
	}

	/** Returns the household without the member. The last administrator with access cannot be removed. */
	public Household remove(UUID memberId) {
		var removed = member(memberId);
		var remaining = members.stream().filter(member -> !member.equals(removed)).toList();
		return new Household(id, name, remaining).requireAnyAdministrator();
	}

	private Household requireAnyAdministrator() {
		if (members.stream().noneMatch(Household::isActiveAdministrator)) {
			throw new LastAdministratorException();
		}
		return this;
	}

	public Member member(UUID memberId) {
		Objects.requireNonNull(memberId, "memberId");
		return members.stream()
				.filter(member -> member.id().equals(memberId))
				.findFirst()
				.orElseThrow(MemberNotFoundException::new);
	}

	/** Returns the household where the invited member has access and is linked to the account. */
	public Household acceptInvitation(UUID invitationId, UserAccount account) {
		var invited = invitedMember(invitationId, account);
		return replace(invited, invited.accepted(account));
	}

	/** Returns the household where the invited member has declined, they stay in the list without access. */
	public Household declineInvitation(UUID invitationId, UserAccount account) {
		var invited = invitedMember(invitationId, account);
		return replace(invited, invited.declined());
	}

	private Member invitedMember(UUID invitationId, UserAccount account) {
		Objects.requireNonNull(invitationId, "invitationId");
		Objects.requireNonNull(account, "account");
		return members.stream()
				.filter(member -> member.id().equals(invitationId) && member.isInvited(account))
				.findFirst()
				.orElseThrow(InvitationNotFoundException::new);
	}

	private Household replace(Member original, Member changed) {
		return new Household(id, name,
				members.stream().map(member -> member.equals(original) ? changed : member).toList());
	}

}
