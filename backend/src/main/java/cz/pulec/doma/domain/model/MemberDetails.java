package cz.pulec.doma.domain.model;

/** What an administrator fills in about a member. */
public record MemberDetails(String name, MemberType type, MemberRole role, String email) {
}
